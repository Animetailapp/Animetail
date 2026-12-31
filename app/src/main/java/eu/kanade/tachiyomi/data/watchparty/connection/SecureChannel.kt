package eu.kanade.tachiyomi.data.watchparty.connection

import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** The host refused what was sent because it was encrypted with another password. */
class WrongPasswordException : IOException("The room has another password")

/** Whoever answered isn't the host the invitation was made by. */
class WrongHostException : IOException("The host doesn't have the key of the room")

/** The keys of a room. Its id is the hash of the public one, so nobody else can pose as its host. */
class RoomKeys private constructor(internal val pair: KeyPair) {
    val roomId: String = roomId(pair.public.encoded)
    val publicKey: ByteArray get() = pair.public.encoded

    /** Proves that [message] comes from the host, see [isSignedBy]. */
    fun sign(message: ByteArray): ByteArray = Signature.getInstance(SIGNATURE).run {
        initSign(pair.private)
        update(message)
        sign()
    }

    companion object {
        fun generate() = RoomKeys(newKeyPair())

        fun isSignedBy(publicKey: ByteArray, message: ByteArray, signature: ByteArray): Boolean = try {
            Signature.getInstance(SIGNATURE).run {
                initVerify(decodePublicKey(publicKey))
                update(message)
                verify(signature)
            }
        } catch (_: GeneralSecurityException) {
            false
        }

        internal fun roomId(publicKey: ByteArray): String =
            sha256(publicKey).take(ROOM_ID_BYTES).joinToString("") { "%02x".format(it) }

        private const val ROOM_ID_BYTES = 16
        private const val SIGNATURE = "SHA256withECDSA"
    }
}

/**
 * Encrypted messages over any pair of streams.
 *
 * Both ends make a new pair of keys for every connection and forget it afterwards, so what was recorded can't be read
 * later, not even with the key of the room. That one also takes part, and only the host can use it. So does the room's
 * password, without being sent: the joining end has to prove it knows it before the host sends anything encrypted, as
 * that could be used to guess it offline. Every message is numbered, so repeated or reordered ones are refused.
 */
class SecureChannel private constructor(
    private val input: DataInputStream,
    private val output: DataOutputStream,
    private val receivingKey: SecretKeySpec,
    private val sendingKey: SecretKeySpec,
    private val connection: Closeable,
    @Volatile private var canSend: Boolean,
) : Closeable by connection {
    private var received = 0L
    private var sent = 0L

    /** Can be called from any thread. The host can't send until it has read something from the other end. */
    @Synchronized
    fun send(message: ByteArray) {
        if (!canSend) throw IOException("The other end hasn't proved that it knows the password")
        // Before it takes a number, or the other end would wait for it forever.
        if (message.size > MAX_MESSAGE_BYTES) throw IOException("The message is too long")
        val encrypted = cipher(Cipher.ENCRYPT_MODE, sendingKey, sent++).doFinal(message)
        try {
            output.writeInt(encrypted.size)
            output.write(encrypted)
            output.flush()
        } catch (e: IOException) {
            // Part of it may have been sent, so nothing after it could be read.
            close()
            throw e
        }
    }

    /**
     * Waits for the next message. Only one thread can receive.
     *
     * @throws WrongPasswordException when the other end couldn't read what was sent to it.
     */
    fun receive(): ByteArray {
        val size = input.readInt()
        if (size == REFUSED) throw WrongPasswordException()
        if (size !in 1..MAX_FRAME_BYTES) throw IOException("Unexpected message of $size bytes")
        val encrypted = ByteArray(size).also(input::readFully)
        return try {
            cipher(Cipher.DECRYPT_MODE, receivingKey, received++).doFinal(encrypted).also { canSend = true }
        } catch (e: GeneralSecurityException) {
            // Whoever has another password is told before closing. After that, someone is changing the messages.
            if (canSend) close() else refuse()
            throw IOException("The message can't be decrypted", e)
        }
    }

    @Synchronized
    private fun refuse() {
        output.writeInt(REFUSED)
        output.flush()
    }

    companion object {
        /** Opens the host's end of a connection. */
        fun accept(
            input: InputStream,
            output: OutputStream,
            keys: RoomKeys,
            accessKey: ByteArray,
            connection: Closeable,
        ): SecureChannel {
            val source = DataInputStream(input)
            val sink = DataOutputStream(output)
            val joining = JoiningHello.read(source)
            val pair = newKeyPair()
            val hosting = HostingHello(keys.publicKey, pair.public.encoded, randomBytes(NONCE_BYTES))
            hosting.write(sink)
            val secret = agree(keys.pair, joining.publicKey) + agree(pair, joining.publicKey)
            return SecureChannel(
                source,
                sink,
                receivingKey = deriveKey(secret, accessKey, joining, hosting, JOINING),
                sendingKey = deriveKey(secret, accessKey, joining, hosting, HOSTING),
                connection,
                canSend = false,
            )
        }

        /**
         * Opens the joining end of a connection.
         *
         * @throws WrongHostException when the other end isn't the host of [roomId].
         */
        fun join(
            input: InputStream,
            output: OutputStream,
            roomId: String,
            accessKey: ByteArray,
            connection: Closeable,
        ): SecureChannel {
            val source = DataInputStream(input)
            val sink = DataOutputStream(output)
            val pair = newKeyPair()
            val joining = JoiningHello(pair.public.encoded, randomBytes(NONCE_BYTES)).also { it.write(sink) }
            val hosting = HostingHello.read(source)
            if (RoomKeys.roomId(hosting.roomKey) != roomId) throw WrongHostException()
            val secret = agree(pair, hosting.roomKey) + agree(pair, hosting.publicKey)
            return SecureChannel(
                source,
                sink,
                receivingKey = deriveKey(secret, accessKey, joining, hosting, HOSTING),
                sendingKey = deriveKey(secret, accessKey, joining, hosting, JOINING),
                connection,
                canSend = true,
            )
        }

        /** What the password of a room adds to its keys. Slow on purpose, to make guessing it expensive. */
        fun accessKey(password: String, roomId: String): ByteArray {
            if (password.isEmpty()) return ByteArray(0)
            val spec = PBEKeySpec(password.toCharArray(), roomId.toByteArray(), PASSWORD_ITERATIONS, KEY_BYTES * 8)
            return try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
        }

        private fun agree(own: KeyPair, otherPublicKey: ByteArray): ByteArray = try {
            KeyAgreement.getInstance("ECDH").run {
                init(own.private)
                doPhase(decodePublicKey(otherPublicKey), true)
                generateSecret()
            }
        } catch (e: GeneralSecurityException) {
            throw IOException("The other device sent an invalid key", e)
        }

        private fun deriveKey(
            secret: ByteArray,
            accessKey: ByteArray,
            joining: JoiningHello,
            hosting: HostingHello,
            direction: String,
        ): SecretKeySpec {
            val transcript = sha256(CONTEXT.toByteArray() + VERSION + joining.toBytes() + hosting.toBytes())
            // HKDF with a single block of output
            val extracted = hmac(transcript, secret + accessKey)
            return SecretKeySpec(hmac(extracted, "watch-party $direction".toByteArray() + 1), "AES")
        }

        private fun cipher(mode: Int, key: SecretKeySpec, number: Long): Cipher {
            val iv = ByteBuffer.allocate(IV_BYTES).putInt(0).putLong(number).array()
            return Cipher.getInstance("AES/GCM/NoPadding").apply { init(mode, key, GCMParameterSpec(TAG_BITS, iv)) }
        }

        private fun hmac(key: ByteArray, message: ByteArray): ByteArray =
            Mac.getInstance("HmacSHA256").run {
                init(SecretKeySpec(key, algorithm))
                doFinal(message)
            }

        private fun DataOutputStream.writeHello(content: ByteArray) {
            writeInt(MAGIC)
            writeByte(VERSION.toInt())
            write(content)
            flush()
        }

        private fun DataInputStream.readStart() {
            if (readInt() != MAGIC) throw IOException("The other device isn't in a watch party")
            val version = readByte()
            if (version != VERSION) throw IOException("The other device uses version $version of watch party")
        }

        private fun DataInputStream.readBytes(count: Int) = ByteArray(count).also(::readFully)

        private const val CONTEXT = "animetail watch party"
        private const val VERSION: Byte = 2
        private const val MAGIC = 0x41_4E_57_50
        private const val PUBLIC_KEY_BYTES = 91
        private const val JOINING = "joining"
        private const val HOSTING = "hosting"
        private const val REFUSED = 0
        private const val MAX_FRAME_BYTES = 64 * 1024
        private const val NONCE_BYTES = 16
        private const val KEY_BYTES = 32
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128
        internal const val MAX_MESSAGE_BYTES = MAX_FRAME_BYTES - TAG_BITS / 8
        private const val PASSWORD_ITERATIONS = 600_000
    }

    /** The first thing the joining end sends. Together with the answer, the only one that isn't encrypted. */
    private class JoiningHello(val publicKey: ByteArray, private val nonce: ByteArray) {
        fun toBytes() = publicKey + nonce

        fun write(output: DataOutputStream) = output.writeHello(toBytes())

        companion object {
            fun read(input: DataInputStream): JoiningHello {
                input.readStart()
                return JoiningHello(input.readBytes(PUBLIC_KEY_BYTES), input.readBytes(NONCE_BYTES))
            }
        }
    }

    /**
     * What the host answers.
     *
     * @param roomKey the one its room is recognized by.
     * @param publicKey only for this connection.
     */
    private class HostingHello(val roomKey: ByteArray, val publicKey: ByteArray, private val nonce: ByteArray) {
        fun toBytes() = roomKey + publicKey + nonce

        fun write(output: DataOutputStream) = output.writeHello(toBytes())

        companion object {
            fun read(input: DataInputStream): HostingHello {
                input.readStart()
                return HostingHello(
                    input.readBytes(PUBLIC_KEY_BYTES),
                    input.readBytes(PUBLIC_KEY_BYTES),
                    input.readBytes(NONCE_BYTES),
                )
            }
        }
    }
}

private fun decodePublicKey(encoded: ByteArray): PublicKey =
    KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(encoded))

private fun newKeyPair(): KeyPair =
    KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()

private fun randomBytes(count: Int) = ByteArray(count).also(SecureRandom()::nextBytes)

private fun sha256(bytes: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(bytes)
