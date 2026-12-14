package com.vuln.session;

import com.vuln.config.LabProperties;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.UUID;

/**
 * 为每个浏览器分配一个签名会话 cookie（lab_sid），作为多租户隔离的“租户 ID”。
 * sid 仅由 UUID 组成，可安全用作目录名。
 */
@Component
@Order(1)
public class SessionFilter implements Filter {

    private static final String COOKIE = "lab_sid";
    private static final int MAX_AGE = 1800;

    private final byte[] secret;

    public SessionFilter(LabProperties props) {
        String s = props.getSessionSecret();
        if (s == null || s.isEmpty()) {
            byte[] rnd = new byte[32];
            new SecureRandom().nextBytes(rnd);
            this.secret = rnd;
        } else {
            this.secret = s.getBytes(StandardCharsets.UTF_8);
        }
    }

    @Override
    public void init(javax.servlet.FilterConfig filterConfig) {
    }

    @Override
    public void destroy() {
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String sid = null;
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie c : cookies) {
                if (COOKIE.equals(c.getName())) {
                    sid = verify(c.getValue());
                    break;
                }
            }
        }
        if (sid == null) {
            sid = UUID.randomUUID().toString();
            String value = sign(sid);
            response.addHeader("Set-Cookie",
                    COOKIE + "=" + value + "; Path=/; HttpOnly; SameSite=Lax; Max-Age=" + MAX_AGE);
        }

        SessionContext.set(sid);
        try {
            chain.doFilter(req, res);
        } finally {
            SessionContext.clear();
        }
    }

    private String sign(String sid) {
        return sid + "." + hmac(sid);
    }

    private String verify(String value) {
        if (value == null) return null;
        int i = value.lastIndexOf('.');
        if (i <= 0) return null;
        String sid = value.substring(0, i);
        String mac = value.substring(i + 1);
        if (!isUuid(sid)) return null;
        byte[] a = mac.getBytes(StandardCharsets.UTF_8);
        byte[] b = hmac(sid).getBytes(StandardCharsets.UTF_8);
        if (a.length != b.length || !MessageDigest.isEqual(a, b)) return null;
        return sid;
    }

    private static boolean isUuid(String s) {
        return s.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    }

    private String hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            byte[] out = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(out.length * 2);
            for (byte x : out) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("HMAC 失败", e);
        }
    }
}
