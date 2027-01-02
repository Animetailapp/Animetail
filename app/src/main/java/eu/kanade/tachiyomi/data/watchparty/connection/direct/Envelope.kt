package eu.kanade.tachiyomi.data.watchparty.connection.direct

import okio.ByteString.Companion.encodeUtf8
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Closes messages so that only those who know [secret] can read them. */
internal class Envelope(secret: String) {
    private val key = SecretKeySpec("animetail party key $secret".encodeUtf8().sha256().toByteArray(), "AES")

    fun seal(message: ByteArray): ByteArray {
        val iv = ByteArray(IV_BYTES).also(SecureRandom()::nextBytes)
        val cipher = Cipher.getInstance(CIPHER).apply { init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv)) }
        return iv + cipher.doFinal(message)
    }

    /** @return null when it was closed with another secret, or changed. */
    fun open(sealed: ByteArray): ByteArray? {
        if (sealed.size <= IV_BYTES) return null
        return try {
            Cipher.getInstance(CIPHER).run {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, sealed, 0, IV_BYTES))
                doFinal(sealed, IV_BYTES, sealed.size - IV_BYTES)
            }
        } catch (_: GeneralSecurityException) {
            null
        }
    }

    private companion object {
        const val CIPHER = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}
