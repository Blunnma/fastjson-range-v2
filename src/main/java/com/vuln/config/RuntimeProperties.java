package com.vuln.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "runtime")
public class RuntimeProperties {

    private boolean enabled = true;
    private String projectDir = ".";
    private String maven = "mvn";
    private String mavenRepo = "poc-temp/maven-repo";
    private int port = 7070;
    /** ysoserial 可执行 jar 路径，用于 MySQL fake server 自定义 gadget 生成。 */
    private String ysoserialJar = "";
    /** send-request 使用的 Burp 代理地址 host:port。 */
    private String burpProxy = "127.0.0.1:8080";
    /** JSP 落地/编译执行开关（lab 特性）。 */
    private boolean jspEnabled = true;
    private List<JavaOption> jdks = new ArrayList<>();
    private List<FastjsonOption> fastjsonVersions = new ArrayList<>();
    private List<CommonsIoOption> commonsIoVersions = new ArrayList<>();
    private List<MysqlOption> mysqlVersions = new ArrayList<>();
    /** Backward compatible explicit combinations. Used only when jdks/fastjsonVersions are not configured. */
    private List<RuntimeOption> runtimes = new ArrayList<>();

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getProjectDir() { return projectDir; }
    public void setProjectDir(String projectDir) { this.projectDir = projectDir; }
    public String getMaven() { return maven; }
    public void setMaven(String maven) { this.maven = maven; }
    public String getMavenRepo() { return mavenRepo; }
    public void setMavenRepo(String mavenRepo) { this.mavenRepo = mavenRepo; }
    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }
    public String getYsoserialJar() { return ysoserialJar; }
    public void setYsoserialJar(String ysoserialJar) { this.ysoserialJar = ysoserialJar; }
    public String getBurpProxy() { return burpProxy; }
    public void setBurpProxy(String burpProxy) { this.burpProxy = burpProxy; }
    public boolean isJspEnabled() { return jspEnabled; }
    public void setJspEnabled(boolean jspEnabled) { this.jspEnabled = jspEnabled; }
    public List<JavaOption> getJdks() { return jdks; }
    public void setJdks(List<JavaOption> jdks) { this.jdks = jdks; }
    public List<FastjsonOption> getFastjsonVersions() { return fastjsonVersions; }
    public void setFastjsonVersions(List<FastjsonOption> fastjsonVersions) { this.fastjsonVersions = fastjsonVersions; }
    public List<CommonsIoOption> getCommonsIoVersions() { return commonsIoVersions; }
    public void setCommonsIoVersions(List<CommonsIoOption> commonsIoVersions) { this.commonsIoVersions = commonsIoVersions; }
    public List<MysqlOption> getMysqlVersions() { return mysqlVersions; }
    public void setMysqlVersions(List<MysqlOption> mysqlVersions) { this.mysqlVersions = mysqlVersions; }
    public List<RuntimeOption> getRuntimes() { return runtimes; }
    public void setRuntimes(List<RuntimeOption> runtimes) { this.runtimes = runtimes; }

    public List<RuntimeOption> getRuntimeOptions() {
        if (!jdks.isEmpty() && !fastjsonVersions.isEmpty()) {
            List<RuntimeOption> options = new ArrayList<>();
            List<CommonsIoOption> cioOptions = commonsIoVersions.isEmpty()
                ? Collections.singletonList(defaultCommonsIoOption())
                : commonsIoVersions;
            List<MysqlOption> mysqlOptions = mysqlVersions.isEmpty()
                ? Collections.singletonList(defaultMysqlOption())
                : mysqlVersions;
            for (JavaOption jdk : jdks) {
                for (FastjsonOption fastjson : fastjsonVersions) {
                    for (CommonsIoOption commonsIo : cioOptions) {
                        for (MysqlOption mysql : mysqlOptions) {
                            RuntimeOption option = new RuntimeOption();
                            option.setJavaId(jdk.getId());
                            option.setJavaLabel(jdk.getLabel());
                            option.setJavaHome(jdk.getJavaHome());
                            option.setJdkMajor(jdk.getMajor());
                            option.setFastjsonVersion(fastjson.getVersion());
                            option.setFastjsonLabel(fastjson.getLabel());
                            option.setCommonsIoVersion(commonsIo.getVersion());
                            option.setCommonsIoLabel(commonsIo.getLabel());
                            option.setMysqlVersion(mysql.getVersion());
                            option.setMysqlLabel(mysql.getLabel());
                            String cioId = isBlank(commonsIo.getVersion()) ? "cio-default" : "cio" + safeId(commonsIo.getVersion());
                            String mysqlId = isBlank(mysql.getVersion()) ? "mysql-default" : "mysql" + safeId(mysql.getVersion());
                            option.setId(jdk.getId() + "-fj" + safeId(fastjson.getVersion()) + "-" + cioId + "-" + mysqlId);
                            option.setLabel(jdk.getLabel() + " / " + fastjson.getLabel() + " / " + commonsIo.getLabel() + " / " + mysql.getLabel());
                            options.add(option);
                        }
                    }
                }
            }
            return options;
        }
        return runtimes;
    }

    private CommonsIoOption defaultCommonsIoOption() {
        CommonsIoOption option = new CommonsIoOption();
        option.setVersion(null);
        option.setLabel("Commons-IO default");
        return option;
    }

    private MysqlOption defaultMysqlOption() {
        MysqlOption option = new MysqlOption();
        option.setVersion(null);
        option.setLabel("MySQL Connector default");
        return option;
    }

    public RuntimeOption findById(String id) {
        if (id == null) return null;
        for (RuntimeOption runtime : getRuntimeOptions()) {
            if (id.equals(runtime.getId())) return runtime;
        }
        return null;
    }

    public RuntimeOption findBySelection(String javaId, String fastjsonVersion, String commonsIoVersion) {
        return findBySelection(javaId, fastjsonVersion, commonsIoVersion, null);
    }

    public RuntimeOption findBySelection(String javaId, String fastjsonVersion, String commonsIoVersion, String mysqlVersion) {
        if (javaId == null || fastjsonVersion == null) return null;
        RuntimeOption fallback = null;
        RuntimeOption mysqlFallback = null;
        for (RuntimeOption runtime : getRuntimeOptions()) {
            if (!javaId.equals(runtime.getJavaId()) || !fastjsonVersion.equals(runtime.getFastjsonVersion())) continue;
            if (fallback == null) fallback = runtime;
            if (!sameVersion(commonsIoVersion, runtime.getCommonsIoVersion())) continue;
            if (mysqlFallback == null) mysqlFallback = runtime;
            if (sameVersion(mysqlVersion, runtime.getMysqlVersion())) return runtime;
        }
        if (mysqlVersion == null) return mysqlFallback;
        return commonsIoVersion == null ? fallback : null;
    }

    public RuntimeOption findByFastjsonVersion(String version) {
        if (version == null) return null;
        for (RuntimeOption runtime : getRuntimeOptions()) {
            if (version.equals(runtime.getFastjsonVersion())) return runtime;
        }
        return null;
    }

    public RuntimeOption findCurrent(String javaVersion, String fastjsonVersion, String commonsIoVersion) {
        return findCurrent(javaVersion, fastjsonVersion, commonsIoVersion, null);
    }

    public RuntimeOption findCurrent(String javaVersion, String fastjsonVersion, String commonsIoVersion, String mysqlVersion) {
        int currentMajor = parseJavaMajor(javaVersion);
        RuntimeOption fallback = null;
        for (RuntimeOption runtime : getRuntimeOptions()) {
            if (!fastjsonVersion.equals(runtime.getFastjsonVersion())) continue;
            if (!isBlank(runtime.getCommonsIoVersion()) && !sameVersion(commonsIoVersion, runtime.getCommonsIoVersion())) continue;
            if (!isBlank(runtime.getMysqlVersion()) && !sameVersion(mysqlVersion, runtime.getMysqlVersion())) continue;
            if (fallback == null) fallback = runtime;
            if (runtime.getJdkMajor() != null && runtime.getJdkMajor() == currentMajor) return runtime;
        }
        return fallback;
    }

    private boolean sameVersion(String a, String b) {
        if (isBlank(a) && isBlank(b)) return true;
        if (a == null || b == null) return false;
        return normalizeVersion(a).equals(normalizeVersion(b));
    }

    private String normalizeVersion(String version) {
        if (version == null) return "";
        String v = version.trim();
        while (v.endsWith(".0") && v.length() > 2) v = v.substring(0, v.length() - 2);
        return v;
    }

    private String safeId(String value) { return value == null ? "default" : value.replaceAll("[^0-9A-Za-z]+", ""); }
    private boolean isBlank(String value) { return value == null || value.trim().isEmpty(); }

    private int parseJavaMajor(String javaVersion) {
        if (javaVersion == null || javaVersion.trim().isEmpty()) return -1;
        String[] parts = javaVersion.split("\\.");
        try {
            if ("1".equals(parts[0]) && parts.length > 1) return Integer.parseInt(parts[1]);
            return Integer.parseInt(parts[0].replaceAll("[^0-9].*", ""));
        } catch (Exception e) {
            return -1;
        }
    }

    public static class JavaOption {
        private String id;
        private String label;
        private String javaHome;
        private Integer major;
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public String getJavaHome() { return javaHome; }
        public void setJavaHome(String javaHome) { this.javaHome = javaHome; }
        public Integer getMajor() { return major; }
        public void setMajor(Integer major) { this.major = major; }
    }

    public static class FastjsonOption {
        private String version;
        private String label;
        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
    }

    public static class CommonsIoOption {
        private String version;
        private String label;
        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
    }

    public static class MysqlOption {
        private String version;
        private String label;
        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
    }

    public static class RuntimeOption {
        private String id;
        private String label;
        private String javaId;
        private String javaLabel;
        private String javaHome;
        private Integer jdkMajor;
        private String fastjsonVersion;
        private String fastjsonLabel;
        private String commonsIoVersion;
        private String commonsIoLabel;
        private String mysqlVersion;
        private String mysqlLabel;
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public String getJavaId() { return javaId; }
        public void setJavaId(String javaId) { this.javaId = javaId; }
        public String getJavaLabel() { return javaLabel; }
        public void setJavaLabel(String javaLabel) { this.javaLabel = javaLabel; }
        public String getJavaHome() { return javaHome; }
        public void setJavaHome(String javaHome) { this.javaHome = javaHome; }
        public Integer getJdkMajor() { return jdkMajor; }
        public void setJdkMajor(Integer jdkMajor) { this.jdkMajor = jdkMajor; }
        public String getFastjsonVersion() { return fastjsonVersion; }
        public void setFastjsonVersion(String fastjsonVersion) { this.fastjsonVersion = fastjsonVersion; }
        public String getFastjsonLabel() { return fastjsonLabel; }
        public void setFastjsonLabel(String fastjsonLabel) { this.fastjsonLabel = fastjsonLabel; }
        public String getCommonsIoVersion() { return commonsIoVersion; }
        public void setCommonsIoVersion(String commonsIoVersion) { this.commonsIoVersion = commonsIoVersion; }
        public String getCommonsIoLabel() { return commonsIoLabel; }
        public void setCommonsIoLabel(String commonsIoLabel) { this.commonsIoLabel = commonsIoLabel; }
        public String getMysqlVersion() { return mysqlVersion; }
        public void setMysqlVersion(String mysqlVersion) { this.mysqlVersion = mysqlVersion; }
        public String getMysqlLabel() { return mysqlLabel; }
        public void setMysqlLabel(String mysqlLabel) { this.mysqlLabel = mysqlLabel; }
    }
}
