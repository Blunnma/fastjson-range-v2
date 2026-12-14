package com.vuln.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.parser.Feature;
import com.alibaba.fastjson.parser.ParserConfig;
import com.vuln.config.LabPaths;
import com.vuln.config.RuntimeProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * FastJSON 漏洞复现 API。
 *
 * <p>提供 login / parse / jndi / bcel / raw / jsontype-bound / templates 等复现端点，
 * 用于演示不同版本 Fastjson 的 autoType、JNDI、BCEL、TemplatesImpl 等利用链。</p>
 *
 * <p>并发说明：Fastjson 的 autoType 开关挂在全局 {@link ParserConfig} 单例上，
 * 该单例不是为并发切换设计的。为避免多个请求互相踩踏（A 请求开启、B 请求 finally 关闭），
 * 所有会改动全局解析状态的端点统一用 {@link #parseLock} 串行化；这在单机靶场场景完全够用。</p>
 */
@RestController
@RequestMapping("/api")
public class FastjsonController {

    private static final Logger log = LoggerFactory.getLogger(FastjsonController.class);

    private volatile boolean hasAutoTypeMethod = true;
    private volatile boolean hasAcceptMethod = true;
    private volatile Boolean lastAutoTypeState;
    private volatile ClassLoader jsonTypeLabClassLoader;

    /** 串行化全局 ParserConfig 的“开启-解析-恢复”，避免并发请求相互影响。 */
    private final ReentrantLock parseLock = new ReentrantLock();

    private final RuntimeProperties runtimeProperties;
    private final LabPaths labPaths;

    public FastjsonController(RuntimeProperties runtimeProperties, LabPaths labPaths) {
        this.runtimeProperties = runtimeProperties;
        this.labPaths = labPaths;
        // 启动时确保全局 autoType 处于关闭状态（默认安全姿态）
        disableAutoType();
    }

    /** 通过反射开启全局 autoType（部分版本没有该方法，例如 1.2.24 默认始终开启）。 */
    private void enableAutoType() {
        try {
            Method m = ParserConfig.class.getMethod("setAutoTypeSupport", boolean.class);
            m.invoke(ParserConfig.getGlobalInstance(), true);
            lastAutoTypeState = Boolean.TRUE;
        } catch (NoSuchMethodException e) {
            hasAutoTypeMethod = false;
            lastAutoTypeState = Boolean.TRUE;
        } catch (Exception e) {
            log.warn("enableAutoType error: {}", e.getMessage());
        }
    }

    /** 关闭全局 autoType。 */
    private void disableAutoType() {
        try {
            Method m = ParserConfig.class.getMethod("setAutoTypeSupport", boolean.class);
            m.invoke(ParserConfig.getGlobalInstance(), false);
            lastAutoTypeState = Boolean.FALSE;
        } catch (NoSuchMethodException e) {
            hasAutoTypeMethod = false;
            // 1.2.24 没有开关，autoType 恒为开启，无法关闭
            lastAutoTypeState = Boolean.TRUE;
        } catch (Exception e) {
            log.warn("disableAutoType error: {}", e.getMessage());
        }
    }

    /** 查询全局 autoType 是否开启；方法缺失（1.2.24）视为开启。 */
    private boolean isAutoTypeEnabled() {
        try {
            Method m = ParserConfig.class.getMethod("isAutoTypeSupport");
            boolean v = (boolean) m.invoke(ParserConfig.getGlobalInstance());
            lastAutoTypeState = v;
            return v;
        } catch (NoSuchMethodException e) {
            hasAutoTypeMethod = false;
            return true;
        } catch (Exception e) {
            // 不再 fail-open 静默返回 true：优先返回上一次已知状态
            return lastAutoTypeState != null ? lastAutoTypeState : true;
        }
    }

    /** 关闭 ASM（用于某些链在 IDE/JDK 差异下的稳定性）。 */
    private void disableAsm() {
        try {
            Method m = ParserConfig.class.getMethod("setAsmEnable", boolean.class);
            m.invoke(ParserConfig.getGlobalInstance(), false);
        } catch (Exception e) {
            log.warn("disableAsm error: {}", e.getMessage());
        }
    }

    /** 把类加入全局 accept 白名单（通过反射，兼容不同版本签名）。 */
    private void addAccept(String className) {
        if (!hasAcceptMethod) return;
        try {
            Method m = ParserConfig.class.getMethod("addAccept", String.class);
            m.invoke(ParserConfig.getGlobalInstance(), className);
        } catch (NoSuchMethodException e) {
            hasAcceptMethod = false;
        } catch (Exception e) {
            log.warn("addAccept error: {}", e.getMessage());
        }
    }

    /**
     * 当前运行期 FastJSON 版本号。
     *
     * <p>优先用「启动时 classpath 上的 fastjson jar 文件名」判定，{@code JSON.VERSION} 常量仅作兜底。
     * 原因：fastjson 1.2.80 的 {@code JSON.VERSION} 常量写的是 {@code 1.2.76}（上游 bug），
     * 直接读常量会让调用方误判为「切换没生效」。瘦身启动器按 {@code libs/fastjson-<ver>.jar}
     * 拼接 classpath，文件名才是真实版本。</p>
     */
    private String version() {
        String fromJar = versionFromClasspath();
        if (fromJar != null) return fromJar;
        return rawVersionConstant();
    }

    /** 从 classpath 上的 fastjson-<ver>.jar 解析版本；解析不到返回 null。 */
    private String versionFromClasspath() {
        String cp = System.getProperty("java.class.path");
        if (cp == null || cp.trim().isEmpty()) return null;
        java.util.regex.Pattern single = java.util.regex.Pattern.compile("^fastjson-([0-9.]+)\\.jar$");
        java.util.regex.Pattern combo = java.util.regex.Pattern
                .compile("^fastjson-([0-9.]+)__cio-[0-9.]+__mysql-[0-9.]+\\.jar$");
        for (String part : cp.split(java.io.File.pathSeparator)) {
            java.nio.file.Path p;
            try {
                p = java.nio.file.Paths.get(part);
            } catch (Exception e) {
                continue;
            }
            if (p.getFileName() == null) continue;
            String name = p.getFileName().toString();
            java.util.regex.Matcher m = combo.matcher(name);
            if (m.matches()) return m.group(1);
            m = single.matcher(name);
            if (m.matches()) return m.group(1);
        }
        return null;
    }

    /** {@code JSON.VERSION} 原始常量值（诊断用，可能是上游写错的旧版本号）。 */
    private String rawVersionConstant() {
        try {
            return (String) JSON.class.getField("VERSION").get(null);
        } catch (Exception e) {
            return "unknown";
        }
    }

    /** 统一响应结构。 */
    private Map<String, Object> resp(boolean ok, String type, String data, String msg, String ep) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("endpoint", ep);
        r.put("fastjsonVersion", version());
        r.put("autoTypeEnabled", isAutoTypeEnabled());
        r.put("success", ok);
        if (type != null) r.put("parsedType", type);
        if (data != null) r.put("parsedData", data);
        if (msg != null) r.put("message", msg);
        return r;
    }

    // ========== 端点 1：基础登录演示（仅演示，不做鉴权） ==========
    /**
     * @JSONType typed-bind 实验用的 DTO。
     *
     * <p>{@code payload} / {@code items} 是刻意留下的注入点：typed-bind 时 fastjson 会按字段
     * 声明的静态类型（{@code Object} / {@code List<Object>}）反序列化，若内部带 {@code @type}
     * 就会走 autoType 检查。没有这两个字段时，任何 {@code @type} 都会被静默丢弃，
     * 导致 1.2.66–1.2.83 的 @JSONType 资源探测路径完全无法验证。</p>
     */
    public static class JsonTypeBoundDto {
        private int x;
        /** 注入点：Object 类型可承载 @type。 */
        public Object payload;
        /** 注入点：集合元素可承载 @type。 */
        public java.util.List<Object> items;
        public int getX() { return x; }
        public void setX(int x) { this.x = x; }
        @Override
        public String toString() {
            return "JsonTypeBoundDto{x=" + x
                    + ", payload=" + (payload == null ? "null" : payload.getClass().getName())
                    + ", items=" + (items == null ? "null" : items.size() + " items")
                    + "}";
        }
    }

    @PostMapping(value = "/login", consumes = "application/json")
    public Map<String, Object> login(@RequestBody String body) {
        log.debug("[api/login] {}", body);
        parseLock.lock();
        try {
            JSONObject json = JSON.parseObject(body);
            String u = json.getString("username");
            json.getString("password");
            return resp(true, "JSONObject", json.toJSONString(),
                "login demo parsed, username=" + u, "/api/login");
        } catch (Exception e) {
            return resp(false, null, null,
                "parse error: " + e.getClass().getSimpleName() + ": " + e.getMessage(), "/api/login");
        } finally {
            parseLock.unlock();
        }
    }

    // ========== 端点 2：通用 autoType 解析 ==========
    @PostMapping(value = "/parse", consumes = "application/json")
    public Map<String, Object> parse(@RequestBody String body) {
        log.debug("[api/parse] {}", body);
        parseLock.lock();
        boolean previous = isAutoTypeEnabled();
        enableAutoType();
        try {
            Object parsed = JSON.parse(body);
            return resp(true, parsed == null ? "null" : parsed.getClass().getName(), String.valueOf(parsed),
                null, "/api/parse");
        } catch (Exception e) {
            return resp(false, null, null,
                "parse failed: " + e.getClass().getSimpleName() + ": " + e.getMessage(), "/api/parse");
        } finally {
            if (!previous) disableAutoType();
            parseLock.unlock();
        }
    }

    // ========== 端点 2b：参数注入位（POST 表单 / GET 查询 / Cookie） ==========
    /**
     * 把 JSON 当作「某个参数的值」来解析，覆盖真实渗透里常见的三种注入位置：
     *
     * <ul>
     *   <li>POST {@code application/x-www-form-urlencoded} 的 {@code data} 字段</li>
     *   <li>GET 查询参数 {@code data}（URL 编码）</li>
     *   <li>Cookie {@code data}（URL 编码）</li>
     * </ul>
     *
     * <p>三个位置按 {@code body → query → cookie} 顺序取第一个非空值，行为与 {@code /api/parse} 一致
     * （仅本请求内开 autoType）。加这个端点的原因：{@code /api/parse} 只吃原始 JSON body，
     * 表单/GET/Cookie 三种注入位无法实测。</p>
     */
    @RequestMapping(value = "/parse-param", method = {RequestMethod.POST, RequestMethod.GET})
    public Map<String, Object> parseParam(
            @RequestParam(value = "data", required = false) String paramData,
            @RequestBody(required = false) String body,
            HttpServletRequest request) {
        String source = null;
        String raw = null;
        // 1) POST 表单 / GET 查询参数
        if (paramData != null && !paramData.trim().isEmpty()) {
            raw = paramData;
            source = "param";
        }
        // 2) 原始 body（兼容直接 POST JSON 字符串）
        if (raw == null && body != null && !body.trim().isEmpty()) {
            String trimmed = body.trim();
            // 表单编码形式 data=xxx
            if (trimmed.startsWith("data=")) {
                try {
                    trimmed = java.net.URLDecoder.decode(trimmed.substring(5), "UTF-8");
                } catch (Exception ignore) {
                }
            }
            raw = trimmed;
            source = "body";
        }
        // 3) Cookie
        // 注意：Spring 的 @RequestBody(required=false) 在某些请求上会让 Cookie 头不可见，
        // 这里直接读原始 Cookie 头兜底，保证 Cookie 注入位一定能取到值。
        if (raw == null) {
            String cookieHeader = request == null ? null : request.getHeader("Cookie");
            if (cookieHeader != null) {
                for (String pair : cookieHeader.split(";")) {
                    int eq = pair.indexOf('=');
                    if (eq <= 0) continue;
                    if (!"data".equals(pair.substring(0, eq).trim())) continue;
                    String value = pair.substring(eq + 1).trim();
                    if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                        value = value.substring(1, value.length() - 1);
                    }
                    try {
                        raw = java.net.URLDecoder.decode(value, "UTF-8");
                    } catch (Exception ignore) {
                        raw = value;
                    }
                    source = "cookie";
                    break;
                }
            }
        }
        if (raw == null && request != null && request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                if ("data".equals(c.getName())) {
                    try {
                        raw = java.net.URLDecoder.decode(c.getValue(), "UTF-8");
                        source = "cookie";
                    } catch (Exception ignore) {
                        raw = c.getValue();
                        source = "cookie";
                    }
                    break;
                }
            }
        }
        if (raw == null) {
            Map<String, Object> r = resp(false, null, null,
                "missing 'data' parameter (use form field, query param, or cookie named 'data')",
                "/api/parse-param");
            r.put("injectionPoint", null);
            return r;
        }

        log.debug("[api/parse-param/{}] {}", source, raw);
        parseLock.lock();
        boolean previous = isAutoTypeEnabled();
        enableAutoType();
        try {
            Object parsed = JSON.parse(raw);
            Map<String, Object> r = resp(true,
                parsed == null ? "null" : parsed.getClass().getName(),
                String.valueOf(parsed), null, "/api/parse-param");
            r.put("injectionPoint", source);
            return r;
        } catch (Exception e) {
            Map<String, Object> r = resp(false, null, null,
                "parse failed: " + e.getClass().getSimpleName() + ": " + e.getMessage(), "/api/parse-param");
            r.put("injectionPoint", source);
            return r;
        } finally {
            if (!previous) disableAutoType();
            parseLock.unlock();
        }
    }

    // ========== 端点 3：JNDI 专用解析 ==========
    @PostMapping(value = "/jndi", consumes = "application/json")
    public Map<String, Object> jndi(@RequestBody String body) {
        log.debug("[api/jndi] {}", body);
        parseLock.lock();
        boolean previous = isAutoTypeEnabled();
        enableAutoType();
        disableAsm();
        addAccept("com.sun.rowset.JdbcRowSetImpl");
        addAccept("com.sun.rowset.*");
        addAccept("com.sun.jndi.*");
        try {
            Object parsed = JSON.parseObject(body);
            return resp(true, parsed == null ? "null" : parsed.getClass().getName(), String.valueOf(parsed),
                "JNDI allowlist prepared for JdbcRowSetImpl / com.sun.jndi", "/api/jndi");
        } catch (Exception e) {
            log.warn("JNDI parse failed: {}", e.getMessage());
            return resp(false, null, null,
                "JNDI failed: " + e.getClass().getSimpleName() + ": " + e.getMessage(), "/api/jndi");
        } finally {
            if (!previous) disableAutoType();
            parseLock.unlock();
        }
    }

    // ========== 端点 4：BCEL 专用解析 ==========
    @PostMapping(value = "/bcel", consumes = "application/json")
    public Map<String, Object> bcel(@RequestBody String body) {
        log.debug("[api/bcel] {}", body);
        parseLock.lock();
        boolean previous = isAutoTypeEnabled();
        enableAutoType();
        addAccept("org.apache.tomcat.dbcp.*");
        addAccept("org.apache.tomcat.*");
        addAccept("com.sun.org.apache.bcel.*");
        try {
            Object parsed = JSON.parseObject(body);
            String msg = "Tomcat DBCP / BCEL allowlist prepared";
            if (body.contains("BCEL")) msg += " (BCEL payload detected)";
            return resp(true, parsed == null ? "null" : parsed.getClass().getName(), String.valueOf(parsed), msg, "/api/bcel");
        } catch (Exception e) {
            return resp(false, null, null,
                "BCEL failed: " + e.getClass().getSimpleName() + ": " + e.getMessage(), "/api/bcel");
        } finally {
            if (!previous) disableAutoType();
            parseLock.unlock();
        }
    }

    // ========== 端点 5：默认关闭 autoType 的原始解析 ==========
    @PostMapping(value = "/raw", consumes = "application/json")
    public Map<String, Object> raw(@RequestBody String body) {
        log.debug("[api/raw] {}", body);
        parseLock.lock();
        disableAutoType();
        try {
            Object parsed = JSON.parseObject(body);
            return resp(true, parsed == null ? "null" : parsed.getClass().getName(), String.valueOf(parsed),
                "raw parse with default autoType OFF", "/api/raw");
        } catch (Exception e) {
            String err = e.getClass().getSimpleName() + ": " + e.getMessage();
            String hint = "";
            if (err.contains("autoType") || err.contains("deny") || err.contains("not support")) {
                hint = " (autoType blocked; this matches the default closed state)";
            }
            return resp(false, null, null, "raw parse failed: " + err + hint, "/api/raw");
        } finally {
            parseLock.unlock();
        }
    }

    // ========== 端点 6：Fastjson 1.2.83 @JSONType typed-bind 实验 ==========
    @PostMapping(value = "/jsontype-bound", consumes = "application/json")
    public Map<String, Object> jsonTypeBound(@RequestBody String body) {
        log.debug("[api/jsontype-bound] {}", body);
        parseLock.lock();
        try {
            disableAutoType();
            ClassLoader loader = ensureJsonTypeLabClassLoader();
            ParserConfig.getGlobalInstance().setDefaultClassLoader(loader);
            Object parsed = JSON.parseObject(body, JsonTypeBoundDto.class);
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("ok", true);
            r.put("data", String.valueOf(parsed));
            return r;
        } catch (Throwable t) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("ok", false);
            String msg = t.getClass().getSimpleName();
            if (t.getMessage() != null && !t.getMessage().trim().isEmpty()) {
                msg += ": " + t.getMessage();
            }
            r.put("error", msg);
            return r;
        } finally {
            parseLock.unlock();
        }
    }

    // ========== 端点 7：TemplatesImpl（需要 SupportNonPublicField） ==========
    @PostMapping(value = "/templates", consumes = "application/json")
    public Map<String, Object> templates(@RequestBody String body) {
        log.debug("[api/templates] {}", body);
        parseLock.lock();
        boolean previous = isAutoTypeEnabled();
        enableAutoType();
        // TemplatesImpl 需要私有字段赋值；JSON.parseObject(text, Feature...) 的返回类型是 JSONObject，
        // 根节点为 @type 对象时会抛 ClassCastException，因此这里用 JSON.parse(text, Feature...) 按 Object 接收。
        addAccept("com.sun.org.apache.xalan.internal.xsltc.trax.TemplatesImpl");
        addAccept("com.sun.org.apache.xalan.*");
        try {
            Object parsed = JSON.parse(body, Feature.SupportNonPublicField);
            String type = parsed == null ? "null" : parsed.getClass().getName();
            return resp(true, type, String.valueOf(parsed),
                "Feature.SupportNonPublicField parser for TemplatesImpl (autoType + allowlist)", "/api/templates");
        } catch (Throwable e) {
            return resp(false, null, null,
                "Templates failed: " + e.getClass().getSimpleName() + ": " + e.getMessage(), "/api/templates");
        } finally {
            if (!previous) disableAutoType();
            parseLock.unlock();
        }
    }

    // ========== 端点 8：环境 / gadget 能力信息 ==========
    @GetMapping("/info")
    public Map<String, Object> info() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("projectDir", labPaths.root().toString().replace('\\', '/'));
        String declaredFastjsonVersion = declaredFastjsonVersion();
        info.put("fastjsonVersion", declaredFastjsonVersion);
        info.put("fastjsonLibraryVersion", version());
        // 实际加载版本 vs 上游常量值：1.2.80 的 JSON.VERSION 常量写的是 1.2.76（上游 bug），
        // 两个值都暴露出来，调用方才能区分「切换没生效」和「常量写错」。
        info.put("fastjsonVersionConstant", rawVersionConstant());
        info.put("declaredFastjsonVersion", declaredFastjsonVersion);
        String declaredCommonsIoVersion = declaredCommonsIoVersion();
        info.put("commonsIoVersion", declaredCommonsIoVersion);
        info.put("commonsIoLibraryVersion", currentLibraryCommonsIoVersion());
        info.put("declaredCommonsIoVersion", declaredCommonsIoVersion);
        String declaredMysqlVersion = declaredMysqlVersion();
        info.put("mysqlVersion", declaredMysqlVersion);
        info.put("mysqlLibraryVersion", currentLibraryMysqlVersion());
        info.put("declaredMysqlVersion", declaredMysqlVersion);
        info.put("autoTypeEnabled", isAutoTypeEnabled());
        info.put("hasAutoTypeMethod", hasAutoTypeMethod);
        info.put("jdkVersion", System.getProperty("java.version"));
        info.put("javaHome", System.getProperty("java.home"));
        info.put("osName", System.getProperty("os.name"));
        info.put("pid", currentPid());
        RuntimeProperties.RuntimeOption current = runtimeProperties.findCurrent(System.getProperty("java.version"), declaredFastjsonVersion, declaredCommonsIoVersion, declaredMysqlVersion);
        info.put("currentRuntimeId", current == null ? null : current.getId());
        info.put("currentJavaId", current == null ? null : current.getJavaId());
        info.put("currentCommonsIoVersion", declaredCommonsIoVersion);
        info.put("currentMysqlVersion", declaredMysqlVersion);
        ClassLoader jsonTypeLoader = ensureJsonTypeLabClassLoader();
        info.put("jsonTypeLab", jsonTypeLabCondition(jsonTypeLoader));

        Map<String, Boolean> gadgets = new LinkedHashMap<>();
        gadgets.put("JdbcRowSetImpl", classExists("com.sun.rowset.JdbcRowSetImpl"));
        gadgets.put("TomcatDBCP", classExists("org.apache.tomcat.dbcp.dbcp2.BasicDataSource"));
        gadgets.put("BCEL ClassLoader", classExists("com.sun.org.apache.bcel.internal.util.ClassLoader"));
        gadgets.put("Commons-IO 2.7+ Counters", classExists("org.apache.commons.io.file.Counters"));
        gadgets.put("MySQL 5.x JDBC4Connection", classExists("com.mysql.jdbc.JDBC4Connection"));
        gadgets.put("MySQL 5.x Interceptor", classExists("com.mysql.jdbc.interceptors.ServerStatusDiffInterceptor"));
        gadgets.put("MySQL 6/8 Driver", classExists("com.mysql.cj.jdbc.Driver"));
        gadgets.put("Spring Boot LaunchedURLClassLoader", classExists("org.springframework.boot.loader.LaunchedURLClassLoader"));
        info.put("availableGadgets", gadgets);

        info.put("endpoints", new String[]{
            "GET  /                    - Home page",
            "POST /api/login           - Basic JSON.parseObject login demo",
            "POST /api/parse           - Generic autoType parser; autoType is enabled only during this request",
            "POST /api/jndi            - JNDI dedicated parser; autoType is enabled only during this request",
            "POST /api/bcel            - BCEL dedicated parser; autoType is enabled only during this request",
            "POST /api/raw             - Raw parser with default autoType OFF behavior",
            "POST /api/jsontype-bound  - Fastjson 1.2.83 @JSONType typed-bind lab; autoType forced OFF",
            "POST /api/templates       - TemplatesImpl parser with SupportNonPublicField",
            "POST /api/tools/encode-command - BCEL / TemplatesImpl encoding tool",
            "POST /api/tools/check-class    - Dependency class existence check",
            "GET  /api/info            - Runtime version and gadget capability info"
        });
        return info;
    }

    private String declaredFastjsonVersion() {
        return declaredPomProperty("fastjson.version", version());
    }

    private String declaredCommonsIoVersion() {
        return declaredPomProperty("commons.io.version", currentLibraryCommonsIoVersion());
    }

    private String declaredMysqlVersion() {
        return declaredPomProperty("mysql.version", currentLibraryMysqlVersion());
    }

    /** 从 classpath 上匹配给定正则的 jar 文件名里取第 1 组；找不到返回 null。 */
    private String versionFromClasspathJar(String regex) {
        String cp = System.getProperty("java.class.path");
        if (cp == null || cp.trim().isEmpty()) return null;
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(regex);
        for (String part : cp.split(java.io.File.pathSeparator)) {
            java.nio.file.Path p;
            try {
                p = java.nio.file.Paths.get(part);
            } catch (Exception e) {
                continue;
            }
            if (p.getFileName() == null) continue;
            java.util.regex.Matcher m = pattern.matcher(p.getFileName().toString());
            if (m.matches()) return m.group(1);
        }
        return null;
    }

    private String declaredPomProperty(String propertyName, String fallback) {
        try {
            Path pom = labPaths.resolve("pom.xml");
            String text = new String(Files.readAllBytes(pom), StandardCharsets.UTF_8);
            if (text.startsWith("\uFEFF")) {
                text = text.substring(1);
            }
            java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("<" + java.util.regex.Pattern.quote(propertyName) + ">([^<]+)</" + java.util.regex.Pattern.quote(propertyName) + ">")
                .matcher(text);
            if (matcher.find()) {
                return matcher.group(1).trim();
            }
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private String currentLibraryCommonsIoVersion() {
        // 瘦身启动器下 commons-io 由 libs/commons-io-<ver>.jar 提供，文件名最可靠；
        // MANIFEST 的 Implementation-Version 在部分构建里缺失。
        String fromJar = versionFromClasspathJar("^commons-io-([0-9.]+)\\.jar$");
        if (fromJar != null) return fromJar;
        try {
            Package pkg = Class.forName("org.apache.commons.io.IOUtils", false, probeClassLoader()).getPackage();
            String version = pkg == null ? null : pkg.getImplementationVersion();
            return version == null || version.trim().isEmpty() ? "unknown" : version;
        } catch (Exception e) {
            return "unknown";
        }
    }

    private String currentLibraryMysqlVersion() {
        String fromJar = versionFromClasspathJar("^mysql-connector-java-([0-9.]+)\\.jar$");
        if (fromJar != null) return fromJar;
        String[] classes = {"com.mysql.jdbc.Driver", "com.mysql.cj.jdbc.Driver"};
        for (String className : classes) {
            try {
                Package pkg = Class.forName(className, false, probeClassLoader()).getPackage();
                String version = pkg == null ? null : pkg.getImplementationVersion();
                if (version != null && !version.trim().isEmpty()) {
                    return version;
                }
            } catch (Exception ignored) {
            }
        }
        return "unknown";
    }

    private ClassLoader probeClassLoader() {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        return loader != null ? loader : FastjsonController.class.getClassLoader();
    }

    /** 只探测类是否存在，不触发目标类的静态初始化（initialize=false）。 */
    private boolean classExists(String name) {
        try {
            Class.forName(name, false, probeClassLoader());
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    private ClassLoader ensureJsonTypeLabClassLoader() {
        ClassLoader cached = jsonTypeLabClassLoader;
        if (cached != null) return cached;
        synchronized (this) {
            if (jsonTypeLabClassLoader != null) return jsonTypeLabClassLoader;
            try {
                org.springframework.boot.loader.jar.JarFile.registerUrlProtocolHandler();
                List<URL> urls = new ArrayList<>();
                String cp = System.getProperty("java.class.path", "");
                String[] entries = cp.split(java.util.regex.Pattern.quote(File.pathSeparator));
                for (String entry : entries) {
                    if (entry == null || entry.trim().isEmpty()) continue;
                    File file = new File(entry);
                    URL url = file.toURI().toURL();
                    if (file.isFile() && entry.toLowerCase().endsWith(".jar")) {
                        urls.add(new URL("jar:" + url.toExternalForm() + "!/"));
                    } else {
                        urls.add(url);
                    }
                }
                ClassLoader parent = ClassLoader.getSystemClassLoader().getParent();
                jsonTypeLabClassLoader = new org.springframework.boot.loader.LaunchedURLClassLoader(
                    urls.toArray(new URL[0]), parent);
            } catch (Throwable t) {
                log.warn("init @JSONType lab classloader error: {}", t.getMessage());
                jsonTypeLabClassLoader = ParserConfig.class.getClassLoader();
            }
            return jsonTypeLabClassLoader;
        }
    }

    private Map<String, Object> jsonTypeLabCondition(ClassLoader loader) {
        Map<String, Object> m = new LinkedHashMap<>();
        String fj = version();
        int jdk = parseJavaMajor(System.getProperty("java.version"));
        m.put("endpoint", "/api/jsontype-bound");
        m.put("parseMode", "JSON.parseObject(body, JsonTypeBoundDto.class)");
        m.put("autoTypeEnabled", isAutoTypeEnabled());
        m.put("fastjsonVersion", fj);
        m.put("fastjsonInRange", versionBetween(fj, "1.2.66", "1.2.83"));
        m.put("jdkMajor", jdk);
        m.put("jdk8", jdk == 8);
        m.put("jdk9Plus", jdk >= 9);
        m.put("classLoader", loader == null ? null : loader.getClass().getName());
        m.put("launchedUrlClassLoader", loader instanceof org.springframework.boot.loader.LaunchedURLClassLoader);
        m.put("referenceLab", "dinosn/fastjson-jsontype-rce-lab");
        m.put("expectedResourceProbe", "jar:http:..HOST:PORT.probe!.POC -> HTTP/JAR resource lookup");
        m.put("jdkBehavior", jdk == 8 ? "JDK8: remote class-load condition" : (jdk >= 9 ? "JDK9+: usually observable as SSRF/resource probe" : "unknown JDK behavior"));
        m.put("conditionSummary", "Fastjson 1.2.66-1.2.83 + typed-bind + autoType OFF + Spring Boot LaunchedURLClassLoader; JDK8 for full remote class-load condition");
        return m;
    }

    private boolean versionBetween(String value, String min, String max) {
        if (value == null || value.trim().isEmpty() || "unknown".equals(value)) return false;
        return compareVersion(value, min) >= 0 && compareVersion(value, max) <= 0;
    }

    private int compareVersion(String a, String b) {
        int[] av = parseVersion(a);
        int[] bv = parseVersion(b);
        for (int i = 0; i < Math.max(av.length, bv.length); i++) {
            int x = i < av.length ? av[i] : 0;
            int y = i < bv.length ? bv[i] : 0;
            if (x != y) return x - y;
        }
        return 0;
    }

    private int[] parseVersion(String version) {
        String[] parts = version.replaceAll("[^0-9.].*$", "").split("\\.");
        int[] out = new int[Math.max(3, parts.length)];
        for (int i = 0; i < parts.length && i < out.length; i++) {
            try { out[i] = Integer.parseInt(parts[i]); } catch (Exception ignored) { out[i] = 0; }
        }
        return out;
    }

    private int parseJavaMajor(String javaVersion) {
        if (javaVersion == null || javaVersion.trim().isEmpty()) return -1;
        String[] parts = javaVersion.split("\\.");
        try {
            if ("1".equals(parts[0]) && parts.length > 1) return Integer.parseInt(parts[1]);
            return Integer.parseInt(parts[0].replaceAll("[^0-9].*", ""));
        } catch (Exception e) {
            return -1;
        }
    }

    private String currentPid() {
        String name = ManagementFactory.getRuntimeMXBean().getName();
        int idx = name.indexOf('@');
        return idx > 0 ? name.substring(0, idx) : name;
    }
}
