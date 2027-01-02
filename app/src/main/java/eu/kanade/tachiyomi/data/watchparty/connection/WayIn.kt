package eu.kanade.tachiyomi.data.watchparty.connection

/** How someone reached the device of the host. Only the host knows it, as it says something of where they are. */
sealed interface WayIn {
    data object SameNetwork : WayIn

    /** From another network, without a server in between. */
    data object Direct : WayIn

    data class Through(val server: PartyServer) : WayIn
}
