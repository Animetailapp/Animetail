package com.animetail.desktop.i18n

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.InputStream
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

internal data class ParsedMokoResources(
    val strings: Map<String, String> = emptyMap(),
    val plurals: Map<String, Map<String, String>> = emptyMap(),
)

internal object MokoXmlParser {

    fun parseStrings(input: InputStream): Map<String, String> {
        val doc = newDocumentBuilder().parse(input)
        val nodes = doc.getElementsByTagName("string")
        val result = LinkedHashMap<String, String>(nodes.length)
        for (i in 0 until nodes.length) {
            val elem = nodes.item(i) as? Element ?: continue
            val name = elem.getAttribute("name")
            if (name.isBlank()) continue
            result[name] = unescapeAndroidXml(extractTextContent(elem))
        }
        return result
    }

    fun parsePlurals(input: InputStream): Map<String, Map<String, String>> {
        val doc = newDocumentBuilder().parse(input)
        val pluralNodes = doc.getElementsByTagName("plurals")
        val result = LinkedHashMap<String, Map<String, String>>(pluralNodes.length)
        for (i in 0 until pluralNodes.length) {
            val pluralElem = pluralNodes.item(i) as? Element ?: continue
            val name = pluralElem.getAttribute("name")
            if (name.isBlank()) continue
            val items = LinkedHashMap<String, String>()
            val itemNodes = pluralElem.getElementsByTagName("item")
            for (j in 0 until itemNodes.length) {
                val itemElem = itemNodes.item(j) as? Element ?: continue
                val quantity = itemElem.getAttribute("quantity")
                if (quantity.isBlank()) continue
                items[quantity] = unescapeAndroidXml(extractTextContent(itemElem))
            }
            if (items.isNotEmpty()) {
                result[name] = items
            }
        }
        return result
    }

    private fun newDocumentBuilder() = DocumentBuilderFactory.newInstance().apply {
        runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        isExpandEntityReferences = false
        isNamespaceAware = false
    }.newDocumentBuilder()

    private fun extractTextContent(element: Element): String {
        val sb = StringBuilder()
        val children = element.childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            when (node.nodeType) {
                Node.TEXT_NODE, Node.CDATA_SECTION_NODE -> sb.append(node.nodeValue.orEmpty())
                Node.ELEMENT_NODE -> sb.append(node.textContent.orEmpty())
            }
        }
        return sb.toString()
    }

    internal fun unescapeAndroidXml(raw: String): String {
        if (raw.isEmpty()) return ""
        val trimmed = raw.trim()
        val unwrapped = if (trimmed.length >= 2 && trimmed.startsWith('"') && trimmed.endsWith('"')) {
            trimmed.substring(1, trimmed.length - 1)
        } else {
            // Collapse multi-line indentation whitespace just like Android AAPT2
            trimmed.replace(WHITESPACE_NEWLINE_REGEX, " ")
        }
        if ('\\' !in unwrapped) return unwrapped

        val out = StringBuilder(unwrapped.length)
        var i = 0
        while (i < unwrapped.length) {
            val c = unwrapped[i]
            if (c == '\\' && i + 1 < unwrapped.length) {
                when (val next = unwrapped[i + 1]) {
                    'n' -> {
                        out.append('\n')
                        i += 2
                    }

                    't' -> {
                        out.append('\t')
                        i += 2
                    }

                    'r' -> {
                        out.append('\r')
                        i += 2
                    }

                    '\'' -> {
                        out.append('\'')
                        i += 2
                    }

                    '"' -> {
                        out.append('"')
                        i += 2
                    }

                    '\\' -> {
                        out.append('\\')
                        i += 2
                    }

                    'u' -> {
                        if (i + 5 < unwrapped.length) {
                            val hex = unwrapped.substring(i + 2, i + 6)
                            val codePoint = hex.toIntOrNull(16)
                            if (codePoint != null) {
                                out.append(codePoint.toChar())
                                i += 6
                            } else {
                                out.append(next)
                                i += 2
                            }
                        } else {
                            out.append(next)
                            i += 2
                        }
                    }

                    else -> {
                        out.append(next)
                        i += 2
                    }
                }
            } else {
                out.append(c)
                i += 1
            }
        }
        return out.toString()
    }

    private val WHITESPACE_NEWLINE_REGEX = Regex("\\s*\\r?\\n\\s*")
}
