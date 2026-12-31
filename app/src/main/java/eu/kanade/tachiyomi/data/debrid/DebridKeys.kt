package eu.kanade.tachiyomi.data.debrid

import okio.ByteString.Companion.decodeBase64

/**
 * Debrid links carry the user's API key, which gives access to their account, and logs with those links
 * are shared in public to report problems.
 */
object DebridKeys {
    private const val REDACTED = "<redacted>"

    // Torrentio's "/resolve/realdebrid/<key>/" and "|realdebrid=<key>/"
    private val KEY = Regex(
        """((?:realdebrid|premiumize|alldebrid|debridlink|easydebrid|offcloud|torbox|putio)(?:=|%3D|/))""" +
            """[^/|&\s"']+?(?=%7C|[/|&\s"']|$)""",
        RegexOption.IGNORE_CASE,
    )

    // "http" in Base64: the player's local proxy has the link it reads in its own URL
    private val ENCODED_LINK = Regex("""aHR0c[\w+-]+""")

    /** [text] without the API keys of its debrid links, also when a link is encoded in the URL of the local proxy. */
    fun redact(text: String): String {
        return text.replace(ENCODED_LINK) { if (hasKey(it.value)) REDACTED else it.value }
            .replace(KEY) { it.groupValues[1] + REDACTED }
    }

    private fun hasKey(encodedLink: String): Boolean {
        // A log line can cut the link anywhere
        val wholeGroups = encodedLink.take(encodedLink.length / 4 * 4)
        return wholeGroups.decodeBase64()?.utf8()?.let(KEY::containsMatchIn) == true
    }
}
