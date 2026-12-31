package eu.kanade.tachiyomi.data.watchparty.connection.direct

import java.math.BigInteger
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * A key made to be used for a while and thrown away, which signs as BIP-340 says.
 *
 * Public Nostr servers only take signed messages. It isn't protected against someone measuring how long it takes, so
 * it's no good for keys that are worth something.
 */
internal class DisposableKey(secret: BigInteger = BigInteger(256, SecureRandom()).mod(ORDER - TWO) + BigInteger.ONE) {
    private val point = GENERATOR * secret
    private val secret = if (point.y.testBit(0)) ORDER - secret else secret

    val publicKey: ByteArray = point.x.toBytes()

    fun sign(message: ByteArray, random: ByteArray = ByteArray(32).also(SecureRandom()::nextBytes)): ByteArray {
        val masked = secret.xor(BigInteger(1, taggedHash("BIP0340/aux", random))).toBytes()
        val nonce = BigInteger(1, taggedHash("BIP0340/nonce", masked, publicKey, message)).mod(ORDER)
        val commitment = GENERATOR * nonce
        val evenNonce = if (commitment.y.testBit(0)) ORDER - nonce else nonce
        val x = commitment.x.toBytes()
        val challenge = BigInteger(1, taggedHash("BIP0340/challenge", x, publicKey, message)).mod(ORDER)
        return x + (evenNonce + challenge * secret).mod(ORDER).toBytes()
    }

    private class Point(val x: BigInteger, val y: BigInteger) {
        operator fun plus(other: Point): Point {
            val slope = if (x == other.x) {
                (THREE * x * x) * (TWO * y).modInverse(FIELD)
            } else {
                (other.y - y) * (other.x - x).modInverse(FIELD)
            }
            val sumX = (slope * slope - x - other.x).mod(FIELD)
            return Point(sumX, (slope * (x - sumX) - y).mod(FIELD))
        }

        // From the highest bit down, a multiple below the order never adds a point to itself or to its opposite.
        operator fun times(factor: BigInteger): Point {
            var result = this
            for (bit in factor.bitLength() - 2 downTo 0) {
                result += result
                if (factor.testBit(bit)) result += this
            }
            return result
        }
    }

    private companion object {
        val TWO: BigInteger = BigInteger.valueOf(2)
        val THREE: BigInteger = BigInteger.valueOf(3)
        val FIELD = BigInteger("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEFFFFFC2F", 16)
        val ORDER = BigInteger("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141", 16)
        val GENERATOR = Point(
            BigInteger("79BE667EF9DCBBAC55A06295CE870B07029BFCDB2DCE28D959F2815B16F81798", 16),
            BigInteger("483ADA7726A3C4655DA4FBFC0E1108A8FD17B448A68554199C47D08FFB10D4B8", 16),
        )

        fun taggedHash(tag: String, vararg parts: ByteArray): ByteArray {
            val digest = MessageDigest.getInstance("SHA-256")
            val start = digest.digest(tag.toByteArray())
            digest.update(start)
            digest.update(start)
            parts.forEach(digest::update)
            return digest.digest()
        }

        fun BigInteger.toBytes(): ByteArray {
            val bytes = toByteArray()
            if (bytes.size < 32) return ByteArray(32 - bytes.size) + bytes
            return bytes.copyOfRange(bytes.size - 32, bytes.size)
        }
    }
}
