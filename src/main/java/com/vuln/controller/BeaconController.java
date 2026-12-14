package com.vuln.controller;

import com.vuln.session.RunService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 验证回连接口：payload/命令执行后主动回连这里，证明“确实执行了”。
 * 仅本机靶场使用；rid 关联到具体 run，证据会显示在对应会话的结果面板。
 */
@RestController
public class BeaconController {

    private final RunService runService;

    public BeaconController(RunService runService) {
        this.runService = runService;
    }

    @PostMapping("/api/verify/beacon")
    public ResponseEntity<Map<String, Object>> beacon(@RequestParam("rid") String rid,
                                      @RequestParam(value = "k", required = false) String k,
                                      @RequestBody(required = false) String body,
                                      HttpServletRequest request) {
        String data = (body != null && !body.trim().isEmpty()) ? body.trim() : "beacon";
        boolean ok = runService.addEvidence(rid, "beacon", data + " [" + request.getRemoteAddr() + "]");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", ok);
        if (!ok) m.put("message", "run not found: " + rid);
        return ok ? ResponseEntity.ok(m) : ResponseEntity.status(404).body(m);
    }

    @PostMapping("/api/verify/output")
    public ResponseEntity<Map<String, Object>> output(@RequestParam(value = "rid", required = false) String rid,
                                      @RequestParam(value = "sid", required = false) String sid,
                                      @RequestParam(value = "k", required = false) String k,
                                      @RequestBody(required = false) String body,
                                      HttpServletRequest request) {
        String data = body == null ? "" : body;
        boolean ok = false;
        if (rid != null && !rid.isEmpty()) {
            ok = runService.addEvidence(rid, "output", data) && runService.setOutput(rid, data);
        } else if (sid != null && !sid.isEmpty()) {
            ok = runService.addOutputBySid(sid, data);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", ok);
        if (!ok) m.put("message", "run/session not found");
        return ok ? ResponseEntity.ok(m) : ResponseEntity.status(404).body(m);
    }

    @GetMapping("/api/verify/ping")
    public Map<String, Object> ping() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", true);
        m.put("msg", "verify endpoint alive");
        return m;
    }
}
