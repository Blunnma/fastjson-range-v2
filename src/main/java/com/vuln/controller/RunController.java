package com.vuln.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.vuln.session.RunRecord;
import com.vuln.session.RunService;
import com.vuln.session.SessionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 受管运行：创建 run（渲染 ${RUN_*} + 执行 + 取证）、查询、清理。
 */
@RestController
@RequestMapping("/api/poc")
public class RunController {
    private static final Logger log = LoggerFactory.getLogger(RunController.class);

    private final RunService runService;

    public RunController(RunService runService) {
        this.runService = runService;
    }

    @PostMapping("/run")
    public ResponseEntity<?> run(@RequestBody String body) {
        String sid = SessionContext.get();
        JSONObject j;
        try {
            j = JSON.parseObject(body);
        } catch (Exception e) {
            log.warn("reject /api/poc/run: invalid json body, length={}, err={}",
                    body == null ? 0 : body.length(), e.getMessage());
            return ResponseEntity.badRequest().body(err("请求体不是合法 JSON"));
        }
        if (j == null) {
            return ResponseEntity.badRequest().body(err("请求体不能为 null"));
        }
        String scenarioId = j.getString("scenarioId");
        String endpoint = j.getString("endpoint");
        String payload = j.getString("payload");
        String userAgent = j.getString("userAgent");
        String expected = j.getString("expected");
        boolean useBurpProxy = Boolean.TRUE.equals(j.getBoolean("useBurpProxy"));
        RunRecord rec = runService.createRun(sid, scenarioId, endpoint, payload, userAgent, useBurpProxy, expected);
        return ResponseEntity.ok(rec);
    }

    @GetMapping("/run/{rid}")
    public ResponseEntity<?> get(@PathVariable String rid) {
        RunRecord rec = runService.get(rid, SessionContext.get());
        if (rec == null) return ResponseEntity.status(404).body(err("run 不存在或不属于当前会话"));
        return ResponseEntity.ok(rec);
    }

    @PostMapping("/run/{rid}/cleanup")
    public ResponseEntity<?> cleanup(@PathVariable String rid) {
        boolean ok = runService.cleanup(rid, SessionContext.get());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", ok);
        return ok ? ResponseEntity.ok(m) : ResponseEntity.status(404).body(err("run 不存在或不属于当前会话"));
    }

    private Map<String, Object> err(String msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("success", false);
        m.put("message", msg);
        return m;
    }
}
