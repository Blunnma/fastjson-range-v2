package com.vuln.controller;

import com.alibaba.fastjson.JSON;
import com.vuln.config.RuntimeProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@RestController
@RequestMapping("/api/runtime")
public class RuntimeController {

    private static final Logger log = LoggerFactory.getLogger(RuntimeController.class);

    private final RuntimeProperties properties;
    /** 串行化版本切换，避免并发改 pom / 起多个重启进程。 */
    private final AtomicBoolean switching = new AtomicBoolean(false);

    public RuntimeController(RuntimeProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/list")
    public Map<String, Object> list() {
        Map<String, Object> result = new LinkedHashMap<>();
        String fastjsonVersion = declaredFastjsonVersion();
        String commonsIoVersion = declaredCommonsIoVersion();
        String mysqlVersion = declaredMysqlVersion();
        String jdkVersion = System.getProperty("java.version");
        RuntimeProperties.RuntimeOption current = properties.findCurrent(jdkVersion, fastjsonVersion, commonsIoVersion, mysqlVersion);
        result.put("enabled", properties.isEnabled());
        // 已去除“切换口令”：靶场仅监听 127.0.0.1，切换接口仅受 enabled 开关控制
        result.put("switchEnabled", properties.isEnabled());
        result.put("port", properties.getPort());
        result.put("projectDir", properties.getProjectDir());
        result.put("mavenRepo", resolveMavenRepo(Paths.get(properties.getProjectDir()).toAbsolutePath().normalize()).toString());
        result.put("fastjsonVersion", fastjsonVersion);
        result.put("fastjsonLibraryVersion", currentLibraryFastjsonVersion());
        result.put("fastjsonVersionConstant", rawFastjsonVersionConstant());
        result.put("commonsIoVersion", commonsIoVersion);
        result.put("commonsIoLibraryVersion", currentLibraryCommonsIoVersion());
        result.put("mysqlVersion", mysqlVersion);
        result.put("mysqlLibraryVersion", currentLibraryMysqlVersion());
        result.put("jdkVersion", jdkVersion);
        result.put("javaHome", System.getProperty("java.home"));
        result.put("pid", currentPid());
        result.put("currentId", current == null ? null : current.getId());
        result.put("currentJavaId", current == null ? null : current.getJavaId());
        result.put("currentFastjsonVersion", fastjsonVersion);
        result.put("currentCommonsIoVersion", commonsIoVersion);
        result.put("currentMysqlVersion", mysqlVersion);
        result.put("jdks", annotateJdkAvailability(properties.getJdks()));
        result.put("fastjsonVersions", properties.getFastjsonVersions());
        result.put("commonsIoVersions", properties.getCommonsIoVersions());
        result.put("mysqlVersions", properties.getMysqlVersions());
        result.put("runtimes", properties.getRuntimeOptions());
        // 标记哪些 combo 真正可切：JDK 未安装或依赖 jar 缺失的都算不可用
        java.util.List<Map<String, Object>> unavailableRuntimes = new java.util.ArrayList<>();
        int availableCount = 0;
        for (RuntimeProperties.RuntimeOption opt : properties.getRuntimeOptions()) {
            String why = runtimeUnavailableReason(opt);
            if (why == null) {
                availableCount++;
            } else {
                Map<String, Object> u = new LinkedHashMap<>();
                u.put("id", opt.getId());
                u.put("reason", why);
                unavailableRuntimes.add(u);
            }
        }
        result.put("availableRuntimeCount", availableCount);
        result.put("unavailableRuntimes", unavailableRuntimes);
        // 切换可用性诊断：有预构建矩阵 jar 或有 pom+Maven 才能切
        Path pj = Paths.get(properties.getProjectDir()).toAbsolutePath().normalize();
        java.util.List<String> matrixJars = new java.util.ArrayList<>();
        java.util.List<String> comboJars = new java.util.ArrayList<>();
        java.util.Set<String> coveredCombos = new java.util.LinkedHashSet<>();
        Path rtDir = pj.resolve("runtimes");
        if (Files.isDirectory(rtDir)) {
            try (java.util.stream.Stream<Path> s = Files.walk(rtDir, 3)) {
                for (Path p : (Iterable<Path>) s.filter(Files::isRegularFile)
                        .filter(x -> x.getFileName().toString().matches("fastjson-.+\\.jar"))::iterator) {
                    String fn = p.getFileName().toString();
                    java.util.regex.Matcher m = COMBO_JAR.matcher(fn);
                    if (m.matches()) {
                        comboJars.add(fn);
                        coveredCombos.add(m.group(1) + "|" + m.group(2) + "|" + m.group(3));
                    } else {
                        matrixJars.add(fn.replaceAll("^fastjson-|\\.jar$", ""));
                    }
                }
            } catch (IOException ignore) {
            }
        }
        java.util.Collections.sort(matrixJars);
        java.util.Collections.sort(comboJars);
        result.put("matrixVersions", matrixJars);
        result.put("comboJars", comboJars);
        result.put("comboCount", comboJars.size());
        result.put("coveredCombos", new java.util.ArrayList<>(coveredCombos));

        // 瘦身启动器：一个内核 + libs 覆盖全部组合
        Path thinJar = findThinJar(pj);
        java.util.List<String> libsFastjson = new java.util.ArrayList<>();
        java.util.List<String> libsCommonsIo = new java.util.ArrayList<>();
        java.util.List<String> libsMysql = new java.util.ArrayList<>();
        Path libsDir = pj.resolve("libs");
        if (Files.isDirectory(libsDir)) {
            try (java.util.stream.Stream<Path> s = Files.list(libsDir)) {
                for (Path p : (Iterable<Path>) s.filter(Files::isRegularFile)::iterator) {
                    String n = p.getFileName().toString();
                    java.util.regex.Matcher m;
                    if ((m = java.util.regex.Pattern.compile("^fastjson-([0-9.]+)\\.jar$").matcher(n)).matches()) libsFastjson.add(m.group(1));
                    else if ((m = java.util.regex.Pattern.compile("^commons-io-([0-9.]+)\\.jar$").matcher(n)).matches()) libsCommonsIo.add(m.group(1));
                    else if ((m = java.util.regex.Pattern.compile("^mysql-connector-java-([0-9.]+)\\.jar$").matcher(n)).matches()) libsMysql.add(m.group(1));
                }
            } catch (IOException ignore) {
            }
        }
        java.util.Collections.sort(libsFastjson);
        java.util.Collections.sort(libsCommonsIo);
        java.util.Collections.sort(libsMysql);
        result.put("thinLauncher", thinJar == null ? null : thinJar.getFileName().toString());
        result.put("libsFastjson", libsFastjson);
        result.put("libsCommonsIo", libsCommonsIo);
        result.put("libsMysql", libsMysql);
        result.put("thinComboCount", libsFastjson.size() * libsCommonsIo.size() * libsMysql.size());

        // 每个运行选项是否命中可用启动方式（前端可据此判断哪些组合可切）
        java.util.List<String> unavailable = new java.util.ArrayList<>();
        for (RuntimeProperties.RuntimeOption o : properties.getRuntimeOptions()) {
            if (findThinLauncher(pj, o) == null && findMatrixJar(pj, o) == null) {
                unavailable.add(o.getFastjsonVersion() + "/" + o.getCommonsIoVersion() + "/" + o.getMysqlVersion());
            }
        }
        result.put("unavailableCombos", unavailable);
        result.put("hasPom", Files.exists(pj.resolve("pom.xml")));
        result.put("switchAvailable", properties.isEnabled()
                && (thinJar != null || !comboJars.isEmpty() || !matrixJars.isEmpty() || Files.exists(pj.resolve("pom.xml"))));
        return result;
    }

    /** 全组合矩阵 jar 文件名：fastjson-&lt;fj&gt;__cio-&lt;cio&gt;__mysql-&lt;my&gt;.jar */
    private static final java.util.regex.Pattern COMBO_JAR =
            java.util.regex.Pattern.compile("^fastjson-([0-9.]+)__cio-([0-9.]+)__mysql-([0-9.]+)\\.jar$");

    @PostMapping("/switch")
    public Map<String, Object> switchRuntime(@RequestBody SwitchRequest request) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (!properties.isEnabled()) return fail(result, "runtime switching is disabled");

        RuntimeProperties.RuntimeOption target = null;
        if (request != null && !isBlank(request.getId())) target = properties.findById(request.getId());
        if (target == null && request != null) {
            target = properties.findBySelection(
                request.getJavaId(),
                request.getFastjsonVersion(),
                request.getCommonsIoVersion(),
                request.getMysqlVersion()
            );
        }
        if (target == null) return fail(result, "unknown runtime selection");
        if (isBlank(target.getFastjsonVersion()) || isBlank(target.getJavaHome())) {
            return fail(result, "runtime option is missing fastjsonVersion or javaHome");
        }
        // 目标 JDK 未安装时直接拒绝，不要静默回退到当前 JDK。
        // 回退会让调用方以为切成功了，实际 JDK 维度没变（VM 上 jdk11/jdk17 就是这种情况）。
        if (!jdkAvailable(target.getJavaId(), target.getJavaHome())) {
            Map<String, Object> r = fail(result, "target JDK not installed on this host: "
                    + target.getJavaHome() + " (runtime " + target.getId() + ")");
            java.util.List<String> usable = new java.util.ArrayList<>();
            if (properties.getJdks() != null) {
                for (RuntimeProperties.JavaOption j : properties.getJdks()) {
                    if (jdkAvailable(j.getId(), j.getJavaHome())) usable.add(j.getId());
                }
            }
            r.put("availableJdks", usable);
            return r;
        }

        if (!switching.compareAndSet(false, true)) {
            return fail(result, "another runtime switch is already in progress");
        }

        RuntimeProperties.RuntimeOption selected = target;
        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    performSwitch(selected);
                } catch (Exception e) {
                    log.error("runtime switch failed", e);
                } finally {
                    switching.set(false);
                }
            }
        }, "fastjson-runtime-switch");
        worker.setDaemon(false);
        worker.start();

        result.put("success", true);
        result.put("message", "switching");
        // effective 语义：本次切换是「已生效」还是「已受理、进程即将重启」。
        // 进程内重启永远不可能同步生效，所以这里恒为 false，并明确告知调用方如何确认。
        result.put("effective", false);
        result.put("pendingRestart", true);
        result.put("currentPid", currentPid());
        result.put("pollAfterMs", 5000);
        result.put("verifyEndpoint", "/api/runtime/status");
        result.put("targetId", target.getId());
        result.put("targetJavaId", target.getJavaId());
        result.put("targetFastjsonVersion", target.getFastjsonVersion());
        result.put("targetCommonsIoVersion", target.getCommonsIoVersion());
        result.put("targetMysqlVersion", target.getMysqlVersion());
        result.put("targetLabel", target.getLabel());
        return result;
    }

    /**
     * 切换结果查询：返回「当前实际加载的版本 + pid + 是否已达成目标」。
     *
     * <p>调用方在 {@code /api/runtime/switch} 之后轮询本端点，看到 {@code effective=true}
     * 即表示新进程已按目标组合起来。这样把「配置版本」与「实际加载版本」彻底分开，
     * 不会因为上游 {@code JSON.VERSION} 常量写错而误判。</p>
     */
    @GetMapping("/status")
    public Map<String, Object> status() {
        Map<String, Object> r = new LinkedHashMap<>();
        String pid = currentPid();
        String fj = runningMatrixVersion();
        String[] combo = runningComboVersions();
        String cio = combo != null ? combo[1] : null;
        String mysql = combo != null ? combo[2] : null;

        r.put("pid", pid);
        r.put("fastjsonVersion", fj);
        r.put("commonsIoVersion", cio);
        r.put("mysqlVersion", mysql);
        r.put("javaVersion", System.getProperty("java.version"));

        // 有 pending 目标时给出比对结果
        Path projectDir = resolveProjectDir();
        Path switchDir = projectDir.resolve("poc-temp").resolve("runtime-switch");
        // 优先看 supervisor 的待办；本地/裸机重启没有 supervisor，看 last-target.txt
        Path targetFile = switchDir.resolve("target-version.txt");
        if (!Files.isRegularFile(targetFile)) targetFile = switchDir.resolve("last-target.txt");
        String pendingSpec = null;
        if (Files.isRegularFile(targetFile)) {
            try {
                pendingSpec = new String(Files.readAllBytes(targetFile), StandardCharsets.UTF_8).trim();
            } catch (IOException ignore) {
            }
        }
        r.put("pendingSpec", pendingSpec);

        boolean effective = false;
        String expectedFastjson = null;
        String expectedJavaId = null;
        if (pendingSpec != null && pendingSpec.startsWith("thin|")) {
            String[] parts = pendingSpec.split("\\|");
            if (parts.length >= 4) {
                expectedFastjson = parts[1].replaceAll("^fastjson-", "").replaceAll("\\.jar$", "");
                String expCio = parts[2].replaceAll("^commons-io-", "").replaceAll("\\.jar$", "");
                String expMysql = parts[3].replaceAll("^mysql-connector-java-", "").replaceAll("\\.jar$", "");
                effective = expectedFastjson.equals(fj) && expCio.equals(cio) && expMysql.equals(mysql);
                // 第 5 段是目标 JDK id；有就必须一起比对，否则「只切 JDK」会误报生效
                if (parts.length >= 5 && !isBlank(parts[4]) && !"-".equals(parts[4].trim())) {
                    expectedJavaId = parts[4].trim();
                    Integer want = parseJdkMajor(expectedJavaId);
                    if (want == null || want != currentJavaMajor()) effective = false;
                }
            }
        } else if (pendingSpec != null && pendingSpec.startsWith("jar|")) {
            String[] parts = pendingSpec.split("\\|");
            expectedFastjson = parts[1].trim();
            effective = expectedFastjson.equals(fj);
        }
        r.put("expectedFastjsonVersion", expectedFastjson);
        r.put("expectedJavaId", expectedJavaId);
        r.put("javaMajor", currentJavaMajor());
        r.put("effective", effective);
        // 本机可用的 JDK（切换前先查这个，避免选了未安装的 JDK 白跑一次重启）
        java.util.List<String> usableJdks = new java.util.ArrayList<>();
        if (properties.getJdks() != null) {
            for (RuntimeProperties.JavaOption j : properties.getJdks()) {
                if (jdkAvailable(j.getId(), j.getJavaHome())) usableJdks.add(j.getId());
            }
        }
        r.put("availableJdks", usableJdks);
        return r;
    }

    /** 解析项目根目录（与 LabPaths 同源）。 */
    private Path resolveProjectDir() {
        String configured = properties.getProjectDir();
        if (isBlank(configured)) configured = ".";
        return Paths.get(configured).toAbsolutePath().normalize();
    }

    private void performSwitch(RuntimeProperties.RuntimeOption target) throws Exception {
        Path projectDir = Paths.get(properties.getProjectDir()).toAbsolutePath().normalize();

        // 优先使用预构建版本矩阵 jar：无需 Maven、无需源码，Linux 部署同样可热切换
        // 瘦身启动器优先（一个内核 + libs 覆盖全部组合）；否则用预构建矩阵 jar
        Path[] thin = findThinLauncher(projectDir, target);
        Path matrixJar = thin == null ? findMatrixJar(projectDir, target) : null;

        Path pom = projectDir.resolve("pom.xml");
        boolean pomExists = Files.exists(pom);
        if (thin == null && matrixJar == null && !pomExists) {
            throw new IOException("no thin launcher / matrix jar for fastjson " + target.getFastjsonVersion()
                    + " and pom.xml not found: " + pom);
        }

        if (thin == null && matrixJar == null) {
            String pomText = new String(Files.readAllBytes(pom), StandardCharsets.UTF_8);
            if (pomText.startsWith("\uFEFF")) pomText = pomText.substring(1);
            String updated = replacePomProperty(pom, pomText, "fastjson.version", target.getFastjsonVersion());
            if (!isBlank(target.getCommonsIoVersion())) updated = replacePomProperty(pom, updated, "commons.io.version", target.getCommonsIoVersion());
            if (!isBlank(target.getMysqlVersion())) updated = replacePomProperty(pom, updated, "mysql.version", target.getMysqlVersion());
            if (!pomText.equals(updated)) {
                Path backup = pom.resolveSibling("pom.xml.bak-" + Instant.now().toEpochMilli());
                Files.copy(pom, backup, StandardCopyOption.REPLACE_EXISTING);
                writePomAtomically(pom, updated);
                log.info("pom.xml updated for runtime {} (backup={})", target.getId(), backup.getFileName());
            }
        }

        Path mavenRepo = resolveMavenRepo(projectDir);
        Path switchDir = projectDir.resolve("poc-temp").resolve("runtime-switch");
        Files.createDirectories(switchDir);
        Path logFile = switchDir.resolve("current.log");
        boolean windows = System.getProperty("os.name").toLowerCase().contains("win");

        // 记录本次切换目标（所有模式都写），供 /api/runtime/status 判断是否已生效。
        String launchSpec = thin != null
                ? "thin|" + thin[1].getFileName() + "|" + thin[2].getFileName() + "|" + thin[3].getFileName()
                : (matrixJar != null ? "jar|" + target.getFastjsonVersion()
                                     : "pom|" + target.getFastjsonVersion());
        // 末段记录目标 JDK id：/api/runtime/status 要靠它判断 JDK 维度是否真的生效
        // （只比 fastjson/cio/mysql 会在「只切 JDK」时误报 effective=true）
        launchSpec = launchSpec + "|" + (isBlank(target.getJavaId()) ? "-" : target.getJavaId());
        Files.write(switchDir.resolve("last-target.txt"),
                launchSpec.getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.CREATE);

        // 容器 / 守护进程模式：由外部 supervisor 重启 java，本进程只需写目标版本并退出
        // （容器里 java 是 PID 1，kill 掉容器就没了，必须交给 entrypoint 拉起来）
        if (isSupervised()) {
            // 第 5 段是目标 JDK id：entrypoint 据此选内置的 jdk8/jdk11 运行时，
            // 这样容器里也能切 JDK 维度（否则只能切 fastjson/cio/mysql）。
            String spec = thin != null
                    ? "thin|" + thin[1].getFileName() + "|" + thin[2].getFileName() + "|" + thin[3].getFileName()
                      + "|" + (isBlank(target.getJavaId()) ? "jdk8" : target.getJavaId())
                    : "jar|" + target.getFastjsonVersion();
            Files.write(switchDir.resolve("target-version.txt"),
                    spec.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.CREATE);
            // 同步写 last-target.txt，供 /api/runtime/status 判断是否生效
            Files.write(switchDir.resolve("last-target.txt"),
                    spec.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.CREATE);
            log.info("supervised switch requested: {}; exiting for supervisor restart", spec);
            Thread.sleep(300L);
            System.exit(0);
            return;
        }

        Path script = windows ? switchDir.resolve("restart.ps1") : switchDir.resolve("restart.sh");
        writeRestartScript(script, buildRestartScript(windows, projectDir, mavenRepo, target, logFile, matrixJar, thin, resolveJavaHome(target)), windows);

        ProcessBuilder builder;
        if (windows) {
            builder = new ProcessBuilder("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", script.toString());
        } else {
            script.toFile().setExecutable(true);
            builder = new ProcessBuilder("bash", script.toString());
        }
        builder.directory(projectDir.toFile());
        builder.start();

        Thread.sleep(800L);
        System.exit(0);
    }

    /** 是否运行在 supervisor（docker entrypoint / systemd 等）之下：环境变量 FASTJSON_SUPERVISED=1。 */
    private boolean isSupervised() {
        String v = System.getenv("FASTJSON_SUPERVISED");
        return v != null && ("1".equals(v.trim()) || "true".equalsIgnoreCase(v.trim()));
    }

    /**
     * 查找预构建的运行时。优先级：
     * <ol>
     *   <li><b>瘦身启动器</b>（首选）：<code>fastjson-rangefield-&lt;ver&gt;-thin.jar</code> + <code>libs/</code> 下
     *       各版本依赖 jar。一个内核覆盖 fastjson × commons-io × mysql 全部组合，体积仅约 60 MB。</li>
     *   <li><b>全组合矩阵</b>：runtimes/matrix/fastjson-&lt;fj&gt;__cio-&lt;cio&gt;__mysql-&lt;my&gt;.jar</li>
     *   <li><b>单维度矩阵</b>：runtimes/fastjson-&lt;fj&gt;.jar（内置 cio 2.6 + mysql 5.1.47）</li>
     * </ol>
     */
    private Path findMatrixJar(Path projectDir, RuntimeProperties.RuntimeOption target) {
        String fastjsonVersion = target.getFastjsonVersion();
        if (isBlank(fastjsonVersion)) return null;
        String cio = isBlank(target.getCommonsIoVersion()) ? "2.6" : target.getCommonsIoVersion().trim();
        String mysql = isBlank(target.getMysqlVersion()) ? "5.1.47" : target.getMysqlVersion().trim();

        Path runtimes = projectDir.resolve("runtimes");
        if (!Files.isDirectory(runtimes)) return null;

        // 1) 全组合矩阵
        String combo = "fastjson-" + fastjsonVersion + "__cio-" + cio + "__mysql-" + mysql + ".jar";
        Path hit = walkFind(runtimes, combo);
        if (hit != null) return hit;

        // 2) 单维度矩阵（仅默认依赖组合）
        if ("2.6".equals(cio) && "5.1.47".equals(mysql)) {
            return walkFind(runtimes, "fastjson-" + fastjsonVersion + ".jar");
        }
        return null;
    }

    /** 瘦身启动器：返回 {thinJar, fastjsonJar, cioJar, mysqlJar}；不可用时返回 null。 */
    private Path[] findThinLauncher(Path projectDir, RuntimeProperties.RuntimeOption target) {
        String fj = target.getFastjsonVersion();
        String cio = isBlank(target.getCommonsIoVersion()) ? "2.6" : target.getCommonsIoVersion().trim();
        String my = isBlank(target.getMysqlVersion()) ? "5.1.47" : target.getMysqlVersion().trim();
        if (isBlank(fj)) return null;

        Path thin = findThinJar(projectDir);
        if (thin == null) return null;

        Path libs = projectDir.resolve("libs");
        Path fjJar = libs.resolve("fastjson-" + fj + ".jar");
        Path cioJar = libs.resolve("commons-io-" + cio + ".jar");
        Path myJar = libs.resolve("mysql-connector-java-" + my + ".jar");
        if (!Files.isRegularFile(fjJar) || !Files.isRegularFile(cioJar) || !Files.isRegularFile(myJar)) return null;
        return new Path[]{thin, fjJar, cioJar, myJar};
    }

    /**
     * 定位瘦身内核 jar。兼容两种命名：
     * <ul>
     *   <li>发行包：fastjson-rangefield-&lt;ver&gt;-thin.jar</li>
     *   <li>容器镜像：app-thin.jar（Dockerfile COPY 时改名）</li>
     * </ul>
     * 判定依据是「文件名含 thin」而非固定前缀，避免换名后失效。
     */
    private Path findThinJar(Path projectDir) {
        try (java.util.stream.Stream<Path> s = Files.list(projectDir)) {
            java.util.List<Path> hits = s.filter(Files::isRegularFile)
                    .filter(p -> {
                        String n = p.getFileName().toString().toLowerCase();
                        return n.endsWith(".jar") && n.contains("thin");
                    })
                    .collect(java.util.stream.Collectors.toList());
            if (hits.isEmpty()) return null;
            // 多个命中时优先 fastjson-rangefield-*-thin.jar
            return hits.stream()
                    .filter(p -> p.getFileName().toString().startsWith("fastjson-rangefield-"))
                    .findFirst().orElse(hits.get(0));
        } catch (IOException e) {
            return null;
        }
    }

    /** 在 runtimes/ 下按文件名查找（最多 3 层）。 */
    private Path walkFind(Path root, String fileName) {
        Path direct = root.resolve(fileName);
        if (Files.isRegularFile(direct)) return direct;
        try (java.util.stream.Stream<Path> s = Files.walk(root, 3)) {
            return s.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().equals(fileName))
                    .findFirst().orElse(null);
        } catch (IOException e) {
            return null;
        }
    }

    /** 目标 JDK 的 javaHome 在本机不存在时（如 Linux 上配置了 Windows 路径），回退到当前运行的 JDK。 */
    /**
     * 给 JDK 列表补 {@code available} 字段（本机 bin/java 是否存在）。
     *
     * <p>VM 上只装了 JDK8，但配置里登记了 jdk11/jdk17，120 个组合里有 80 个实际不可用。
     * 不标出来的话，调用方选到不可用的 JDK 会看到「切换成功」但 JDK 根本没变。</p>
     */
    private java.util.List<Map<String, Object>> annotateJdkAvailability(
            java.util.List<RuntimeProperties.JavaOption> jdks) {
        java.util.List<Map<String, Object>> out = new java.util.ArrayList<>();
        if (jdks == null) return out;
        for (RuntimeProperties.JavaOption jdk : jdks) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", jdk.getId());
            m.put("label", jdk.getLabel());
            m.put("javaHome", jdk.getJavaHome());
            m.put("major", jdk.getMajor());
            m.put("available", jdkAvailable(jdk.getId(), jdk.getJavaHome()));
            out.add(m);
        }
        return out;
    }

    /** javaHome 下是否有可执行的 bin/java（Windows 为 java.exe）。 */
    private boolean javaHomeUsable(String javaHome) {
        if (isBlank(javaHome)) return false;
        try {
            Path bin = Paths.get(javaHome).resolve("bin");
            if (!Files.isDirectory(bin)) return false;
            boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
            Path exe = bin.resolve(windows ? "java.exe" : "java");
            return Files.isRegularFile(exe);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * JDK 是否可用。
     *
     * <p>配置里的 javaHome 是「开发机视角」的路径，部署机上往往不同（VM 配的是
     * {@code <JDK8_HOME>}，实际装在
     * {@code <JDK8_HOME>}）。所以除了路径探测，
     * 还要认「当前进程正跑在这个大版本上」——那就说明这个 JDK 是可用的。</p>
     */
    private boolean jdkAvailable(String jdkId, String javaHome) {
        if (javaHomeUsable(javaHome)) return true;
        Integer want = parseJdkMajor(jdkId);
        return want != null && want == currentJavaMajor();
    }

    /** 从 jdk8 / jdk11 / jdk17 这类 id 里取大版本号。 */
    private Integer parseJdkMajor(String jdkId) {
        if (isBlank(jdkId)) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("([0-9]+)").matcher(jdkId);
        if (!m.find()) return null;
        try {
            return Integer.parseInt(m.group(1));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 当前 JVM 的大版本号（1.8.0_191 → 8；11.0.2 → 11）。 */
    private int currentJavaMajor() {
        String v = System.getProperty("java.version", "");
        if (v.startsWith("1.")) {
            String[] parts = v.split("\\.");
            if (parts.length > 1) {
                try {
                    return Integer.parseInt(parts[1]);
                } catch (NumberFormatException ignore) {
                }
            }
            return 8;
        }
        int dot = v.indexOf('.');
        String head = dot > 0 ? v.substring(0, dot) : v;
        try {
            return Integer.parseInt(head);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** 该组合为什么切不了；可用返回 null。 */
    private String runtimeUnavailableReason(RuntimeProperties.RuntimeOption opt) {
        if (!jdkAvailable(opt.getJavaId(), opt.getJavaHome())) {
            return "jdk not installed on this host: " + opt.getJavaHome();
        }
        return null;
    }

    private String resolveJavaHome(RuntimeProperties.RuntimeOption target) {
        String configured = target.getJavaHome();
        if (!isBlank(configured)) {
            Path bin = Paths.get(configured).resolve("bin");
            if (Files.isDirectory(bin)) return configured;
        }
        String current = System.getProperty("java.home");
        log.warn("target javaHome '{}' not found on this host, fallback to {}", configured, current);
        return current;
    }

    /**
     * 写重启脚本。Windows 的 powershell.exe(5.1) 默认按 ANSI 读取 .ps1，
     * 若项目路径含中文（如“靶场”）会乱码导致 Set-Location 失败、热切换重启不起来。
     * 因此 Windows 脚本统一写成 UTF-8 with BOM，PowerShell 5.1 才能正确识别。
     */
    private void writeRestartScript(Path script, String content, boolean windows) throws IOException {
        byte[] body = content.getBytes(StandardCharsets.UTF_8);
        if (windows) {
            byte[] out = new byte[3 + body.length];
            out[0] = (byte) 0xEF;
            out[1] = (byte) 0xBB;
            out[2] = (byte) 0xBF;
            System.arraycopy(body, 0, out, 3, body.length);
            Files.write(script, out, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.CREATE);
        } else {
            Files.write(script, body, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.CREATE);
        }
    }

    /** 原子写 pom：先写临时文件再 ATOMIC_MOVE，避免中途崩溃截断源文件。 */
    private void writePomAtomically(Path pom, String content) throws IOException {
        Path dir = pom.getParent();
        Path tmp = Files.createTempFile(dir, "pom.xml.", ".tmp");
        Files.write(tmp, content.getBytes(StandardCharsets.UTF_8), StandardOpenOption.TRUNCATE_EXISTING);
        try {
            Files.move(tmp, pom, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException e) {
            Files.move(tmp, pom, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String replacePomProperty(Path pom, String pomText, String propertyName, String value) throws IOException {
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("<" + java.util.regex.Pattern.quote(propertyName) + ">[^<]+</" + java.util.regex.Pattern.quote(propertyName) + ">");
        java.util.regex.Matcher matcher = pattern.matcher(pomText);
        if (!matcher.find()) throw new IOException(propertyName + " property not found in " + pom);
        return matcher.replaceFirst(java.util.regex.Matcher.quoteReplacement("<" + propertyName + ">" + value + "</" + propertyName + ">"));
    }

    private String buildRestartScript(boolean windows, Path projectDir, Path mavenRepo,
                                      RuntimeProperties.RuntimeOption target, Path logFile,
                                      Path matrixJar, Path[] thin, String javaHome) {
        String maven = isBlank(properties.getMaven()) ? "mvn" : properties.getMaven();
        String repoArg = "-Dmaven.repo.local=" + mavenRepo.toString();
        int port = properties.getPort();

        if (windows) {
            StringBuilder sb = new StringBuilder();
            sb.append("Start-Sleep -Seconds 2\r\n");
            sb.append("$env:JAVA_HOME = '").append(psEscape(javaHome)).append("'\r\n");
            sb.append("$env:Path = \"$env:JAVA_HOME\\bin;$env:Path\"\r\n");
            sb.append("Set-Location '").append(psEscape(projectDir.toString())).append("'\r\n");
            if (thin != null || matrixJar != null) {
                sb.append("$owner = Get-NetTCPConnection -LocalPort ").append(port)
                  .append(" -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty OwningProcess\r\n");
                sb.append("if ($owner) { Stop-Process -Id $owner -Force -ErrorAction SilentlyContinue }\r\n");
                sb.append("Start-Sleep -Milliseconds 600\r\n");
                if (thin != null) {
                    // 瘦身启动器：内核 jar + libs 指定版本的三个依赖
                    String cp = thin[0] + ";" + thin[1] + ";" + thin[2] + ";" + thin[3];
                    // 必须用 Start-Process 让新 JVM 脱离 restart.ps1。
                    // 直接 `& java ...` 时新 JVM 是 PowerShell 的子进程，父进程一退出
                    // Windows 会把整棵进程树回收，表现为「切换后端口再也不起来」（实测掉线原因）。
                    sb.append("Start-Process -FilePath \"$env:JAVA_HOME\\bin\\java.exe\"")
                      .append(" -ArgumentList @('-cp', '").append(psEscape(cp))
                      .append("', 'org.springframework.boot.loader.PropertiesLauncher')")
                      .append(" -WorkingDirectory '").append(psEscape(projectDir.toString())).append("'")
                      .append(" -RedirectStandardOutput '").append(psEscape(logFile.toString())).append("'")
                      .append(" -RedirectStandardError '").append(psEscape(logFile.toString() + ".err")).append("'")
                      .append(" -WindowStyle Hidden\r\n");
                } else {
                    sb.append("Start-Process -FilePath \"$env:JAVA_HOME\\bin\\java.exe\"")
                      .append(" -ArgumentList @('-jar', '").append(psEscape(matrixJar.toString())).append("')")
                      .append(" -WorkingDirectory '").append(psEscape(projectDir.toString())).append("'")
                      .append(" -RedirectStandardOutput '").append(psEscape(logFile.toString())).append("'")
                      .append(" -RedirectStandardError '").append(psEscape(logFile.toString() + ".err")).append("'")
                      .append(" -WindowStyle Hidden\r\n");
                }
            } else {
                sb.append("& '").append(psEscape(maven)).append("' '").append(psEscape(repoArg))
                  .append("' compile spring-boot:run '-DskipTests' *> '").append(psEscape(logFile.toString())).append("'\r\n");
            }
            return sb.toString();
        }

        StringBuilder sb = new StringBuilder();
        sb.append("#!/usr/bin/env bash\n");
        sb.append("sleep 2\n");
        sb.append("export JAVA_HOME='").append(shEscape(javaHome)).append("'\n");
        sb.append("export PATH=\"$JAVA_HOME/bin:$PATH\"\n");
        sb.append("cd '").append(shEscape(projectDir.toString())).append("'\n");
        sb.append("PORT=\"${SERVER_PORT:-").append(port).append("}\"\n");
        sb.append("kill_port() {\n");
        sb.append("  if command -v fuser >/dev/null 2>&1; then fuser -k -n tcp \"$PORT\" >/dev/null 2>&1 && return 0; fi\n");
        sb.append("  if command -v lsof >/dev/null 2>&1; then lsof -ti \"tcp:$PORT\" 2>/dev/null | xargs -r kill -9 >/dev/null 2>&1 && return 0; fi\n");
        sb.append("  if command -v ss >/dev/null 2>&1; then ss -lptn \"sport = :$PORT\" 2>/dev/null | grep -oE 'pid=[0-9]+' | cut -d= -f2 | sort -u | xargs -r kill -9 >/dev/null 2>&1; fi\n");
        sb.append("}\n");
        if (thin != null) {
            String cp = thin[0] + ":" + thin[1] + ":" + thin[2] + ":" + thin[3];
            sb.append("kill_port || true\n");
            sb.append("sleep 1\n");
            sb.append("exec \"$JAVA_HOME/bin/java\" -XX:TieredStopAtLevel=1 -Xverify:none -cp '")
              .append(shEscape(cp)).append("' org.springframework.boot.loader.PropertiesLauncher >> '")
              .append(shEscape(logFile.toString())).append("' 2>&1\n");
        } else if (matrixJar != null) {
            sb.append("kill_port || true\n");
            sb.append("sleep 1\n");
            sb.append("exec \"$JAVA_HOME/bin/java\" -XX:TieredStopAtLevel=1 -Xverify:none -jar '")
              .append(shEscape(matrixJar.toString())).append("' >> '").append(shEscape(logFile.toString())).append("' 2>&1\n");
        } else {
            sb.append("'").append(shEscape(maven)).append("' '").append(shEscape(repoArg))
              .append("' compile spring-boot:run -DskipTests > '").append(shEscape(logFile.toString())).append("' 2>&1\n");
        }
        return sb.toString();
    }

    private Path resolveMavenRepo(Path projectDir) {
        String configured = properties.getMavenRepo();
        if (isBlank(configured)) {
            configured = "poc-temp/maven-repo";
        }
        Path repo = Paths.get(configured);
        if (!repo.isAbsolute()) {
            repo = projectDir.resolve(repo);
        }
        return repo.toAbsolutePath().normalize();
    }

    private String declaredFastjsonVersion() {
        String fromJar = runningMatrixVersion();
        return fromJar != null ? fromJar : declaredPomProperty("fastjson.version", currentLibraryFastjsonVersion());
    }
    private String declaredCommonsIoVersion() { return declaredPomProperty("commons.io.version", currentLibraryCommonsIoVersion()); }
    private String declaredMysqlVersion() { return declaredPomProperty("mysql.version", currentLibraryMysqlVersion()); }

    /**
     * 若当前进程是用 runtimes/fastjson-&lt;ver&gt;.jar 启动的，返回该版本号。
     * 矩阵 jar 启动不会改写 pom，此时 pom 里的声明值已过期，必须以启动 jar 为准，
     * 否则前端会一直判定「未切换完成」。
     *
     * <p>判定顺序：java.class.path（java -jar 时即 jar 路径）→ CodeSource。
     * Spring Boot fat jar 的 CodeSource 是 jar: 协议，Paths.get 会失败，故以前者为主。</p>
     */
    private String runningMatrixVersion() {
        String[] combo = runningComboVersions();
        if (combo != null) return combo[0];
        String jarName = runningJarName();
        if (jarName == null) return null;
        java.util.regex.Matcher single = java.util.regex.Pattern
                .compile("^fastjson-([0-9.]+)\\.jar$").matcher(jarName);
        return single.matches() ? single.group(1) : null;
    }

    /**
     * 当前进程启动所用的「版本标识 jar」文件名。
     * 覆盖三种启动方式：java -jar 矩阵 jar、-cp 瘦身启动器（libs/fastjson-x.jar）、fat jar。
     */
    private String runningJarName() {
        String cp = System.getProperty("java.class.path");
        if (!isBlank(cp)) {
            // 瘦身启动器：libs 里带 fastjson-<ver>.jar
            for (String part : cp.split(java.io.File.pathSeparator)) {
                Path p = Paths.get(part);
                String name = p.getFileName() == null ? "" : p.getFileName().toString();
                if (name.matches("^fastjson-[0-9.]+\\.jar$")) return name;
            }
            for (String part : cp.split(java.io.File.pathSeparator)) {
                Path p = Paths.get(part);
                String name = p.getFileName() == null ? "" : p.getFileName().toString();
                if (name.matches("^fastjson-.+\\.jar$")) return name;
            }
        }
        try {
            java.security.CodeSource codeSrc = RuntimeController.class.getProtectionDomain().getCodeSource();
            if (codeSrc != null && codeSrc.getLocation() != null) {
                String path = codeSrc.getLocation().getPath();
                int bang = path.indexOf("!/");
                if (bang > 0) path = path.substring(0, bang);
                String name = path.substring(path.lastIndexOf('/') + 1);
                if (name.matches("^fastjson-.+\\.jar$")) return name;
            }
        } catch (Exception ignore) {
        }
        return null;
    }

    private String declaredPomProperty(String propertyName, String fallback) {
        try {
            Path pom = Paths.get(properties.getProjectDir()).toAbsolutePath().normalize().resolve("pom.xml");
            String text = new String(Files.readAllBytes(pom), StandardCharsets.UTF_8);
            if (text.startsWith("\uFEFF")) text = text.substring(1);
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("<" + java.util.regex.Pattern.quote(propertyName) + ">([^<]+)</" + java.util.regex.Pattern.quote(propertyName) + ">").matcher(text);
            if (matcher.find()) return matcher.group(1).trim();
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private String currentLibraryFastjsonVersion() {
        // 矩阵 jar 启动时以 jar 名为准：fastjson 1.2.80 的 JSON.VERSION 常量仍写着 1.2.76
        // （上游已知问题），直接用常量会让前端适用性判断错位。
        String matrix = runningMatrixVersion();
        if (matrix != null) return matrix;
        try { return (String) JSON.class.getField("VERSION").get(null); } catch (Exception e) { return "unknown"; }
    }

    /** 原始 JSON.VERSION 常量，仅用于诊断展示，不参与任何判定。 */
    private String rawFastjsonVersionConstant() {
        try { return (String) JSON.class.getField("VERSION").get(null); } catch (Exception e) { return "unknown"; }
    }

    /** 全组合矩阵 jar 或瘦身启动器 libs 声明的 {fastjson, commons-io, mysql}；识别不出返回 null。 */
    private String[] runningComboVersions() {
        String cp = System.getProperty("java.class.path");
        if (isBlank(cp)) return null;
        String fj = null, cio = null, my = null;
        for (String part : cp.split(java.io.File.pathSeparator)) {
            Path p = Paths.get(part);
            String n = p.getFileName() == null ? "" : p.getFileName().toString();
            java.util.regex.Matcher m;
            if ((m = java.util.regex.Pattern.compile("^fastjson-([0-9.]+)\\.jar$").matcher(n)).matches()) fj = m.group(1);
            else if ((m = java.util.regex.Pattern.compile("^commons-io-([0-9.]+)\\.jar$").matcher(n)).matches()) cio = m.group(1);
            else if ((m = java.util.regex.Pattern.compile("^mysql-connector-java-([0-9.]+)\\.jar$").matcher(n)).matches()) my = m.group(1);
        }
        // 矩阵 jar：从文件名解析
        if (fj == null) {
            String jarName = runningJarName();
            if (jarName != null) {
                java.util.regex.Matcher m = COMBO_JAR.matcher(jarName);
                if (m.matches()) return new String[]{m.group(1), m.group(2), m.group(3)};
            }
        }
        if (fj == null || cio == null || my == null) return null;
        return new String[]{fj, cio, my};
    }

    private String currentLibraryCommonsIoVersion() {
        // 全组合矩阵 jar 以文件名声明依赖组合，优先采用（Package 版本在 fat jar 里可能为 null）
        String[] combo = runningComboVersions();
        if (combo != null) return combo[1];
        try {
            Package pkg = Class.forName("org.apache.commons.io.IOUtils").getPackage();
            String version = pkg == null ? null : pkg.getImplementationVersion();
            return isBlank(version) ? "unknown" : version;
        } catch (Exception e) {
            return "unknown";
        }
    }

    private String currentLibraryMysqlVersion() {
        String[] combo = runningComboVersions();
        if (combo != null) return combo[2];
        String[] classes = {"com.mysql.jdbc.Driver", "com.mysql.cj.jdbc.Driver"};
        for (String className : classes) {
            try {
                Package pkg = Class.forName(className).getPackage();
                String version = pkg == null ? null : pkg.getImplementationVersion();
                if (!isBlank(version)) return version;
            } catch (Exception ignored) {
            }
        }
        return "unknown";
    }

    private String currentPid() {
        String name = ManagementFactory.getRuntimeMXBean().getName();
        int idx = name.indexOf('@');
        return idx > 0 ? name.substring(0, idx) : name;
    }

    private Map<String, Object> fail(Map<String, Object> result, String message) {
        result.put("success", false);
        result.put("message", message);
        return result;
    }

    private boolean isBlank(String value) { return value == null || value.trim().isEmpty(); }
    private String psEscape(String value) { return value.replace("'", "''"); }
    private String shEscape(String value) { return value.replace("'", "'\"'\"'"); }

    public static class SwitchRequest {
        private String id;
        private String javaId;
        private String fastjsonVersion;
        private String commonsIoVersion;
        private String mysqlVersion;
        private String token;
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getJavaId() { return javaId; }
        public void setJavaId(String javaId) { this.javaId = javaId; }
        public String getFastjsonVersion() { return fastjsonVersion; }
        public void setFastjsonVersion(String fastjsonVersion) { this.fastjsonVersion = fastjsonVersion; }
        public String getCommonsIoVersion() { return commonsIoVersion; }
        public void setCommonsIoVersion(String commonsIoVersion) { this.commonsIoVersion = commonsIoVersion; }
        public String getMysqlVersion() { return mysqlVersion; }
        public void setMysqlVersion(String mysqlVersion) { this.mysqlVersion = mysqlVersion; }
        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
    }
}
