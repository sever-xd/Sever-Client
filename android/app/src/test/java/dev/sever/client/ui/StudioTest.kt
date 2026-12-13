package dev.sever.client.ui

import org.junit.Assert.*
import org.junit.Test
import dev.sever.client.data.SeverStyle

class StudioTest {
    @Test fun styleBounds() {
        val style = SeverStyle("ffffff", "#ABCDEF", "Неон", 1f, 0f, true, true)
        assertThrows(IllegalArgumentException::class.java) { style.copy(color = "#gg0000") }
        assertThrows(IllegalArgumentException::class.java) { style.copy(speed = Float.NaN) }
        assertThrows(IllegalArgumentException::class.java) { style.copy(intensity = 1.01f) }
    }
    @Test fun fftBins() {
        val data = byteArrayOf(100, 100, 3, 4, 0, 0)
        val bands = spectrum(data)
        assertEquals(kotlin.math.sqrt(5f / 128f), bands.first(), 0.0001f)
        assertTrue(bands.drop(1).all { it == 0f })
        assertTrue(spectrum(byteArrayOf()).all { it == 0f })
    }
    @Test fun rgb() {
        assertEquals(0xffff00aa.toInt(), parseHex("#Ff00Aa"))
        assertEquals(0xff000000.toInt(), parseHex("000000"))
    }
    @Test fun invalidColors() {
        listOf("", "#XYZ123", "123", "11223344", "-12345").forEach { assertNull(parseHex(it)) }
    }
}
