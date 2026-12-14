package com.vuln.demo;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 可视化业务场景（教学用“真实应用”）。
 * 页面：/app/login、/app/profile；接口：/app/api/*。
 * 说明：业务接口故意使用 Fastjson 解析用户可控 JSON（漏洞点），仅本机教学使用。
 */
@Controller
public class DemoAppController {

    private static final List<Map<String, Object>> PRODUCTS = buildProducts();
    private static final List<String> CATS = java.util.Arrays.asList("全部", "手机数码", "电脑办公", "家用电器", "耳机音频", "服饰鞋包", "食品生鲜");

    private static Map<String, Object> p(String id, String name, String emoji, String price, String cat) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("name", name);
        m.put("emoji", emoji);
        m.put("price", price);
        m.put("cat", cat);
        return m;
    }

    private static List<Map<String, Object>> buildProducts() {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(p("p1", "智能手机 Pro 256G 曜石黑", "📱", "4999", "手机数码"));
        list.add(p("p2", "轻薄笔记本 14 英寸 16G+512G", "💻", "5299", "电脑办公"));
        list.add(p("p3", "主动降噪无线耳机 白色", "🎧", "899", "耳机音频"));
        list.add(p("p4", "智能运动手表 46mm", "⌚", "1299", "手机数码"));
        list.add(p("p5", "27 英寸 4K 显示器", "🖥️", "1899", "电脑办公"));
        list.add(p("p6", "机械键盘 87 键 热插拔", "⌨️", "399", "电脑办公"));
        list.add(p("p7", "65W 氮化镓充电器", "🔋", "129", "手机数码"));
        list.add(p("p8", "无线游戏手柄", "🎮", "259", "电脑办公"));
        list.add(p("p9", "智能空气净化器", "🌬️", "1599", "家用电器"));
        list.add(p("p10", "变频滚筒洗衣机 10kg", "🧺", "3299", "家用电器"));
        list.add(p("p11", "纯棉基础款 T 恤", "👕", "89", "服饰鞋包"));
        list.add(p("p12", "每日坚果礼盒 30 包", "🥜", "139", "食品生鲜"));
        return list;
    }

    @GetMapping("/app/shop")
    public String shopPage(Model model) {
        model.addAttribute("products", PRODUCTS);
        model.addAttribute("cats", CATS);
        return "app/shop";
    }

    @GetMapping("/app/login")
    public String loginPage() {
        return "app/login";
    }

    @GetMapping("/app/profile")
    public String profilePage() {
        return "app/profile";
    }

    @ResponseBody
    @PostMapping(value = "/app/api/login", consumes = "application/json")
    public ResponseEntity<?> login(@RequestBody(required = false) String body) {
        Map<String, Object> r = new LinkedHashMap<>();
        try {
            JSONObject o = JSON.parseObject(body == null ? "{}" : body);
            String user = o.getString("username");
            String pwd = o.getString("password");
            boolean ok = user != null && !user.isEmpty() && pwd != null && pwd.length() >= 1;
            r.put("success", ok);
            r.put("user", user);
            r.put("message", ok ? "登录成功，欢迎 " + user : "用户名或密码不能为空");
        } catch (Exception e) {
            r.put("success", false);
            r.put("error", String.valueOf(e.getMessage()));
        }
        return ResponseEntity.ok(r);
    }

    /** 漏洞点：prefs / profile 字段由 Fastjson 解析（与当前靶场 Fastjson 版本一致）。 */
    @ResponseBody
    @PostMapping(value = "/app/api/profile/save", consumes = "application/json")
    public ResponseEntity<?> saveProfile(@RequestBody(required = false) String body) {
        Map<String, Object> r = new LinkedHashMap<>();
        try {
            Object parsed = JSON.parse(body == null ? "{}" : body);
            r.put("success", true);
            r.put("message", "资料已保存");
            r.put("parsedType", parsed == null ? "null" : parsed.getClass().getName());
            if (parsed instanceof JSONObject) {
                r.put("keys", ((JSONObject) parsed).keySet());
            }
        } catch (Throwable e) {
            r.put("success", false);
            r.put("error", e.getClass().getName() + ": " + e.getMessage());
        }
        return ResponseEntity.ok(r);
    }

    /** 漏洞点：查询参数由 Fastjson 解析。 */
    @ResponseBody
    @PostMapping(value = "/app/api/order/query", consumes = "application/json")
    public ResponseEntity<?> orderQuery(@RequestBody(required = false) String body) {
        Map<String, Object> r = new LinkedHashMap<>();
        try {
            Object parsed = JSON.parse(body == null ? "{}" : body);
            r.put("success", true);
            r.put("orders", new Object[]{});
            r.put("parsedType", parsed == null ? "null" : parsed.getClass().getName());
        } catch (Throwable e) {
            r.put("success", false);
            r.put("error", e.getClass().getName() + ": " + e.getMessage());
        }
        return ResponseEntity.ok(r);
    }
}
