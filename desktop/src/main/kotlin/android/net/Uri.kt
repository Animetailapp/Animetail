package android.net

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

class Uri private constructor(private val raw: String) {

    private val parsed: URI? = runCatching { URI(raw) }.getOrNull()

    val scheme: String? get() = parsed?.scheme
    val host: String? get() = parsed?.host
    val port: Int get() = parsed?.port ?: -1
    val authority: String? get() = parsed?.authority
    val path: String? get() = parsed?.path
    val encodedPath: String? get() = parsed?.rawPath
    val query: String? get() = parsed?.query
    val encodedQuery: String? get() = parsed?.rawQuery
    val fragment: String? get() = parsed?.fragment
    val encodedFragment: String? get() = parsed?.rawFragment
    val schemeSpecificPart: String? get() = parsed?.schemeSpecificPart

    val pathSegments: List<String>
        get() = path.orEmpty()
            .split('/')
            .filter { it.isNotEmpty() }

    val lastPathSegment: String? get() = pathSegments.lastOrNull()

    val queryParameterNames: Set<String>
        get() = parseQueryParams().keys

    fun getQueryParameter(key: String): String? = parseQueryParams()[key]?.firstOrNull()

    fun getQueryParameters(key: String): List<String> = parseQueryParams()[key].orEmpty()

    private fun parseQueryParams(): Map<String, List<String>> {
        val rawQ = encodedQuery ?: return emptyMap()
        if (rawQ.isEmpty()) return emptyMap()
        val map = linkedMapOf<String, MutableList<String>>()
        rawQ.split('&').forEach { part ->
            if (part.isEmpty()) return@forEach
            val idx = part.indexOf('=')
            val k = if (idx >= 0) part.substring(0, idx) else part
            val v = if (idx >= 0) part.substring(idx + 1) else ""
            val dk = URLDecoder.decode(k, Charsets.UTF_8)
            val dv = URLDecoder.decode(v, Charsets.UTF_8)
            map.getOrPut(dk) { mutableListOf() }.add(dv)
        }
        return map
    }

    fun buildUpon(): Builder = Builder(
        scheme = scheme,
        authority = authority,
        path = path ?: "",
        queryParams = parseQueryParams().flatMap { (k, vals) -> vals.map { k to it } }.toMutableList(),
        fragment = fragment,
    )

    override fun toString(): String = raw

    override fun equals(other: Any?): Boolean = other is Uri && other.raw == raw

    override fun hashCode(): Int = raw.hashCode()

    class Builder(
        private var scheme: String? = null,
        private var authority: String? = null,
        private var path: String = "",
        private val queryParams: MutableList<Pair<String, String>> = mutableListOf(),
        private var fragment: String? = null,
    ) {
        fun scheme(scheme: String?): Builder = apply { this.scheme = scheme }
        fun authority(authority: String?): Builder = apply { this.authority = authority }
        fun encodedAuthority(authority: String?): Builder = apply { this.authority = authority }
        fun path(path: String?): Builder = apply { this.path = path.orEmpty() }
        fun encodedPath(path: String?): Builder = apply { this.path = path.orEmpty() }

        fun appendPath(newSegment: String): Builder = apply {
            val encoded = encode(newSegment)
            path = if (path.isEmpty() || path.endsWith('/')) "$path$encoded" else "$path/$encoded"
        }

        fun appendEncodedPath(newSegment: String): Builder = apply {
            path = if (path.isEmpty() || path.endsWith('/')) "$path$newSegment" else "$path/$newSegment"
        }

        fun appendQueryParameter(key: String, value: String?): Builder = apply {
            queryParams.add(key to value.orEmpty())
        }

        fun clearQuery(): Builder = apply { queryParams.clear() }
        fun fragment(fragment: String?): Builder = apply { this.fragment = fragment }
        fun encodedFragment(fragment: String?): Builder = apply { this.fragment = fragment }

        fun build(): Uri {
            val sb = StringBuilder()
            if (!scheme.isNullOrEmpty()) {
                sb.append(scheme).append(':')
            }
            if (!authority.isNullOrEmpty()) {
                sb.append("//").append(authority)
            }
            if (path.isNotEmpty()) {
                if (!authority.isNullOrEmpty() && !path.startsWith('/')) {
                    sb.append('/')
                }
                sb.append(path)
            }
            if (queryParams.isNotEmpty()) {
                sb.append('?')
                sb.append(
                    queryParams.joinToString("&") { (k, v) ->
                        "${encode(k)}=${encode(v)}"
                    },
                )
            }
            if (!fragment.isNullOrEmpty()) {
                sb.append('#').append(fragment)
            }
            return Uri(sb.toString())
        }
    }

    companion object {
        @JvmField
        val EMPTY: Uri = Uri("")

        @JvmStatic
        fun parse(uriString: String): Uri = Uri(uriString)

        @JvmStatic
        fun encode(s: String?): String = if (s == null) "" else URLEncoder.encode(s, Charsets.UTF_8).replace("+", "%20")

        @JvmStatic
        fun decode(s: String?): String = if (s == null) "" else URLDecoder.decode(s, Charsets.UTF_8)
    }
}
