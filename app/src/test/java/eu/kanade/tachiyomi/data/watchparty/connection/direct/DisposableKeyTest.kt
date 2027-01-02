package eu.kanade.tachiyomi.data.watchparty.connection.direct

import okio.ByteString.Companion.decodeHex
import okio.ByteString.Companion.toByteString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigInteger

/** The first vectors published with BIP-340. */
class DisposableKeyTest {
    @Test
    fun `signs like the published examples`() {
        check(
            secret = "0000000000000000000000000000000000000000000000000000000000000003",
            publicKey = "f9308a019258c31049344f85f89d5229b531c845836f99b08601f113bce036f9",
            random = "0000000000000000000000000000000000000000000000000000000000000000",
            message = "0000000000000000000000000000000000000000000000000000000000000000",
            signature = "e907831f80848d1069a5371b402410364bdf1c5f8307b0084c55f1ce2dca8215" +
                "25f66a4a85ea8b71e482a74f382d2ce5ebeee8fdb2172f477df4900d310536c0",
        )
        check(
            secret = "b7e151628aed2a6abf7158809cf4f3c762e7160f38b4da56a784d9045190cfef",
            publicKey = "dff1d77f2a671c5f36183726db2341be58feae1da2deced843240f7b502ba659",
            random = "0000000000000000000000000000000000000000000000000000000000000001",
            message = "243f6a8885a308d313198a2e03707344a4093822299f31d0082efa98ec4e6c89",
            signature = "6896bd60eeae296db48a229ff71dfe071bde413e6d43f917dc8dcf8c78de3341" +
                "8906d11ac976abccb20b091292bff4ea897efcb639ea871cfa95f6de339e4b0a",
        )
    }

    private fun check(secret: String, publicKey: String, random: String, message: String, signature: String) {
        val key = DisposableKey(BigInteger(secret, 16))
        assertEquals(publicKey, key.publicKey.toByteString().hex())
        val signed = key.sign(message.decodeHex().toByteArray(), random.decodeHex().toByteArray())
        assertEquals(signature, signed.toByteString().hex())
    }
}
