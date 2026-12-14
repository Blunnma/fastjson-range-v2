package com.vuln.config;

import org.apache.catalina.Context;
import org.apache.catalina.Wrapper;
import org.apache.catalina.startup.Tomcat;
import org.apache.jasper.servlet.JspServlet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 为靶场挂载一个独立的 JSP docBase，用于"写文件 -> 访问 JSP"链路演练。
 *
 * <p>安全提示：一旦开启，poc-temp/webroot 下被写入的任意 JSP 都会被编译执行，
 * 属于 lab 特性，只能在 127.0.0.1 隔离环境使用。可通过 runtime.jspEnabled=false 关闭。</p>
 */
@Configuration
public class JspLandingConfig implements WebServerFactoryCustomizer<TomcatServletWebServerFactory> {

    private static final Logger log = LoggerFactory.getLogger(JspLandingConfig.class);

    private static volatile Context jspContext;
    public static final String JSP_DOC_BASE = "poc-temp/webroot";
    public static final String JSP_SAFE_PATH = "/jsp-safe/hello.jsp";
    public static final String JSP_PARTY_PATH = "/jsp-party/party.jsp";
    public static final String JSP_SAFE_MARKER = "FASTJSON_SAFE_JSP_WRITE_HELLO";

    private final LabPaths labPaths;
    private final RuntimeProperties properties;

    public JspLandingConfig(LabPaths labPaths, RuntimeProperties properties) {
        this.labPaths = labPaths;
        this.properties = properties;
    }

    public static Context getJspContext() {
        return jspContext;
    }

    @Override
    public void customize(TomcatServletWebServerFactory factory) {
        if (!properties.isJspEnabled()) {
            log.info("JSP landing disabled (runtime.jspEnabled=false)");
            return;
        }
        factory.addContextCustomizers(this::customizeContext);
    }

    private void customizeContext(Context context) {
        try {
            Path docBase = labPaths.resolve(JSP_DOC_BASE);
            Files.createDirectories(docBase.resolve("jsp-safe"));
            Files.createDirectories(docBase.resolve("jsp-party"));
            context.setDocBase(docBase.toString());
            jspContext = context;

            Wrapper jspServlet = Tomcat.addServlet(context, "safeJspServlet", new JspServlet());
            jspServlet.addInitParameter("fork", "false");
            jspServlet.addInitParameter("xpoweredBy", "false");
            jspServlet.setLoadOnStartup(3);
            context.addServletMappingDecoded(JSP_SAFE_PATH, "safeJspServlet");
            context.addServletMappingDecoded(JSP_PARTY_PATH, "safeJspServlet");
            context.addServletMappingDecoded("/jsp-safe/*", "safeJspServlet");
            context.addServletMappingDecoded("/jsp-party/*", "safeJspServlet");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize safe JSP landing docBase", e);
        }
    }
}
