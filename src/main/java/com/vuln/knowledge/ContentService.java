package com.vuln.knowledge;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.vuln.config.LabPaths;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 知识库内容服务：读取 content/knowledge 下的 Markdown（含 Front Matter）与同名 .chain.json。
 * MVP 使用轻量 Markdown 渲染（标题/段落/列表/代码块/行内代码/加粗），离线无第三方依赖。
 */
@Service
public class ContentService {

    private final LabPaths labPaths;

    public ContentService(LabPaths labPaths) {
        this.labPaths = labPaths;
    }

    private Path root() {
        return root("zh");
    }

    private Path root(String lang) {
        Path zh = labPaths.root().resolve("content").resolve("knowledge");
        if ("en".equalsIgnoreCase(lang)) {
            Path en = labPaths.root().resolve("content").resolve("knowledge-en");
            if (Files.exists(en)) return en;
        }
        return zh;
    }

    public List<Map<String, Object>> list() {
        return list("zh");
    }

    public List<Map<String, Object>> list(String lang) {
        List<Map<String, Object>> items = new ArrayList<>();
        Path base = root(lang);
        if (!Files.exists(base)) return items;
        try (Stream<Path> s = Files.walk(base)) {
            s.filter(p -> p.toString().endsWith(".md")).forEach(p -> {
                try {
                    Parsed parsed = parse(p);
                    if (parsed != null) items.add(parsed.meta);
                } catch (IOException ignore) {
                }
            });
        } catch (IOException ignore) {
        }
        items.sort(Comparator.comparing(m -> String.valueOf(m.getOrDefault("id", ""))));
        return items;
    }

    public Map<String, Object> get(String id) {
        return get(id, "zh");
    }

    public Map<String, Object> get(String id, String lang) {
        Map<String, Object> result = new LinkedHashMap<>();
        Path file = findById(id, lang);
        if (file == null) return null;
        try {
            Parsed parsed = parse(file);
            result.putAll(parsed.meta);
            result.put("html", markdownToHtml(parsed.body));
            String chainName = file.getFileName().toString().replaceAll("\\.md$", "") + ".chain.json";
            Path chain = file.getParent().resolve(chainName);
            if (Files.exists(chain)) {
                String json = new String(Files.readAllBytes(chain), StandardCharsets.UTF_8);
                Object chainObj = JSON.parse(json);
                enrichChain(chainObj);
                result.put("chain", chainObj);
            } else {
                result.put("chain", null);
            }
        } catch (IOException e) {
            return null;
        }
        return result;
    }

    private void enrichChain(Object chainObj) {
        if (!(chainObj instanceof JSONObject)) return;
        Object nodesObj = ((JSONObject) chainObj).get("nodes");
        if (!(nodesObj instanceof JSONArray)) return;
        for (Object o : (JSONArray) nodesObj) {
            if (o instanceof JSONObject) {
                JSONObject node = (JSONObject) o;
                node.put("sourceAvailable", hasSource(node.getString("className")));
            }
        }
    }

    private boolean hasSource(String className) {
        if (className == null || className.isEmpty()) return false;
        String safe = className.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path dir = labPaths.root().resolve("content").resolve("chain").resolve("code");
        return Files.exists(dir.resolve(safe + ".java")) || Files.exists(dir.resolve(safe + ".txt"));
    }

    /** 读取预抽取的真实 Java 源码（CFR 反编译产物 content/chain/code/<类名>.java）。 */
    public String source(String className) {
        if (className == null || className.isEmpty()) return null;
        String safe = className.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path dir = labPaths.root().resolve("content").resolve("chain").resolve("code");
        for (String ext : new String[]{".java", ".txt"}) {
            Path file = dir.resolve(safe + ext);
            try {
                if (Files.exists(file)) {
                    String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                    return text.length() > 80000 ? text.substring(0, 80000) + "\n... (truncated)" : text;
                }
            } catch (IOException ignore) {
            }
        }
        return null;
    }

    public List<Map<String, Object>> search(String q) {
        return search(q, "zh");
    }

    public List<Map<String, Object>> search(String q, String lang) {
        String low = q == null ? "" : q.toLowerCase();
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> m : list(lang)) {
            String text = (m.get("title") + " " + m.get("category") + " " + m.get("summary")).toLowerCase();
            if (low.isEmpty() || text.contains(low)) out.add(m);
        }
        return out;
    }

    private Path findById(String id, String lang) {
        Path base = root(lang);
        if (!Files.exists(base)) return null;
        try (Stream<Path> s = Files.walk(base)) {
            for (Path p : (Iterable<Path>) s.filter(x -> x.toString().endsWith(".md"))::iterator) {
                Parsed parsed = parse(p);
                if (parsed != null && id.equals(parsed.meta.get("id"))) return p;
            }
        } catch (IOException ignore) {
        }
        if (!"zh".equalsIgnoreCase(lang)) {
            return findById(id, "zh");
        }
        return null;
    }

    private static class Parsed {
        Map<String, Object> meta;
        String body;
    }

    private Parsed parse(Path file) throws IOException {
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("(?s)^---\\s*\\n(.*?)\\n---\\s*\\n(.*)$").matcher(text);
        Parsed p = new Parsed();
        if (m.find()) {
            p.meta = parseYaml(m.group(1));
            p.body = m.group(2);
        } else {
            p.meta = new LinkedHashMap<>();
            p.body = text;
        }
        if (p.meta.get("id") == null) {
            p.meta.put("id", file.getFileName().toString().replaceAll("\\.md$", ""));
        }
        return p;
    }

    private Map<String, Object> parseYaml(String yaml) {
        Map<String, Object> meta = new LinkedHashMap<>();
        for (String line : yaml.split("\\r?\\n")) {
            int idx = line.indexOf(':');
            if (idx <= 0) continue;
            String key = line.substring(0, idx).trim();
            String value = line.substring(idx + 1).trim();
            if (value.startsWith("\"") && value.endsWith("\"") && value.length() >= 2) {
                value = value.substring(1, value.length() - 1);
            }
            meta.put(key, value);
        }
        return meta;
    }

    /** 轻量 Markdown 渲染（覆盖本知识库使用的语法）。 */
    public String markdownToHtml(String md) {
        StringBuilder html = new StringBuilder();
        boolean inCode = false;
        boolean inList = false;
        boolean inTable = false;
        boolean tableHeadDone = false;
        for (String line : md.split("\\r?\\n")) {
            if (line.startsWith("```")) {
                if (inList) { html.append("</ul>"); inList = false; }
                if (!inCode) {
                    String lang = line.substring(3).trim();
                    html.append("<div class=\"codeblock\"><span class=\"lang\">")
                        .append(lang.isEmpty() ? "code" : escape(lang))
                        .append("</span><pre><code>");
                    inCode = true;
                } else {
                    html.append("</code></pre></div>");
                    inCode = false;
                }
                continue;
            }
            if (inCode) {
                html.append(escape(line)).append("\n");
                continue;
            }
            String trimmed = line.trim();
            // ---- GFM 表格 ----
            if (trimmed.startsWith("|")) {
                if (!inTable) {
                    if (inList) { html.append("</ul>"); inList = false; }
                    html.append("<div class=\"table-wrap\"><table>");
                    inTable = true;
                    tableHeadDone = false;
                }
                if (trimmed.matches("^\\|?[\\s:\\-|]+\\|?$")) {
                    continue; // 分隔行 |---|---|
                }
                String[] cells = splitRow(trimmed);
                if (!tableHeadDone) {
                    html.append("<thead><tr>");
                    for (String c : cells) html.append("<th>").append(inline(c)).append("</th>");
                    html.append("</tr></thead><tbody>");
                    tableHeadDone = true;
                } else {
                    html.append("<tr>");
                    for (String c : cells) html.append("<td>").append(inline(c)).append("</td>");
                    html.append("</tr>");
                }
                continue;
            }
            if (inTable) { html.append("</tbody></table></div>"); inTable = false; tableHeadDone = false; }
            if (line.trim().isEmpty()) {
                if (inList) { html.append("</ul>"); inList = false; }
                continue;
            }
            if (line.startsWith("#### ")) { html.append("<h4>").append(inline(line.substring(5))).append("</h4>"); continue; }
            if (line.startsWith("### ")) { html.append("<h3>").append(inline(line.substring(4))).append("</h3>"); continue; }
            if (line.startsWith("## ")) { html.append("<h2>").append(inline(line.substring(3))).append("</h2>"); continue; }
            if (line.startsWith("# ")) { html.append("<h1>").append(inline(line.substring(2))).append("</h1>"); continue; }
            if (trimmed.startsWith("> ")) { html.append("<blockquote>").append(inline(trimmed.substring(2))).append("</blockquote>"); continue; }
            if (line.startsWith("- ")) {
                if (!inList) { html.append("<ul>"); inList = true; }
                html.append("<li>").append(inline(line.substring(2))).append("</li>");
                continue;
            }
            if (inList) { html.append("</ul>"); inList = false; }
            html.append("<p>").append(inline(line)).append("</p>");
        }
        if (inTable) html.append("</tbody></table></div>");
        if (inList) html.append("</ul>");
        if (inCode) html.append("</code></pre>");
        return html.toString();
    }

    /** 拆分表格行：去掉首尾竖线后按 | 切分并 trim。 */
    private String[] splitRow(String row) {
        String t = row;
        if (t.startsWith("|")) t = t.substring(1);
        if (t.endsWith("|")) t = t.substring(0, t.length() - 1);
        String[] raw = t.split("\\|", -1);
        String[] out = new String[raw.length];
        for (int i = 0; i < raw.length; i++) out[i] = raw[i].trim();
        return out;
    }

    private String inline(String s) {
        String out = escape(s);
        out = out.replaceAll("`([^`]+)`", "<code>$1</code>");
        out = out.replaceAll("\\*\\*([^*]+)\\*\\*", "<strong>$1</strong>");
        return out;
    }

    private String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
