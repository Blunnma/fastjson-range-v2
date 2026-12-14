package com.vuln.session;

import com.vuln.config.JspLandingConfig;
import com.vuln.config.LabPaths;
import com.vuln.config.LabProperties;
import org.apache.catalina.Wrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * 写文件类动作的统一清理（对齐 1.0.0 的 jsp-webroot-reset 能力，并扩展到所有写文件落点）。
 *
 * 清理范围（scope）：
 *  - runs     ：当前会话的受管运行目录（out / read / webroot / logs）
 *  - webroot  ：全局 JSP 落地目录 poc-temp/webroot/jsp-safe、jsp-party（清空前先停 JSP Servlet，避免 Windows 文件锁）
 *  - legacy   ：历史固定目录 poc-temp/write、poc-temp/read
 *  - all      ：以上全部
 *
 * 另外提供后台定时清扫：超过 TTL 的 webroot 文件与 legacy 文件会被自动删除，避免长期堆积。
 */
@Service
public class CleanupService {

    private static final Logger log = LoggerFactory.getLogger(CleanupService.class);

    private final LabPaths labPaths;
    private final WorkspaceService workspace;
    private final LabProperties props;

    public CleanupService(LabPaths labPaths, WorkspaceService workspace, LabProperties props) {
        this.labPaths = labPaths;
        this.workspace = workspace;
        this.props = props;
    }

    /** 全局 JSP docBase（与 JspLandingConfig 保持一致）。 */
    public Path webrootDir() {
        return labPaths.resolve(JspLandingConfig.JSP_DOC_BASE);
    }

    public Path legacyWriteDir() {
        return labPaths.resolve("poc-temp/write");
    }

    public Path legacyReadDir() {
        return labPaths.resolve("poc-temp/read");
    }

    /** 当前落点统计：用于前端展示“有哪些写文件产物待清理”。 */
    public Map<String, Object> status(String sid) {
        Map<String, Object> m = new LinkedHashMap<>();
        List<Map<String, Object>> webroot = listFiles(webrootDir(), "poc-temp/webroot/");
        List<Map<String, Object>> legacyWrite = listFiles(legacyWriteDir(), "poc-temp/write/");
        List<Map<String, Object>> legacyRead = listFiles(legacyReadDir(), "poc-temp/read/");

        Path runRoot = workspace.sessionDir(sid).resolve("runs");
        int runCount = 0;
        long runBytes = 0L;
        if (Files.exists(runRoot)) {
            try (Stream<Path> s = Files.list(runRoot)) {
                for (Path p : (Iterable<Path>) s::iterator) {
                    if (Files.isDirectory(p)) {
                        runCount++;
                        runBytes += workspace.size(p);
                    }
                }
            } catch (IOException ignore) {
            }
        }

        m.put("sid", sid);
        m.put("webrootDir", rel(webrootDir()));
        m.put("webrootFiles", webroot);
        m.put("webrootCount", webroot.size());
        m.put("legacyWriteDir", rel(legacyWriteDir()));
        m.put("legacyWriteFiles", legacyWrite);
        m.put("legacyReadDir", rel(legacyReadDir()));
        m.put("legacyReadFiles", legacyRead);
        m.put("runDir", rel(runRoot));
        m.put("runCount", runCount);
        m.put("runBytes", runBytes);
        m.put("totalFiles", webroot.size() + legacyWrite.size() + legacyRead.size());
        m.put("ttlMinutes", props.getRunTtlMinutes());
        m.put("jspEnabled", true);
        return m;
    }

    /**
     * 执行清理。scope=runs|webroot|legacy|all。
     */
    public Map<String, Object> cleanup(String sid, String scope) {
        String sc = (scope == null || scope.trim().isEmpty()) ? "all" : scope.trim().toLowerCase();
        Map<String, Object> resp = new LinkedHashMap<>();
        List<String> failures = new ArrayList<>();
        Map<String, Object> detail = new LinkedHashMap<>();
        int total = 0;

        if ("runs".equals(sc) || "all".equals(sc)) {
            Path runRoot = workspace.sessionDir(sid).resolve("runs");
            int before = countEntries(runRoot);
            long bytes = workspace.size(runRoot);
            boolean ok = workspace.delete(runRoot);
            try {
                Files.createDirectories(runRoot);
            } catch (IOException ignore) {
            }
            detail.put("runs", mapOf("deleted", before, "bytes", bytes, "ok", ok));
            total += before;
        }

        if ("webroot".equals(sc) || "all".equals(sc)) {
            Wrapper servlet = null;
            int deleted;
            boolean restarted = false;
            try {
                servlet = stopJspServlet();
                deleted = clearDirectory(webrootDir(), false, failures);
                Files.createDirectories(webrootDir().resolve("jsp-safe"));
                Files.createDirectories(webrootDir().resolve("jsp-party"));
            } catch (Exception e) {
                deleted = 0;
                failures.add("webroot :: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            } finally {
                if (servlet != null) {
                    try {
                        servlet.start();
                        restarted = true;
                    } catch (Exception ignore) {
                    }
                }
            }
            detail.put("webroot", mapOf("deleted", deleted, "jspServletRestarted", restarted));
            total += deleted;
        }

        if ("legacy".equals(sc) || "all".equals(sc)) {
            int w = clearDirectory(legacyWriteDir(), false, failures);
            int r = clearDirectory(legacyReadDir(), false, failures);
            detail.put("legacy", mapOf("writeDeleted", w, "readDeleted", r));
            total += w + r;
        }

        if (!"runs".equals(sc) && !"webroot".equals(sc) && !"legacy".equals(sc) && !"all".equals(sc)) {
            resp.put("success", false);
            resp.put("message", "unknown scope: " + sc + "（可选 runs / webroot / legacy / all）");
            return resp;
        }

        resp.put("success", true);
        resp.put("scope", sc);
        resp.put("deletedEntries", total);
        resp.put("detail", detail);
        resp.put("deleteFailures", failures);
        resp.put("hasLockedFiles", !failures.isEmpty());
        resp.put("message", failures.isEmpty()
            ? "已清理 " + total + " 项（scope=" + sc + "）"
            : "清理完成，但有 " + failures.size() + " 个文件被占用未删除（scope=" + sc + "）");
        return resp;
    }

    /** 后台清扫：超过 TTL 的 webroot / legacy 写文件产物自动删除。 */
    @Scheduled(fixedDelayString = "${lab.sweepIntervalMs:300000}")
    public void sweepExpiredWrites() {
        long ttlMs = Math.max(1, props.getRunTtlMinutes()) * 60_000L;
        long deadline = System.currentTimeMillis() - ttlMs;
        int n = 0;
        n += sweep(webrootDir(), deadline);
        n += sweep(legacyWriteDir(), deadline);
        n += sweep(legacyReadDir(), deadline);
        if (n > 0) log.info("cleanup sweep removed {} expired write artifacts (ttl={}min)", n, props.getRunTtlMinutes());
    }

    private int sweep(Path dir, long deadline) {
        if (dir == null || !Files.exists(dir)) return 0;
        int n = 0;
        try (Stream<Path> s = Files.walk(dir)) {
            List<Path> files = new ArrayList<>();
            s.filter(Files::isRegularFile).forEach(files::add);
            for (Path f : files) {
                try {
                    if (Files.getLastModifiedTime(f).toMillis() < deadline && Files.deleteIfExists(f)) n++;
                } catch (Exception ignore) {
                }
            }
        } catch (IOException ignore) {
        }
        return n;
    }

    private Wrapper stopJspServlet() {
        try {
            org.apache.catalina.Context ctx = JspLandingConfig.getJspContext();
            if (ctx == null) return null;
            if (!(ctx.findChild("safeJspServlet") instanceof Wrapper)) return null;
            Wrapper w = (Wrapper) ctx.findChild("safeJspServlet");
            if (w.getState() != null && w.getState().isAvailable()) w.stop();
            return w;
        } catch (Exception e) {
            return null;
        }
    }

    private int clearDirectory(Path dir, boolean deleteRoot, List<String> failures) {
        if (dir == null || !Files.exists(dir)) return 0;
        final int[] deleted = {0};
        try (Stream<Path> s = Files.walk(dir)) {
            s.sorted(Comparator.reverseOrder()).forEach(p -> {
                if (!deleteRoot && p.equals(dir)) return;
                try {
                    if (Files.deleteIfExists(p)) deleted[0]++;
                } catch (Exception e) {
                    failures.add(rel(p) + " :: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                }
            });
        } catch (IOException e) {
            failures.add(rel(dir) + " :: " + e.getMessage());
        }
        return deleted[0];
    }

    private List<Map<String, Object>> listFiles(Path base, String prefix) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (base == null || !Files.exists(base)) return list;
        try (Stream<Path> s = Files.walk(base)) {
            s.filter(Files::isRegularFile).forEach(f -> {
                try {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("path", prefix + base.relativize(f).toString().replace('\\', '/'));
                    m.put("size", Files.size(f));
                    m.put("modified", Files.getLastModifiedTime(f).toMillis());
                    list.add(m);
                } catch (IOException ignore) {
                }
            });
        } catch (IOException ignore) {
        }
        list.sort((a, b) -> Long.compare((Long) b.get("modified"), (Long) a.get("modified")));
        return list;
    }

    private int countEntries(Path dir) {
        if (dir == null || !Files.exists(dir)) return 0;
        try (Stream<Path> s = Files.list(dir)) {
            return (int) s.count();
        } catch (IOException e) {
            return 0;
        }
    }

    private String rel(Path p) {
        try {
            return labPaths.root().relativize(p.toAbsolutePath().normalize()).toString().replace('\\', '/');
        } catch (Exception e) {
            return String.valueOf(p);
        }
    }

    private Map<String, Object> mapOf(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(String.valueOf(kv[i]), kv[i + 1]);
        return m;
    }
}
