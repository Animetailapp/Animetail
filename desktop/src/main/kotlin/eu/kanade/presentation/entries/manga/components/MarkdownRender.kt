package eu.kanade.presentation.entries.manga.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow

private val HTML_IMG_REGEX = Regex("""<img[^>]*>""", RegexOption.IGNORE_CASE)
private val MD_IMG_REGEX = Regex("""!\[[^\]]*]\([^)]*\)""")
private val MD_LINK_REGEX = Regex("""\[([^\]]+)]\(([^)]+)\)""")

fun stripEmbeddedDescriptionImages(raw: String): String = raw
    .replace(HTML_IMG_REGEX, "")
    .replace(MD_IMG_REGEX, "")
    .replace(MD_LINK_REGEX, "$1")
    .trim()

@Composable
fun MarkdownRender(
    content: String,
    maxLines: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = content,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
