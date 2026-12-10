package coredevices.util.transcription

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GigaAmModelTest {
    private val tensorG4 = """
        processor	: 0
        Features	: fp asimd evtstrm aes pmull sha1 sha2 crc32 atomics fphp asimdhp cpuid asimdrdm lrcpc dcpop asimddp i8mm bf16
        CPU part	: 0xd46

        processor	: 7
        Features	: fp asimd evtstrm aes pmull sha1 sha2 crc32 atomics fphp asimdhp cpuid asimdrdm lrcpc dcpop asimddp i8mm bf16
        CPU part	: 0xd82
    """.trimIndent()

    @Test
    fun cpuWithAllFeaturesIsSupported() {
        assertTrue(cpuInfoSupportsGigaAm(tensorG4))
    }

    @Test
    fun cpuWithoutI8mmIsNotSupported() {
        val cortexA76 = tensorG4.replaceFirst(" i8mm", "")
        assertFalse(cpuInfoSupportsGigaAm(cortexA76))
    }

    @Test
    fun cpuInfoWithoutFeaturesIsNotSupported() {
        assertFalse(cpuInfoSupportsGigaAm("processor\t: 0\n"))
    }

    @Test
    fun pcm16IsLittleEndianAndScaled() {
        val pcm = byteArrayOf(0x00, 0x00, 0x00, 0x40, 0x00, 0x80.toByte(), 0xff.toByte(), 0x7f)
        assertContentEquals(floatArrayOf(0f, 0.5f, -1f, 32767f / 32768f), pcm16ToFloat(pcm))
    }
}
