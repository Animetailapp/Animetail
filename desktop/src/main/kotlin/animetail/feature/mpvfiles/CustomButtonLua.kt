package animetail.feature.mpvfiles

/**
 * Pure JVM desktop port of Android's `CustomButtonLua`.
 * Validates Lua custom button action/startup snippets (balanced strings, comments, and block
 * keywords) before writing `custombuttons.lua` or executing them in libmpv.
 */
object CustomButtonLua {

    private val BLOCK_OPENERS = setOf("function", "if", "for", "while", "do", "repeat")

    fun actionError(source: String): String? = validateLuaSnippet(source)

    fun startupError(source: String): String? = validateLuaSnippet(source)

    private fun validateLuaSnippet(source: String): String? {
        if (source.isBlank()) return null
        val stack = ArrayDeque<String>()
        var i = 0
        var line = 1
        while (i < source.length) {
            val ch = source[i]
            when {
                ch == '\n' -> {
                    line++
                    i++
                }

                ch == '-' && source.getOrNull(i + 1) == '-' -> {
                    i += 2
                    if (source.startsWith("[[", i)) {
                        val end = source.indexOf("]]", i + 2)
                        if (end < 0) return "Line $line: unclosed long comment"
                        line += source.substring(i, end).count { it == '\n' }
                        i = end + 2
                    } else {
                        while (i < source.length && source[i] != '\n') i++
                    }
                }

                ch == '"' || ch == '\'' -> {
                    val quote = ch
                    i++
                    var closed = false
                    while (i < source.length) {
                        val c = source[i]
                        if (c == '\\') {
                            i += 2
                            continue
                        }
                        if (c == quote) {
                            i++
                            closed = true
                            break
                        }
                        if (c == '\n') return "Line $line: unclosed string literal"
                        i++
                    }
                    if (!closed) return "Line $line: unclosed string literal"
                }

                ch.isLetter() || ch == '_' -> {
                    val start = i
                    while (i < source.length && (source[i].isLetterOrDigit() || source[i] == '_')) i++
                    val word = source.substring(start, i)
                    when {
                        word == "do" && stack.lastOrNull() in setOf("for", "while") -> {
                            // `for ... do` / `while ... do` shares the same `end`
                        }

                        word in BLOCK_OPENERS -> stack.addLast(word)

                        word == "end" -> {
                            val top = stack.lastOrNull()
                            if (top == null || top == "repeat") {
                                return "Line $line: unexpected 'end'"
                            }
                            stack.removeLast()
                        }

                        word == "until" -> {
                            if (stack.lastOrNull() != "repeat") {
                                return "Line $line: unexpected 'until'"
                            }
                            stack.removeLast()
                        }
                    }
                }

                else -> i++
            }
        }
        val unclosed = stack.lastOrNull()
        return if (unclosed != null) {
            "Unclosed '$unclosed' block (missing ${if (unclosed == "repeat") "'until'" else "'end'"})"
        } else {
            null
        }
    }
}
