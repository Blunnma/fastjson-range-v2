package com.vuln.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 靶场运行/清理/多租户相关配置。
 */
@Component
@ConfigurationProperties(prefix = "lab")
public class LabProperties {

    /** 存储根目录；留空则使用 <projectDir>/poc-temp */
    private String storageRoot = "";
    /** 单次 run 完成后保留时长（分钟），到期自动清理 */
    private int runTtlMinutes = 30;
    /** 每个会话最多保留的 run 数 */
    private int maxRunsPerSession = 20;
    /** 每个会话最多占用字节（MB） */
    private long maxSessionBytesMb = 200;
    /** 全局最多占用字节（MB） */
    private long maxTotalBytesMb = 2048;
    /** 后台清理扫描间隔（毫秒） */
    private long sweepIntervalMs = 300000;
    /** payload / helper 回连基地址；留空则用 http://127.0.0.1:{server.port} */
    private String callbackBase = "";
    /** 会话 cookie 签名密钥；留空则启动时随机生成 */
    private String sessionSecret = "";
    /** 应用模式：range（纯靶场）/ toolbox（纯工具箱）/ full（两者合一，默认） */
    private String mode = "full";
    /** 靶场版本标识（每版本一镜像时写入镜像标签/环境变量） */
    private String rangeVersion = "v1.1.0-range";
    /** 构建时间（可注入镜像构建时间，用于版本信息展示） */
    private String buildTime = "";
    /** 业务演示应用基地址（独立 origin，便于 Burp 只抓业务流量，如 http://127.0.0.1:8081） */
    private String businessBase = "";

    public String getStorageRoot() { return storageRoot; }
    public void setStorageRoot(String storageRoot) { this.storageRoot = storageRoot; }
    public int getRunTtlMinutes() { return runTtlMinutes; }
    public void setRunTtlMinutes(int runTtlMinutes) { this.runTtlMinutes = runTtlMinutes; }
    public int getMaxRunsPerSession() { return maxRunsPerSession; }
    public void setMaxRunsPerSession(int maxRunsPerSession) { this.maxRunsPerSession = maxRunsPerSession; }
    public long getMaxSessionBytesMb() { return maxSessionBytesMb; }
    public void setMaxSessionBytesMb(long maxSessionBytesMb) { this.maxSessionBytesMb = maxSessionBytesMb; }
    public long getMaxTotalBytesMb() { return maxTotalBytesMb; }
    public void setMaxTotalBytesMb(long maxTotalBytesMb) { this.maxTotalBytesMb = maxTotalBytesMb; }
    public long getSweepIntervalMs() { return sweepIntervalMs; }
    public void setSweepIntervalMs(long sweepIntervalMs) { this.sweepIntervalMs = sweepIntervalMs; }
    public String getCallbackBase() { return callbackBase; }
    public void setCallbackBase(String callbackBase) { this.callbackBase = callbackBase; }
    public String getSessionSecret() { return sessionSecret; }
    public void setSessionSecret(String sessionSecret) { this.sessionSecret = sessionSecret; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public String getRangeVersion() { return rangeVersion; }
    public void setRangeVersion(String rangeVersion) { this.rangeVersion = rangeVersion; }
    public String getBuildTime() { return buildTime; }
    public void setBuildTime(String buildTime) { this.buildTime = buildTime; }
    public String getBusinessBase() { return businessBase; }
    public void setBusinessBase(String businessBase) { this.businessBase = businessBase; }
}
