package com.vuln.session;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 运行结果判定器：把「HTTP 状态 + 解析回显 + 产物 + 证据」归一成可读结论。
 *
 * 设计目标：专家模式里直接粘贴文章里的 payload 就能得到稳定、可预期的判定，
 * 不依赖任何额外参数；同时把「链已触发 / 被 autoType 拦截 / 版本不匹配 / 未触发」
 * 区分清楚，避免把「链已打进去但外部服务缺失」误判为失败。
 *
 * 判定状态（state）：
 *  - success   ：命中期望（解析成功 / 产物落地 / 链触发特征 / 报错回显）
 *  - chain     ：出现 gadget 链已触发的特征（如 set property error, autoCommit）
 *  - blocked   ：被 autoType 拦截（版本/配置不符）
 *  - failed    ：未触发
 *
 * 期望类型（expected）：
 *  - auto（默认）：自动推断
 *  - parse-ok       ：HTTP 200 且 success=true
 *  - artifact       ：出现产物文件
 *  - chain          ：出现链触发特征（chainReached 非空即通过）
 *  - any-error      ：出现任意异常回显
 *  - error:关键字    ：回显包含关键字
 */
public final class RunVerdict {

    private RunVerdict() {}

    /** gadget 链已触发的特征（说明反序列化走到了危险 setter/getter，只是外部依赖可能缺失）。 */
    private static final String[][] CHAIN_MARKERS = {
        {"set property error, autoCommit", "JdbcRowSetImpl.autoCommit → JNDI 查询已发起"},
        {"set property error, userOverridesAsString", "C3P0 userOverridesAsString → 二次反序列化入口已命中"},
        {"set property error, dataSourceName", "JdbcRowSetImpl.dataSourceName 已赋值"},
        {"set property error, driverClassName", "BCEL BasicDataSource.driverClassName 已赋值"},
        {"set property error, classpathList", "Groovy classpathList 已赋值"},
        {"set property error, driver", "MyBatis UnpooledDataSource.driver 已赋值"},
        {"set property error, fileName", "AspectJ BasicCompilationUnit.fileName 已赋值"},
        {"Cannot load JDBC driver class", "DataSource.driverClassName 已被解析（驱动加载阶段）"},
        {"driverClassName", "BasicDataSource.driverClassName 已赋值"},
        {"JdbcRowSetImpl", "JdbcRowSetImpl 已实例化"},
        {"newTransformer", "TemplatesImpl.newTransformer 已调用"},
        {"defineClass", "BCEL/自定义 ClassLoader 已加载字节码"},
        {"getConnection", "DataSource.getConnection 已调用"},
        {"HexAsciiSerializedMap", "C3P0 二次反序列化入口已命中"},
        {"classpathList", "Groovy CompilerConfiguration.classpathList 已赋值"},
        {"BasicCompilationUnit", "AspectJ BasicCompilationUnit 已构造"},
        {"BOMInputStream", "Commons-IO BOMInputStream 已构造"},
        {"URLReader", "Commons-IO URLReader 已构造"},
        {"statementInterceptors", "MySQL statementInterceptors 已设置"},
        {"autoDeserialize", "MySQL autoDeserialize 已设置"},
        {"UnpooledDataSource", "MyBatis UnpooledDataSource 已实例化"},
        {"JNDIConfiguration", "commons-configuration JNDIConfiguration 已实例化"},
        {"JndiObjectFactory", "Shiro JndiObjectFactory 已实例化"},
        {"LockableFileWriter", "LockableFileWriter 已构造"},
        {"MarshalOutputStream", "MarshalOutputStream 已构造"},
        {"WriterOutputStream", "WriterOutputStream 已构造"}
    };

    private static final String[] BLOCK_MARKERS = {
        "autoType is not support",
        "not support autoType",
        "autoType not support",
        "is not support",
        "autoType is not supported"
    };

    public static Map<String, Object> judge(RunRecord rec, String expected) {
        String exp = (expected == null || expected.trim().isEmpty()) ? "auto" : expected.trim();
        List<Map<String, Object>> checks = new ArrayList<>();

        JSONObject body = null;
        try {
            if (rec.parseResult != null && rec.parseResult.trim().startsWith("{")) {
                body = JSON.parseObject(rec.parseResult);
            }
        } catch (Exception ignore) {
        }

        boolean httpOk = rec.parseStatus >= 200 && rec.parseStatus < 300;
        checks.add(check("http", httpOk, "HTTP " + (rec.parseStatus == 0 ? "未发出请求" : String.valueOf(rec.parseStatus))));

        Boolean apiSuccess = null;
        if (body != null) {
            Object s = body.get("success");
            if (s instanceof Boolean) apiSuccess = (Boolean) s;
            else if (s != null) apiSuccess = Boolean.parseBoolean(String.valueOf(s));
        }
        checks.add(check("api-success", apiSuccess == null ? httpOk : apiSuccess,
            apiSuccess == null ? "响应无 success 字段，按 HTTP 状态判定" : "success=" + apiSuccess));

        int artifactCount = rec.artifacts == null ? 0 : rec.artifacts.size();
        checks.add(check("artifacts", artifactCount > 0, "产物 " + artifactCount + " 个"));

        int evidenceCount = rec.evidence == null ? 0 : rec.evidence.size();
        boolean hasOutput = rec.output != null && !rec.output.trim().isEmpty();
        checks.add(check("evidence", evidenceCount > 0 || hasOutput, "证据 " + evidenceCount + " 条" + (hasOutput ? " + 输出" : "")));

        String text = fullText(body, rec.parseResult);
        String chainMarker = detectChain(text);
        boolean blocked = detectBlocked(text);
        String errText = errorText(body, rec.parseResult);

        checks.add(check("chain-marker", !chainMarker.isEmpty(), chainMarker.isEmpty() ? "无链触发特征" : chainMarker));
        checks.add(check("blocked", !blocked, blocked ? "被 autoType 拦截" : "未被拦截"));
        checks.add(check("error-echo", !errText.isEmpty(), errText.isEmpty() ? "无异常回显" : trim(errText, 160)));

        if ("auto".equals(exp)) exp = inferExpected(rec.endpoint, artifactCount, chainMarker, blocked, errText, rec.payloadRendered);

        String state;
        String reason;
        switch (exp) {
            case "parse-ok":
                if (httpOk && (apiSuccess == null || apiSuccess)) { state = "success"; reason = "解析成功（HTTP " + rec.parseStatus + "）"; }
                else if (!chainMarker.isEmpty()) { state = "chain"; reason = "解析报错但链已触发：" + chainMarker; }
                else if (blocked) { state = "blocked"; reason = "被 autoType 拦截，需切换受影响版本：" + trim(errText, 200); }
                else { state = "failed"; reason = "解析未成功：" + trim(errText, 200); }
                break;
            case "artifact":
                if (artifactCount > 0) { state = "success"; reason = "已产生 " + artifactCount + " 个产物文件"; }
                else if (!chainMarker.isEmpty()) { state = "chain"; reason = "链已触发但未落地文件：" + chainMarker; }
                else { state = "failed"; reason = "未产生产物文件"; }
                break;
            case "chain":
                if (!chainMarker.isEmpty()) { state = "success"; reason = "链已触发：" + chainMarker; }
                else if (blocked) { state = "blocked"; reason = "被 autoType 拦截，需切换受影响版本：" + trim(errText, 200); }
                else if (artifactCount > 0) { state = "success"; reason = "已产生产物文件（链副作用）"; }
                else { state = "failed"; reason = "未命中链特征；回显：" + trim(errText, 200); }
                break;
            case "any-error":
                if (!errText.isEmpty()) { state = "success"; reason = "出现异常回显：" + trim(errText, 200); }
                else { state = "failed"; reason = "未出现异常回显"; }
                break;
            default:
                if (exp.startsWith("error:")) {
                    String kw = exp.substring("error:".length()).trim();
                    boolean hit = !kw.isEmpty() && (text.contains(kw));
                    state = hit ? "success" : "failed";
                    reason = hit ? "命中关键字「" + kw + "」" : "未命中关键字「" + kw + "」；回显：" + trim(errText, 200);
                } else {
                    boolean ok = (httpOk && (apiSuccess == null || apiSuccess)) || artifactCount > 0 || evidenceCount > 0 || !chainMarker.isEmpty();
                    state = ok ? "success" : "failed";
                    reason = ok ? "请求已执行并返回结果" : "执行失败或无结果";
                }
        }

        Map<String, Object> verdict = new LinkedHashMap<>();
        verdict.put("success", "success".equals(state));
        verdict.put("state", state);
        verdict.put("expected", exp);
        verdict.put("chainReached", !chainMarker.isEmpty());
        verdict.put("blocked", blocked);
        verdict.put("reason", reason);
        verdict.put("checks", checks);
        return verdict;
    }

    private static String detectChain(String text) {
        if (text == null || text.isEmpty()) return "";
        for (String[] m : CHAIN_MARKERS) {
            if (text.contains(m[0])) return m[1] + "（" + m[0] + "）";
        }
        return "";
    }

    private static boolean detectBlocked(String text) {
        if (text == null) return false;
        String low = text.toLowerCase();
        for (String b : BLOCK_MARKERS) {
            if (low.contains(b.toLowerCase())) return true;
        }
        return false;
    }

    /** 探测型 payload 的特征（报错探测/版本探测：预期结果就是「解析报错」而不是解析成功）。 */
    private static final String[] PROBE_MARKERS = {
        "java.lang.AutoCloseable",
        "java.lang.Class",
        "java.net.Inet4Address",
        "java.net.InetSocketAddress",
        "AutoCloseable"
    };

    /** payload 是否为畸形 JSON（语法不完整/引号错位等），这是报错探测的核心手段。 */
    private static boolean isMalformedJson(String payload) {
        if (payload == null || payload.trim().isEmpty()) return false;
        String t = payload.trim();
        if (!t.startsWith("{") && !t.startsWith("[")) return false;
        try {
            JSON.parse(t);
            return false;
        } catch (Exception e) {
            return true;
        }
    }

    /** payload 是否为探测型（含探测特征类名，或畸形 JSON）。 */
    private static boolean isProbePayload(String payload) {
        if (payload == null || payload.isEmpty()) return false;
        if (isMalformedJson(payload)) return true;
        for (String m : PROBE_MARKERS) {
            if (payload.contains(m)) return true;
        }
        return false;
    }

    /** 未显式指定 expected 时，按端点与回显推断一个合理期望。 */
    private static String inferExpected(String endpoint, int artifactCount, String chainMarker, boolean blocked,
                                        String errText, String payload) {
        if (artifactCount > 0) return "artifact";
        if (!chainMarker.isEmpty()) return "chain";
        if (blocked) return "parse-ok";
        String ep = endpoint == null ? "" : endpoint;
        boolean hasErr = errText != null && !errText.isEmpty();
        // 报错探测类端点：出现语法/解析异常本身就是预期结果
        if ((ep.contains("/raw") || ep.contains("/jsontype")) && hasErr) return "any-error";
        // 探测型 payload（畸形 JSON / AutoCloseable 等探针）：报错回显即为命中，与端点无关
        if (isProbePayload(payload) && hasErr) return "any-error";
        return "parse-ok";
    }

    private static String fullText(JSONObject body, String raw) {
        StringBuilder sb = new StringBuilder();
        if (body != null) sb.append(body.toJSONString());
        if (raw != null) sb.append(' ').append(raw);
        return sb.toString();
    }

    private static String errorText(JSONObject body, String raw) {
        if (body != null) {
            for (String k : new String[]{"message", "error", "exception", "msg"}) {
                Object v = body.get(k);
                if (v != null && !String.valueOf(v).trim().isEmpty()) return String.valueOf(v);
            }
        }
        if (raw != null && raw.contains("\"success\":false")) return trim(raw, 300);
        return "";
    }

    private static Map<String, Object> check(String name, boolean ok, String detail) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("ok", ok);
        m.put("detail", detail);
        return m;
    }

    private static String trim(String s, int n) {
        if (s == null) return "";
        String t = s.replaceAll("\\s+", " ").trim();
        return t.length() <= n ? t : t.substring(0, n) + "…";
    }
}
