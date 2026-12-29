package com.animetail.desktop.data

/**
 * Boolean/fielded library search engine supporting:
 * - Implicit AND between terms
 * - Explicit `&&` / `AND` and `||` / `OR`
 * - Negation with leading `-`
 * - Parenthesized grouping `(...)`
 * - Quoted strings `"..."` and `'...'`
 * - Field prefixes: `title:`, `author:`, `artist:`, `desc:`/`description:`, `genre:`/`tag:`,
 *   `source:`/`src:`, `source_id:`/`sourceid:`/`src_id:`/`srcid:`, `language:`/`lang:`,
 *   `notes:`/`note:`, `status:`, `type:`/`media:`, `tracked:`, `downloaded:`, `bookmarked:`,
 *   `started:`
 * - Numeric/date comparisons (`:`, `=`, `>`, `<`, `>=`, `<=`) for:
 *   `id`, `added` (ISO `yyyy-MM-dd` or epoch ms), `unread`/`unseen`, `read`/`seen`,
 *   `total`/`episodes`/`chapters` (`fetchinterval`/`fi` and `nextupdate`/`nu` are accepted
 *   without crashing; `MediaEntry` does not currently store those fields)
 */
object LibrarySearchEngine {

    fun filter(
        entries: List<MediaEntry>,
        query: String,
        isTrackedResolver: (MediaEntry) -> Boolean = { false },
        isDownloadedResolver: (MediaEntry) -> Boolean = { false },
        sourceLanguageResolver: (MediaEntry) -> String = { "" },
        sourceNameResolver: (MediaEntry) -> String,
    ): List<MediaEntry> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return entries
        val tokens = tokenize(trimmed)
        if (tokens.isEmpty()) return entries
        val ast = Parser(tokens).parse() ?: return entries
        return entries.filter { entry ->
            evaluate(
                expr = ast,
                entry = entry,
                sourceName = sourceNameResolver(entry),
                sourceLanguage = sourceLanguageResolver(entry),
                isTracked = isTrackedResolver(entry),
                isDownloaded = isDownloadedResolver(entry),
            )
        }
    }

    private sealed class Token {
        data object And : Token()
        data object Or : Token()
        data object Not : Token()
        data object LParen : Token()
        data object RParen : Token()
        data class Term(val text: String, val quoted: Boolean) : Token()
    }

    private sealed class Expr {
        data class And(val left: Expr, val right: Expr) : Expr()
        data class Or(val left: Expr, val right: Expr) : Expr()
        data class Not(val inner: Expr) : Expr()
        data class Predicate(
            val field: String?,
            val op: String,
            val value: String,
        ) : Expr()
    }

    private fun tokenize(input: String): List<Token> {
        val result = mutableListOf<Token>()
        var i = 0
        val n = input.length

        while (i < n) {
            val c = input[i]
            when {
                c.isWhitespace() -> i++

                c == '(' -> {
                    result += Token.LParen
                    i++
                }

                c == ')' -> {
                    result += Token.RParen
                    i++
                }

                c == '&' && i + 1 < n && input[i + 1] == '&' -> {
                    result += Token.And
                    i += 2
                }

                c == '|' && i + 1 < n && input[i + 1] == '|' -> {
                    result += Token.Or
                    i += 2
                }

                c == '-' && (
                    result.isEmpty() ||
                        result.last() !is Token.Term ||
                        (i > 0 && input[i - 1].isWhitespace())
                    ) -> {
                    result += Token.Not
                    i++
                }

                c == '"' || c == '\'' -> {
                    val (quotedText, nextIdx) = readQuoted(input, i)
                    result += Token.Term(quotedText, quoted = true)
                    i = nextIdx
                }

                else -> {
                    val sb = StringBuilder()
                    var hadQuote = false
                    var quoteBeforeOp = false
                    var seenOp = false
                    while (i < n) {
                        val ch = input[i]
                        if (ch.isWhitespace() || ch == '(' || ch == ')') break
                        if (ch == '&' && i + 1 < n && input[i + 1] == '&') break
                        if (ch == '|' && i + 1 < n && input[i + 1] == '|') break
                        if (ch == '"' || ch == '\'') {
                            val (q, nextIdx) = readQuoted(input, i)
                            sb.append(q)
                            hadQuote = true
                            if (!seenOp) quoteBeforeOp = true
                            i = nextIdx
                        } else {
                            if (ch == ':' || ch == '=' || ch == '<' || ch == '>') seenOp = true
                            sb.append(ch)
                            i++
                        }
                    }
                    val text = sb.toString()
                    if (text.isNotEmpty()) {
                        if (!hadQuote && text.equals("AND", ignoreCase = true)) {
                            result += Token.And
                        } else if (!hadQuote && text.equals("OR", ignoreCase = true)) {
                            result += Token.Or
                        } else {
                            result += Token.Term(text, quoted = quoteBeforeOp)
                        }
                    }
                }
            }
        }
        return result
    }

    private fun readQuoted(input: String, start: Int): Pair<String, Int> {
        val quote = input[start]
        val sb = StringBuilder()
        var i = start + 1
        while (i < input.length) {
            val ch = input[i]
            if (ch == '\\' && i + 1 < input.length) {
                sb.append(input[i + 1])
                i += 2
            } else if (ch == quote) {
                return sb.toString() to (i + 1)
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString() to i
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0

        fun parse(): Expr? {
            if (tokens.isEmpty()) return null
            return parseOr()
        }

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun consume(): Token = tokens[pos++]

        private fun parseOr(): Expr? {
            var left = parseAnd() ?: return null
            while (peek() is Token.Or) {
                consume()
                val right = parseAnd() ?: break
                left = Expr.Or(left, right)
            }
            return left
        }

        private fun parseAnd(): Expr? {
            var left = parseUnary() ?: return null
            while (true) {
                val next = peek()
                if (next is Token.And) {
                    consume()
                    val right = parseUnary() ?: break
                    left = Expr.And(left, right)
                } else if (next is Token.Not || next is Token.LParen || next is Token.Term) {
                    val right = parseUnary() ?: break
                    left = Expr.And(left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): Expr? {
            return when (val next = peek()) {
                is Token.Not -> {
                    consume()
                    val inner = parseUnary() ?: return null
                    Expr.Not(inner)
                }

                is Token.LParen -> {
                    consume()
                    val inner = parseOr()
                    if (peek() is Token.RParen) consume()
                    inner
                }

                is Token.Term -> {
                    consume()
                    toPredicate(next)
                }

                is Token.RParen -> {
                    consume()
                    null
                }

                null, Token.And, Token.Or -> null
            }
        }

        private fun toPredicate(token: Token.Term): Expr.Predicate {
            val raw = token.text
            if (token.quoted) {
                return Expr.Predicate(field = null, op = ":", value = raw)
            }
            // Match field(>=|<=|>|<|=|:)value
            val match = FIELD_REGEX.matchEntire(raw)
            if (match != null) {
                val field = match.groupValues[1].lowercase()
                val op = match.groupValues[2]
                val value = match.groupValues[3]
                if (field in KNOWN_FIELDS) {
                    return Expr.Predicate(field = field, op = op, value = value)
                }
            }
            return Expr.Predicate(field = null, op = ":", value = raw)
        }
    }

    private val FIELD_REGEX = Regex("""^([a-zA-Z_]+)(>=|<=|>|<|=|:)(.+)$""")

    private val KNOWN_FIELDS = setOf(
        "id",
        "added",
        "fetchinterval",
        "fi",
        "nextupdate",
        "nu",
        "title",
        "author",
        "artist",
        "desc",
        "description",
        "genre",
        "tag",
        "source",
        "src",
        "source_id",
        "sourceid",
        "src_id",
        "srcid",
        "language",
        "lang",
        "notes",
        "note",
        "status",
        "type",
        "media",
        "tracked",
        "downloaded",
        "bookmarked",
        "started",
        "unread",
        "unseen",
        "read",
        "seen",
        "total",
        "episodes",
        "chapters",
    )

    private fun evaluate(
        expr: Expr,
        entry: MediaEntry,
        sourceName: String,
        sourceLanguage: String,
        isTracked: Boolean,
        isDownloaded: Boolean,
    ): Boolean = when (expr) {
        is Expr.And ->
            evaluate(expr.left, entry, sourceName, sourceLanguage, isTracked, isDownloaded) &&
                evaluate(expr.right, entry, sourceName, sourceLanguage, isTracked, isDownloaded)
        is Expr.Or ->
            evaluate(expr.left, entry, sourceName, sourceLanguage, isTracked, isDownloaded) ||
                evaluate(expr.right, entry, sourceName, sourceLanguage, isTracked, isDownloaded)
        is Expr.Not -> !evaluate(expr.inner, entry, sourceName, sourceLanguage, isTracked, isDownloaded)
        is Expr.Predicate -> evaluatePredicate(expr, entry, sourceName, sourceLanguage, isTracked, isDownloaded)
    }

    private fun evaluatePredicate(
        pred: Expr.Predicate,
        entry: MediaEntry,
        sourceName: String,
        sourceLanguage: String,
        isTracked: Boolean,
        isDownloaded: Boolean,
    ): Boolean {
        val v = pred.value.lowercase()
        val field = pred.field
        if (field == null) {
            return entry.effectiveTitle.contains(v, ignoreCase = true) ||
                entry.title.contains(v, ignoreCase = true) ||
                entry.effectiveAuthor?.contains(v, ignoreCase = true) == true ||
                entry.effectiveArtist?.contains(v, ignoreCase = true) == true ||
                entry.effectiveGenres.any { it.contains(v, ignoreCase = true) } ||
                entry.effectiveDescription?.contains(v, ignoreCase = true) == true ||
                entry.notes.contains(v, ignoreCase = true) ||
                sourceName.contains(v, ignoreCase = true)
        }
        return when (field) {
            "id" -> compareLong(entry.id, pred.op, v)
            "added" -> compareTimestamp(entry.dateAdded, pred.op, v)
            // MediaEntry does not currently store fetchInterval/nextUpdate; accept gracefully without matching false positives.
            "fetchinterval", "fi", "nextupdate", "nu" -> false
            "title" -> entry.effectiveTitle.contains(v, ignoreCase = true) || entry.title.contains(v, ignoreCase = true)
            "author" -> entry.effectiveAuthor?.contains(v, ignoreCase = true) == true
            "artist" -> entry.effectiveArtist?.contains(v, ignoreCase = true) == true
            "desc", "description" -> entry.effectiveDescription?.contains(v, ignoreCase = true) == true
            "genre", "tag" -> entry.effectiveGenres.any { it.contains(v, ignoreCase = true) }
            "source", "src" -> sourceName.contains(v, ignoreCase = true) || entry.sourceId.toString() == v
            "source_id", "sourceid", "src_id", "srcid" -> compareLong(entry.sourceId, pred.op, v)
            "language", "lang" -> sourceLanguage.ifBlank { entry.audioLanguage }.contains(v, ignoreCase = true)
            "notes", "note" -> entry.notes.contains(v, ignoreCase = true)
            "status" -> matchStatus(entry.status, v)
            "type", "media" -> entry.mediaType.name.equals(v, ignoreCase = true)
            "tracked" -> matchBoolean(isTracked, v)
            "downloaded" -> matchBoolean(isDownloaded, v)
            "bookmarked" -> matchBoolean(entry.hasBookmarked, v)
            "started" -> matchBoolean(entry.started, v)
            "unread", "unseen" -> compareNumber(entry.unreadOrUnseenCount, pred.op, v)
            "read", "seen" -> compareNumber((entry.totalCount - entry.unreadOrUnseenCount).coerceAtLeast(0), pred.op, v)
            "total", "episodes", "chapters" -> compareNumber(entry.totalCount, pred.op, v)
            else -> true
        }
    }

    private fun matchBoolean(actual: Boolean, value: String): Boolean = when (value) {
        "true", "yes", "1", "on", "si", "sí" -> actual
        "false", "no", "0", "off" -> !actual
        else -> actual
    }

    private fun matchStatus(status: Int, value: String): Boolean {
        val localizedLabel = MediaStatus.label(status).lowercase()
        val englishLabel = MediaStatus.englishLabel(status).lowercase()
        val normalized = when (value) {
            "ongoing", "airing", "emision", "emisión", "en emision", "en emisión", "laufend", "en cours" ->
                MediaStatus.ONGOING
            "completed", "completado", "complete", "abgeschlossen", "terminé", "concluído" ->
                MediaStatus.COMPLETED
            "licensed", "licenciado", "lizenz", "licencié" ->
                MediaStatus.LICENSED
            "finished", "publishing_finished", "finalizado", "beendet", "fini" ->
                MediaStatus.PUBLISHING_FINISHED
            "cancelled", "canceled", "cancelado", "abgebrochen", "annulé" ->
                MediaStatus.CANCELLED
            "hiatus", "on_hiatus", "pausa", "en pausa", "pause" ->
                MediaStatus.ON_HIATUS
            "upcoming", "proximamente", "próximamente", "bald", "à venir" ->
                MediaStatus.UPCOMING
            "unknown", "desconocido", "unbekannt", "inconnu" ->
                MediaStatus.UNKNOWN
            else -> null
        }
        if (normalized != null) return status == normalized
        val numeric = value.toIntOrNull()
        if (numeric != null) return status == numeric
        return localizedLabel.contains(value, ignoreCase = true) || englishLabel.contains(value, ignoreCase = true)
    }

    private fun compareNumber(actual: Int, op: String, value: String): Boolean =
        compareLong(actual.toLong(), op, value)

    private fun compareLong(actual: Long, op: String, value: String): Boolean {
        val target = value.toLongOrNull() ?: return false
        return when (op) {
            ":", "=" -> actual == target
            ">" -> actual > target
            "<" -> actual < target
            ">=" -> actual >= target
            "<=" -> actual <= target
            else -> false
        }
    }

    private fun compareTimestamp(timestampMs: Long, op: String, value: String): Boolean {
        if (timestampMs <= 0L) return false
        val isoDate = runCatching { java.time.LocalDate.parse(value) }.getOrNull()
        if (isoDate != null) {
            val actualDate = java.time.Instant.ofEpochMilli(timestampMs)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
            return when (op) {
                ":", "=" -> actualDate == isoDate
                ">" -> actualDate > isoDate
                "<" -> actualDate < isoDate
                ">=" -> actualDate >= isoDate
                "<=" -> actualDate <= isoDate
                else -> false
            }
        }
        return compareLong(timestampMs, op, value)
    }
}
