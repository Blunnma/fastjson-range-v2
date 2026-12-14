package com.vuln.controller;

import com.vuln.config.LabProperties;
import com.vuln.session.CleanupService;
import com.vuln.session.RunService;
import com.vuln.session.SessionContext;
import com.vuln.session.WorkspaceService;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 会话（租户）级：用量查询、写文件产物清理与一键清理。
 */
@RestController
@RequestMapping("/api/session")
public class SessionController {

    private final RunService runService;
    private final WorkspaceService workspace;
    private final CleanupService cleanupService;
    private final LabProperties props;

    @Value("${server.port:7070}")
    private int port;

    public SessionController(RunService runService, WorkspaceService workspace, CleanupService cleanupService, LabProperties props) {
        this.runService = runService;
        this.workspace = workspace;
        this.cleanupService = cleanupService;
        this.props = props;
    }

    /** 返回可用于“命令执行后回显”的 helper 命令；粘贴到命令执行链即可把输出回传到本会话。 */
    @GetMapping("/helper-info")
    public Map<String, Object> helperInfo(@RequestParam(value = "cmd", required = false) String cmd) {
        String sid = SessionContext.get();
        String command = (cmd == null || cmd.trim().isEmpty()) ? "id; uname -a" : cmd.trim();
        String b64 = Base64.getEncoder().encodeToString(command.getBytes(StandardCharsets.UTF_8));
        String base = props.getCallbackBase() == null || props.getCallbackBase().trim().isEmpty()
                ? ("http://127.0.0.1:" + port) : props.getCallbackBase().trim();
        String sh = workspace.helperSh().toString();
        String win = workspace.helperCmd().toString();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sid", sid);
        m.put("os", System.getProperty("os.name"));
        m.put("callbackBase", base);
        m.put("shPath", sh);
        m.put("cmdPath", win);
        m.put("command", command);
        m.put("base64", b64);
        m.put("shCommand", sh + " " + sid + " " + b64 + " " + base);
        m.put("winCommand", "cmd /c " + win + " " + sid + " " + b64 + " " + base);
        return m;
    }

    @GetMapping("/id")
    public Map<String, Object> id() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sid", SessionContext.get());
        return m;
    }

    @GetMapping("/usage")
    public Map<String, Object> usage() {
        return runService.usage(SessionContext.get());
    }

    @PostMapping("/cleanup")
    public Map<String, Object> cleanup() {
        int n = runService.cleanupSession(SessionContext.get());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", true);
        m.put("cleaned", n);
        return m;
    }

    /** 写文件产物清单（webroot / legacy write+read / 会话运行目录）。 */
    @GetMapping("/writes")
    public Map<String, Object> writes() {
        return cleanupService.status(SessionContext.get());
    }

    /** 清理写文件产物：scope=runs|webroot|legacy|all（默认 all）。 */
    @PostMapping("/cleanup-writes")
    public Map<String, Object> cleanupWrites(@RequestBody(required = false) String body) {
        String scope = "all";
        if (body != null && !body.trim().isEmpty()) {
            try {
                JSONObject j = JSON.parseObject(body);
                String s = j.getString("scope");
                if (s != null && !s.trim().isEmpty()) scope = s.trim();
            } catch (Exception ignore) {
            }
        }
        Map<String, Object> resp = cleanupService.cleanup(SessionContext.get(), scope);
        // 同步清掉内存中的 run 记录，避免刷新后又显示“已清理”的 run
        if ("runs".equals(scope) || "all".equals(scope)) {
            runService.cleanupSession(SessionContext.get());
        }
        return resp;
    }
}
