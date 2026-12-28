package com.martin.fitness.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Lightweight Markdown -> AnnotatedString renderer for GitHub Release notes:
 * - Renders `##` / `###` lines as bold subheadings
 * - Renders `- ` / `* ` lines as clean bullet points (`• `)
 * - Renders `**text**` as bold
 * - Strips inline `` `backticks` `` and simplifies `[label](url)` links to `label`
 */
fun formatReleaseNotesMarkdown(
    markdown: String,
    headingColor: Color = Color.Unspecified,
    codeColor: Color = Color.Unspecified
): AnnotatedString {
    val lines = markdown.replace("\r\n", "\n").lines()
    return buildAnnotatedString {
        var pendingBlankLine = false
        var hasContent = false

        lines.forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                if (hasContent) pendingBlankLine = true
                return@forEach
            }

            if (hasContent) {
                append("\n")
                if (pendingBlankLine) {
                    append("\n")
                }
            }
            pendingBlankLine = false
            hasContent = true

            when {
                trimmed.startsWith("### ") -> {
                    val headingText = stripInlineMarkdownLinks(trimmed.removePrefix("### ").trim())
                    val style = SpanStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = headingColor
                    )
                    pushStyle(style)
                    appendInlineMarkdown(headingText, codeColor)
                    pop()
                }
                trimmed.startsWith("## ") -> {
                    val headingText = stripInlineMarkdownLinks(trimmed.removePrefix("## ").trim())
                    val style = SpanStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = headingColor
                    )
                    pushStyle(style)
                    appendInlineMarkdown(headingText, codeColor)
                    pop()
                }
                trimmed.startsWith("# ") -> {
                    val headingText = stripInlineMarkdownLinks(trimmed.removePrefix("# ").trim())
                    val style = SpanStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = headingColor
                    )
                    pushStyle(style)
                    appendInlineMarkdown(headingText, codeColor)
                    pop()
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    val bulletBody = stripInlineMarkdownLinks(trimmed.drop(2).trim())
                    append("•  ")
                    appendInlineMarkdown(bulletBody, codeColor)
                }
                else -> {
                    val body = stripInlineMarkdownLinks(trimmed)
                    appendInlineMarkdown(body, codeColor)
                }
            }
        }
    }
}

private val MarkdownLinkRegex = Regex("""\[([^\]]+)]\([^)]+\)""")

private fun stripInlineMarkdownLinks(text: String): String =
    MarkdownLinkRegex.replace(text) { it.groupValues[1] }

private fun AnnotatedString.Builder.appendInlineMarkdown(
    text: String,
    codeColor: Color
) {
    var i = 0
    val n = text.length
    while (i < n) {
        if (i + 1 < n && text[i] == '*' && text[i + 1] == '*') {
            val closeIdx = text.indexOf("**", startIndex = i + 2)
            if (closeIdx != -1) {
                val boldContent = text.substring(i + 2, closeIdx)
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                appendInlineMarkdown(boldContent, codeColor)
                pop()
                i = closeIdx + 2
                continue
            }
        }
        if (text[i] == '`') {
            val closeIdx = text.indexOf('`', startIndex = i + 1)
            if (closeIdx != -1) {
                val codeContent = text.substring(i + 1, closeIdx)
                pushStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Medium,
                        color = codeColor
                    )
                )
                append(codeContent)
                pop()
                i = closeIdx + 1
                continue
            }
        }
        append(text[i])
        i++
    }
}
