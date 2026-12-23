package eu.kanade.tachiyomi.util

import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

/**
 * The files [LocalHttpServer] may serve. The server listens on the whole network, so it answers
 * only for the unguessable token handed out when the app registers a file to cast.
 */
class LocalFileRegistry(private val random: SecureRandom = SecureRandom()) {

    /** A registered file: where to read it and, when known, the content type to announce. */
    data class Entry(val uri: String, val mimeType: String?)

    private val entries = ConcurrentHashMap<String, Entry>()
    private val tokensByUri = ConcurrentHashMap<String, String>()

    /**
     * Makes [uri] servable and returns its token. Registering the same [uri] again returns the same
     * token, so a link already sent to a device keeps working.
     */
    fun register(uri: String, mimeType: String? = null): String {
        val token = tokensByUri.computeIfAbsent(uri) { newToken() }
        entries[token] = Entry(uri, mimeType)
        return token
    }

    /** The file registered under [token], or null if there is none. */
    fun find(token: String): Entry? = entries[token]

    private fun newToken(): String {
        val bytes = ByteArray(TOKEN_BYTES).also(random::nextBytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val TOKEN_BYTES = 16

        /** Shared by the cast code that registers files and the server that answers for them. */
        val shared = LocalFileRegistry()
    }
}
