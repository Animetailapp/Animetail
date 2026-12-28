package eu.kanade.tachiyomi.data.download.anime

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class HostConnectionsTest {

    @Test
    fun `each refused connection leaves the limit at the ones still open`() {
        val connections = HostConnections(16)

        connections.withOpen(10) {
            connections.refuse(6)
        }

        connections.limit shouldBe 10
    }

    @Test
    fun `a refusal with few connections open keeps the minimum`() {
        val connections = HostConnections(16)

        connections.withConnection { connections.reduceToAccepted(minimum = 4) }

        connections.limit shouldBe 4
    }

    @Test
    fun `a refusal never raises the limit`() {
        val connections = HostConnections(16)

        connections.withOpen(8) {
            connections.reduceTo(4)
            connections.reduceToAccepted(minimum = 4)
        }

        connections.limit shouldBe 4
    }

    private fun HostConnections.withOpen(count: Int, block: () -> Unit) {
        if (count == 0) block() else withConnection { withOpen(count - 1, block) }
    }

    /** Opens [count] connections more, all refused while the others stay open. */
    private fun HostConnections.refuse(count: Int) {
        if (count == 0) return
        withConnection {
            refuse(count - 1)
            reduceToAccepted(minimum = 4)
        }
    }
}
