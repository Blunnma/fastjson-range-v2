package com.vuln.session;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 一次受管运行（含验证证据与产物）。 */
public class RunRecord {
    public String rid;
    public String sid;
    public String scenarioId;
    public String endpoint;
    public String dir;
    public String status;        // running / done / failed
    public String verifyStatus;  // success / no_evidence
    public String parseResult;
    public int parseStatus;      // HTTP 状态码（0=请求未发出）
    public String output;
    public String payloadRendered;
    public long createdAt;
    public long finishedAt;
    public long expiresAt;
    public long bytes;
    public List<Map<String, Object>> artifacts = new ArrayList<>();
    public List<Evidence> evidence = new ArrayList<>();
    /** 判定结论：{success, reason, checks:[{name, ok, detail}]} */
    public Map<String, Object> verdict = new LinkedHashMap<>();
    /** 本次期望（parse-ok / artifact / error:<关键字> / auto） */
    public String expected;
}
