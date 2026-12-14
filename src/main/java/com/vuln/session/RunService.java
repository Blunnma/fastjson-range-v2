package com.vuln.session;

import com.vuln.config.LabProperties;
import com.vuln.config.RuntimeProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 受管运行 + 验证证据 + 产物生命周期（TTL/配额）管理。
 * 单机多租户：所有记录按 sid 隔离。
 */
@Service
public class RunService {

    private static final Logger log = LoggerFactory.getLogger(RunService.class);

    /** 内存中保留的运行记录上限，超出后按创建时间淘汰最旧的，避免长时间运行内存膨胀。 */
    private static final int MAX_RUN_RECORDS = 500;
    private static final int MAX_LAST_OUTPUTS = 200;
    private final Map<String, RunRecord> runs = new ConcurrentHashMap<>();
    private final WorkspaceService workspace;
    private final LabProperties props;
    private final RuntimeProperties runtimeProperties;

    @Value("${server.port:7070}")
    private int port;

    public RunService(WorkspaceService workspace, LabProperties props, RuntimeProperties runtimeProperties) {
        this.workspace = workspace;
        this.props = props;
        this.runtimeProperties = runtimeProperties;
    }

    public RunRecord createRun(String sid, String scenarioId, String endpoint, String payload, String userAgent) {
        return createRun(sid, scenarioId, endpoint, payload, userAgent, false);
    }

    public RunRecord createRun(String sid, String scenarioId, String endpoint, String payload, String userAgent, boolean useBurpProxy) {
        return createRun(sid, scenarioId, endpoint, payload, userAgent, useBurpProxy, null);
    }

    public RunRecord createRun(String sid, String scenarioId, String endpoint, String payload, String userAgent, boolean useBurpProxy, String expected) {
        enforceQuota(sid);
        String rid = workspace.newRunId();
        RunRecord rec = new RunRecord();
        rec.rid = rid;
        rec.sid = sid;
        rec.scenarioId = scenarioId;
        rec.endpoint = (endpoint == null || endpoint.trim().isEmpty()) ? "/api/parse" : endpoint.trim();
        rec.expected = expected;
        rec.status = "running";
        rec.createdAt = System.currentTimeMillis();
        rec.dir = workspace.runDir(sid, rid).toString();
        try {
            workspace.prepare(sid, rid);
        } catch (IOException e) {
            rec.status = "failed";
            rec.parseResult = "创建运行目录失败: " + e.getMessage();
            rec.finishedAt = System.currentTimeMillis();
            rec.expiresAt = rec.finishedAt + ttlMillis();
            rec.verdict = RunVerdict.judge(rec, expected);
            runs.put(rid, rec);
            return rec;
        }
        rec.payloadRendered = workspace.renderPayload(payload, sid, rid);
        runs.put(rid, rec);
        evictRunsIfNeeded();

        ExecResult er = executeInternal(rec.endpoint, rec.payloadRendered, userAgent, useBurpProxy);
        rec.parseResult = er.body;
        rec.parseStatus = er.status;
        rec.artifacts = workspace.scan(sid, rid);
        // 兼容 JSP 写文件链：全局 webroot 在运行期间新增的文件也纳入本次产物（容器化前的过渡方案）
        try {
            rec.artifacts.addAll(workspace.scanRecent(workspace.root().resolve("webroot"), rec.createdAt, "webroot/"));
        } catch (Exception ignore) {
        }
        rec.bytes = workspace.size(workspace.runDir(sid, rid));
        rec.status = "done";
        rec.finishedAt = System.currentTimeMillis();
        rec.expiresAt = rec.finishedAt + ttlMillis();
        rec.verdict = RunVerdict.judge(rec, expected);
        rec.verifyStatus = Boolean.TRUE.equals(rec.verdict.get("success")) ? "success"
            : ("chain".equals(rec.verdict.get("state")) ? "chain_reached"
            : ("blocked".equals(rec.verdict.get("state")) ? "blocked" : "no_evidence"));
        return rec;
    }

    private static class ExecResult {
        String body;
        int status;
    }

    private ExecResult executeInternal(String endpoint, String payload, String userAgent, boolean useBurpProxy) {
        ExecResult result = new ExecResult();
        try {
            SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
            f.setConnectTimeout(5000);
            f.setReadTimeout(15000);
            if (useBurpProxy) {
                String bp = runtimeProperties.getBurpProxy();
                if (bp != null && bp.contains(":")) {
                    String host = bp.substring(0, bp.lastIndexOf(':')).trim();
                    int p = Integer.parseInt(bp.substring(bp.lastIndexOf(':') + 1).trim());
                    f.setProxy(new java.net.Proxy(java.net.Proxy.Type.HTTP, new java.net.InetSocketAddress(host, p)));
                }
            }
            RestTemplate rt = new RestTemplate(f);
            HttpHeaders h = new HttpHeaders();
            h.setContentType(MediaType.APPLICATION_JSON);
            if (userAgent != null && !userAgent.trim().isEmpty()) {
                h.set("User-Agent", userAgent.trim());
            }
            HttpEntity<String> entity = new HttpEntity<>(payload == null ? "" : payload, h);
            String url = "http://127.0.0.1:" + port + endpoint;
            ResponseEntity<String> resp = rt.postForEntity(url, entity, String.class);
            result.body = resp.getBody();
            result.status = resp.getStatusCodeValue();
            return result;
        } catch (org.springframework.web.client.HttpStatusCodeException e) {
            // 4xx/5xx 也要保留响应体，否则判定拿不到真实回显
            result.body = e.getResponseBodyAsString();
            result.status = e.getRawStatusCode();
            return result;
        } catch (Exception e) {
            result.body = "{\"success\":false,\"message\":\"执行请求失败: " + e.getMessage() + "\"}";
            result.status = 0;
            return result;
        }
    }

    /** 超过上限时按 createdAt 淘汰最旧记录（只清内存索引，磁盘产物由 CleanupService 的 TTL 负责）。 */
    private void evictRunsIfNeeded() {
        if (runs.size() <= MAX_RUN_RECORDS) return;
        java.util.List<RunRecord> all = new java.util.ArrayList<>(runs.values());
        all.sort(java.util.Comparator.comparingLong(r -> r.createdAt));
        int toRemove = runs.size() - MAX_RUN_RECORDS;
        for (int i = 0; i < toRemove && i < all.size(); i++) {
            runs.remove(all.get(i).rid);
        }
        log.debug("evicted {} run records, remaining={}", toRemove, runs.size());
    }
    public RunRecord get(String rid, String sid) {
        RunRecord rec = runs.get(rid);
        if (rec == null || (sid != null && !sid.equals(rec.sid))) return null;
        // 证据可能稍后由 beacon 到达，实时刷新一次
        rec.artifacts = workspace.scan(sid, rid);
        try {
            rec.artifacts.addAll(workspace.scanRecent(workspace.root().resolve("webroot"), rec.createdAt, "webroot/"));
        } catch (Exception ignore) {
        }
        rec.bytes = workspace.size(workspace.runDir(sid, rid));
        rec.verdict = RunVerdict.judge(rec, rec.expected);
        rec.verifyStatus = Boolean.TRUE.equals(rec.verdict.get("success")) ? "success"
            : ("chain".equals(rec.verdict.get("state")) ? "chain_reached"
            : ("blocked".equals(rec.verdict.get("state")) ? "blocked" : "no_evidence"));
        return rec;
    }

    public boolean addEvidence(String rid, String channel, String data) {
        RunRecord rec = runs.get(rid);
        if (rec == null) return false;
        synchronized (rec.evidence) {
            rec.evidence.add(new Evidence(Instant.now().toString(), channel, data));
        }
        if (!rec.artifacts.isEmpty() || !rec.evidence.isEmpty()) rec.verifyStatus = "success";
        return true;
    }

    public boolean setOutput(String rid, String text) {
        RunRecord rec = runs.get(rid);
        if (rec == null) return false;
        rec.output = text;
        return true;
    }

    /** helper 只带 sid 回传时，归属到该会话最近一次 run。 */
    public boolean addOutputBySid(String sid, String text) {
        RunRecord latest = null;
        for (RunRecord rec : runs.values()) {
            if (sid != null && sid.equals(rec.sid) && (latest == null || rec.createdAt > latest.createdAt)) {
                latest = rec;
            }
        }
        if (latest != null) {
            latest.output = text;
            synchronized (latest.evidence) {
                latest.evidence.add(new Evidence(Instant.now().toString(), "output", text));
            }
            latest.verifyStatus = "success";
        }
        // 兜底：追加到全局输出缓冲，便于诊断
        lastOutputs.put(sid == null ? "" : sid, text);
        return latest != null;
    }

    private final Map<String, String> lastOutputs = new java.util.LinkedHashMap<String, String>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
            return size() > MAX_LAST_OUTPUTS;
        }
    };

    public String lastOutput(String sid) {
        return lastOutputs.get(sid == null ? "" : sid);
    }

    public boolean cleanup(String rid, String sid) {
        RunRecord rec = runs.get(rid);
        if (rec == null || (sid != null && !sid.equals(rec.sid))) return false;
        workspace.delete(workspace.runDir(rec.sid, rec.rid));
        runs.remove(rid);
        return true;
    }

    public int cleanupSession(String sid) {
        int n = 0;
        for (RunRecord rec : runs.values()) {
            if (sid.equals(rec.sid)) {
                workspace.delete(workspace.runDir(rec.sid, rec.rid));
                runs.remove(rec.rid);
                n++;
            }
        }
        return n;
    }

    public Map<String, Object> usage(String sid) {
        long bytes = 0;
        int count = 0;
        for (RunRecord rec : runs.values()) {
            if (sid.equals(rec.sid)) {
                count++;
                bytes += rec.bytes;
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sid", sid);
        m.put("runs", count);
        m.put("bytes", bytes);
        m.put("bytesMb", Math.round(bytes / 1048576.0 * 10) / 10.0);
        m.put("maxRuns", props.getMaxRunsPerSession());
        m.put("maxBytesMb", props.getMaxSessionBytesMb());
        m.put("ttlMinutes", props.getRunTtlMinutes());
        return m;
    }

    private long ttlMillis() {
        return Math.max(1, props.getRunTtlMinutes()) * 60000L;
    }

    private void enforceQuota(String sid) {
        evictToFit(sid, props.getMaxRunsPerSession() - 1, props.getMaxSessionBytesMb() * 1048576L);
        long totalBytes = runs.values().stream().mapToLong(r -> r.bytes).sum();
        long maxTotal = props.getMaxTotalBytesMb() * 1048576L;
        if (totalBytes > maxTotal) {
            // 全局淘汰最旧的
            List<RunRecord> all = runs.values().stream()
                    .sorted(Comparator.comparingLong(r -> r.createdAt))
                    .collect(Collectors.toList());
            long cur = totalBytes;
            for (RunRecord r : all) {
                if (cur <= maxTotal) break;
                cur -= r.bytes;
                workspace.delete(workspace.runDir(r.sid, r.rid));
                runs.remove(r.rid);
                log.info("全局配额淘汰 run={} sid={}", r.rid, r.sid);
            }
        }
    }

    private void evictToFit(String sid, int maxRuns, long maxBytes) {
        while (true) {
            List<RunRecord> mine = runs.values().stream()
                    .filter(r -> sid.equals(r.sid))
                    .sorted(Comparator.comparingLong(r -> r.createdAt))
                    .collect(Collectors.toList());
            long bytes = mine.stream().mapToLong(r -> r.bytes).sum();
            if (mine.size() <= maxRuns && bytes <= maxBytes) return;
            if (mine.isEmpty()) return;
            RunRecord oldest = mine.get(0);
            workspace.delete(workspace.runDir(oldest.sid, oldest.rid));
            runs.remove(oldest.rid);
            log.info("会话配额淘汰 run={} sid={}", oldest.rid, sid);
        }
    }

    /** 后台定时清扫：TTL 到期 + 配额。 */
    @Scheduled(fixedDelayString = "${lab.sweepIntervalMs:300000}", initialDelay = 60000)
    public void sweep() {
        long now = System.currentTimeMillis();
        int expired = 0;
        for (RunRecord rec : new ArrayList<>(runs.values())) {
            if (rec.expiresAt > 0 && rec.expiresAt < now) {
                workspace.delete(workspace.runDir(rec.sid, rec.rid));
                runs.remove(rec.rid);
                expired++;
            }
        }
        // 每会话配额
        Set<String> sids = runs.values().stream().map(r -> r.sid).collect(Collectors.toSet());
        for (String sid : sids) {
            evictToFit(sid, props.getMaxRunsPerSession(), props.getMaxSessionBytesMb() * 1048576L);
        }
        if (expired > 0) log.info("定时清理过期 run {} 个，剩余 {}", expired, runs.size());
    }

    public Collection<RunRecord> all() {
        return runs.values();
    }
}
