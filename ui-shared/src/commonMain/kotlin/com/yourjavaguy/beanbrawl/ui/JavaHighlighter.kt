package com.yourjavaguy.beanbrawl.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private val KEYWORDS = setOf(
    "abstract", "boolean", "break", "byte", "case", "catch", "char", "class", "continue", "default", "do", "double",
    "else", "enum", "extends", "final", "finally", "float", "for", "if", "implements", "import", "instanceof", "int",
    "interface", "long", "new", "null", "package", "private", "protected", "public", "record", "return", "sealed",
    "permits", "short", "static", "super", "switch", "synchronized", "this", "throw", "throws", "true", "false",
    "try", "var", "void", "volatile", "while", "yield",
)

private val TOKENS = Regex(
    """(//[^\n]*|/\*[\s\S]*?(?:\*/|$))|("(?:\\.|[^"\\\n])*"?|'(?:\\.|[^'\\\n])*'?)|(@[A-Za-z_]\w*)|(\b\d[\d_]*(?:\.\d+)?[dDfFlL]?\b)|([A-Za-z_]\w*)""",
)

/** Renders Java source with token classes for the stylesheet: keywords, strings, annotations, comments. */
@Composable
fun JavaCode(source: String) {
    var position = 0
    for (match in TOKENS.findAll(source)) {
        if (match.range.first > position) {
            Text(source.substring(position, match.range.first))
        }
        val (comment, string, annotation, number, word) = match.destructured
        val tokenClass = when {
            comment.isNotEmpty() -> "cm"
            string.isNotEmpty() -> "st"
            annotation.isNotEmpty() -> "an"
            number.isNotEmpty() -> "nu"
            word in KEYWORDS -> "kw"
            word.firstOrNull()?.isUpperCase() == true -> "ty"
            else -> null
        }
        if (tokenClass == null) {
            Text(match.value)
        } else {
            Span(attrs = { classes(tokenClass) }) { Text(match.value) }
        }
        position = match.range.last + 1
    }
    if (position < source.length) {
        Text(source.substring(position))
    }
}

/** A refactor reply split into its code block and the sentence after it, tolerant of a block still streaming. */
data class Reply(val code: String?, val prose: String)

fun splitReply(text: String): Reply {
    val open = text.indexOf("```")
    if (open < 0) {
        return Reply(null, text.trim())
    }
    val codeStart = text.indexOf('\n', open).let { if (it < 0) text.length else it + 1 }
    val close = text.indexOf("```", codeStart)
    if (close < 0) {
        return Reply(text.substring(codeStart), text.substring(0, open).trim())
    }
    val prose = (text.substring(0, open) + " " + text.substring(close + 3)).trim()
    return Reply(text.substring(codeStart, close).trimEnd(), prose)
}
