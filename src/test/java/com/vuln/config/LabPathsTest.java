package com.vuln.config;

import org.junit.Test;

import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * LabPaths 单测：统一项目根解析 + 目录穿越防护。
 */
public class LabPathsTest {

    private LabPaths labPaths(String root) {
        RuntimeProperties props = new RuntimeProperties();
        props.setProjectDir(root);
        return new LabPaths(props);
    }

    @Test
    public void resolvesInsideRoot() {
        LabPaths paths = labPaths(System.getProperty("java.io.tmpdir"));
        Path target = paths.resolve("a/b/c.txt");
        assertTrue("should stay inside root", target.startsWith(paths.root()));
    }

    @Test
    public void rejectsTraversal() {
        LabPaths paths = labPaths(System.getProperty("java.io.tmpdir"));
        try {
            paths.resolve("../../etc/passwd");
            fail("expected SecurityException for path traversal");
        } catch (SecurityException expected) {
            // ok
        }
    }

    @Test
    public void rootIsAbsoluteAndNormalized() {
        LabPaths paths = labPaths(".");
        assertTrue("root absolute", paths.root().isAbsolute());
        assertEquals("root normalized", paths.root(), paths.root().normalize());
    }
}
