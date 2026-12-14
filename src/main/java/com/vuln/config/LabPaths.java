package com.vuln.config;

import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 统一的项目根目录解析器。
 *
 * <p>所有文件/工具类一律通过本组件解析路径，禁止再裸用 {@code Paths.get("")}
 * （后者取的是进程工作目录，从不同目录启动 jar 时会漂移）。</p>
 */
@Component
public class LabPaths {

    private final Path root;

    public LabPaths(RuntimeProperties properties) {
        String configured = properties.getProjectDir();
        if (configured == null || configured.trim().isEmpty()) {
            configured = ".";
        }
        this.root = Paths.get(configured).toAbsolutePath().normalize();
    }

    /** 项目根目录（绝对、规范化）。 */
    public Path root() {
        return root;
    }

    /**
     * 解析项目内的相对路径，并强制其仍位于项目根目录下，防止路径穿越。
     */
    public Path resolve(String relative) {
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) {
            throw new SecurityException("path escapes project root: " + relative);
        }
        return target;
    }
}
