package com.vuln.knowledge;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    private final ContentService contentService;

    public KnowledgeController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping("/list")
    public List<Map<String, Object>> list(@RequestParam(value = "lang", required = false, defaultValue = "zh") String lang) {
        return contentService.list(lang);
    }

    @GetMapping("/search")
    public List<Map<String, Object>> search(@RequestParam("q") String q,
                                            @RequestParam(value = "lang", required = false, defaultValue = "zh") String lang) {
        return contentService.search(q, lang);
    }

    @GetMapping(value = "/source", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> source(@RequestParam("className") String className) {
        String text = contentService.source(className);
        if (text == null) return ResponseEntity.ok("该节点未预抽取真实源码（JDK/依赖类）。可运行 tools/extract-source.mjs 生成：" + className);
        return ResponseEntity.ok(text);
    }

    @GetMapping("/validate")
    public List<Map<String, Object>> validate() {
        java.util.List<Map<String, Object>> issues = new java.util.ArrayList<>();
        for (Map<String, Object> meta : contentService.list()) {
            String id = String.valueOf(meta.get("id"));
            Map<String, Object> full = contentService.get(id);
            if (full == null) {
                issues.add(issue(id, "article-not-found"));
                continue;
            }
            if (full.get("html") == null || String.valueOf(full.get("html")).trim().isEmpty()) {
                issues.add(issue(id, "empty-html"));
            }
            if (meta.get("title") == null || String.valueOf(meta.get("title")).isEmpty()) {
                issues.add(issue(id, "missing-title"));
            }
            Object chain = full.get("chain");
            if (chain != null) {
                Object nodes = null;
                if (chain instanceof com.alibaba.fastjson.JSONObject) {
                    nodes = ((com.alibaba.fastjson.JSONObject) chain).get("nodes");
                }
                if (nodes == null || ((java.util.List<?>) nodes).size() < 2) {
                    issues.add(issue(id, "chain-too-short"));
                }
            }
        }
        return issues;
    }

    private Map<String, Object> issue(String id, String msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("issue", msg);
        return m;
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> get(@PathVariable String id,
                                  @RequestParam(value = "lang", required = false, defaultValue = "zh") String lang) {
        Map<String, Object> article = contentService.get(id, lang);
        if (article == null) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("success", false);
            err.put("message", "knowledge not found: " + id);
            return ResponseEntity.status(404).body(err);
        }
        return ResponseEntity.ok(article);
    }
}
