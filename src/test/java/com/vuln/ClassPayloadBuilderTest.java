package com.vuln;

import com.vuln.util.ClassPayloadBuilder;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * ClassPayloadBuilder 离线单测：只校验生成的字节码具备合法 class 文件头，
 * 不依赖运行中的 Fastjson / JVM 环境。
 */
public class ClassPayloadBuilderTest {

    private static final int MAGIC = 0xCAFEBABE;

    private int readInt(byte[] b, int off) {
        return ((b[off] & 0xff) << 24) | ((b[off + 1] & 0xff) << 16)
            | ((b[off + 2] & 0xff) << 8) | (b[off + 3] & 0xff);
    }

    @Test
    public void commandClassHasValidMagic() throws Exception {
        byte[] bytes = ClassPayloadBuilder.buildCommandClass("com.vuln.payload.TestCmd", "id");
        assertTrue("non-empty", bytes.length > 8);
        assertEquals("class magic", MAGIC, readInt(bytes, 0));
    }

    @Test
    public void transletClassHasValidMagic() throws Exception {
        byte[] bytes = ClassPayloadBuilder.buildCommandTranslet("com.vuln.payload.TestTranslet", "id");
        assertTrue("non-empty", bytes.length > 8);
        assertEquals("class magic", MAGIC, readInt(bytes, 0));
    }

    @Test
    public void jsonTypeProbeClassHasValidMagic() throws Exception {
        byte[] bytes = ClassPayloadBuilder.buildJsonTypeProbeClass(
            "jar:http://127.0.0.1:8000/probe!/Exception", "id", true, true);
        assertTrue("non-empty", bytes.length > 8);
        assertEquals("class magic", MAGIC, readInt(bytes, 0));
    }
}
