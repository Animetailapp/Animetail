package eu.kanade.tachiyomi.data.opdetect

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

class AudioFingerprintTest {

    @Test
    fun `a written fingerprint reads back the same`() {
        val fingerprint = AudioFingerprint(intArrayOf(1, -2, 3), booleanArrayOf(false, true, false))
        val bytes = ByteArrayOutputStream().also { fingerprint.writeTo(DataOutputStream(it)) }.toByteArray()

        val read = AudioFingerprint.readFrom(DataInputStream(ByteArrayInputStream(bytes)))

        assertArrayEquals(fingerprint.hashes, read.hashes)
        assertArrayEquals(fingerprint.silent, read.silent)
    }

    @ParameterizedTest
    @ValueSource(ints = [-1, Int.MAX_VALUE])
    fun `a corrupt size is an IOException, so the cached file is discarded`(size: Int) {
        val bytes = ByteArrayOutputStream().also { DataOutputStream(it).writeInt(size) }.toByteArray()

        assertThrows<IOException> { AudioFingerprint.readFrom(DataInputStream(ByteArrayInputStream(bytes))) }
    }
}
