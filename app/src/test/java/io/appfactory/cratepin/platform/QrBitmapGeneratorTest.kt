package io.appfactory.cratepin.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrBitmapGeneratorTest {
    @Test
    fun truncateUtf8_preservesAsciiAndHandlesLimits() {
        assertEquals("cratepin", QrBitmapGenerator.truncateUtf8("cratepin", 32))
        assertEquals("crate", QrBitmapGenerator.truncateUtf8("cratepin", 5))
        assertEquals("", QrBitmapGenerator.truncateUtf8("cratepin", 0))
        assertEquals("", QrBitmapGenerator.truncateUtf8("cratepin", -3))
        assertEquals("", QrBitmapGenerator.truncateUtf8("", 10))
    }

    @Test
    fun truncateUtf8_neverSplitsMultiByteUtf8OrSurrogatePairs() {
        // 2-byte UTF-8 ('é' = C3 A9)
        val twoByte = "ééé"
        val t2 = QrBitmapGenerator.truncateUtf8(twoByte, 5)
        assertEquals("éé", t2)
        assertTrue(t2.toByteArray(Charsets.UTF_8).size <= 5)

        // 3-byte UTF-8 ('中' = E4 B8 AD)
        val threeByte = "中中中"
        val t3 = QrBitmapGenerator.truncateUtf8(threeByte, 7)
        assertEquals("中中", t3)
        assertTrue(t3.toByteArray(Charsets.UTF_8).size <= 7)

        // 4-byte UTF-8 surrogate pairs ('😀' = F0 9F 98 80)
        val fourByte = "😀😀😀"
        val t4 = QrBitmapGenerator.truncateUtf8(fourByte, 9)
        assertEquals("😀😀", t4)
        assertTrue(t4.toByteArray(Charsets.UTF_8).size <= 9)

        // Boundary smaller than first 4-byte character
        assertEquals("", QrBitmapGenerator.truncateUtf8("😀", 3))
    }

    @Test
    fun truncateUtf8_handlesLargeMultiBytePayloadInLinearTime() {
        val large = "aé中😀".repeat(50_000)
        val truncated = QrBitmapGenerator.truncateUtf8(large, 1_800)
        val bytes = truncated.toByteArray(Charsets.UTF_8)
        assertTrue(bytes.size <= 1_800)
        assertTrue(bytes.size >= 1_796)
    }
}
