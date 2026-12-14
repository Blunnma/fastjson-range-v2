package com.vuln.controller;

import com.vuln.config.LabProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 靶场独立版：版本信息与版本矩阵。
 * 配合「每版本一镜像」策略，镜像构建时注入 LAB_RANGE_VERSION / LAB_BUILD_TIME。
 */
@RestController
@RequestMapping("/api/range")
public class RangeController {

    private final RuntimeController runtimeController;
    private final LabProperties labProperties;

    public RangeController(RuntimeController runtimeController, LabProperties labProperties) {
        this.runtimeController = runtimeController;
        this.labProperties = labProperties;
    }

    @GetMapping("/version")
    public Map<String, Object> version() {
        Map<String, Object> rt = runtimeController.list();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("mode", labProperties.getMode());
        m.put("rangeVersion", labProperties.getRangeVersion());
        m.put("buildTime", labProperties.getBuildTime());
        m.put("businessBase", labProperties.getBusinessBase());
        m.put("jdkVersion", rt.get("jdkVersion"));
        m.put("fastjsonVersion", rt.get("fastjsonVersion"));
        m.put("fastjsonLibraryVersion", rt.get("fastjsonLibraryVersion"));
        m.put("commonsIoVersion", rt.get("commonsIoVersion"));
        m.put("commonsIoLibraryVersion", rt.get("commonsIoLibraryVersion"));
        m.put("mysqlVersion", rt.get("mysqlVersion"));
        m.put("mysqlLibraryVersion", rt.get("mysqlLibraryVersion"));
        m.put("pid", rt.get("pid"));
        m.put("port", rt.get("port"));
        return m;
    }

    @GetMapping("/versions")
    public Map<String, Object> versions() {
        Map<String, Object> rt = runtimeController.list();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("mode", labProperties.getMode());
        m.put("rangeVersion", labProperties.getRangeVersion());
        m.put("jdks", rt.get("jdks"));
        m.put("fastjsonVersions", rt.get("fastjsonVersions"));
        m.put("commonsIoVersions", rt.get("commonsIoVersions"));
        m.put("mysqlVersions", rt.get("mysqlVersions"));
        m.put("runtimes", rt.get("runtimes"));
        return m;
    }

    /** 轻量健康检查：供容器编排 / 部署脚本探活，不触发任何运行时探测。 */
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", true);
        m.put("mode", labProperties.getMode());
        m.put("rangeVersion", labProperties.getRangeVersion());
        m.put("time", System.currentTimeMillis());
        return m;
    }
}
