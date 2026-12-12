package com.example.utils

/**
 * Cleans raw Markdown clutter (*, **, ###, ^, -, backticks) from AI responses so every answer
 * renders as clean, easy-to-read plain text. Optionally preserves fenced code blocks for Code Copilot.
 */
object AiTextFormatter {

    private val HEADING_REGEX = Regex("(?m)^[ \\t]*#{1,6}[ \\t]*")
    private val HORIZONTAL_RULE_REGEX = Regex("(?m)^[ \\t]*([-*_]){3,}[ \\t]*$")
    private val BLOCKQUOTE_REGEX = Regex("(?m)^[ \\t]*>[ \\t]?")
    private val BULLET_LINE_REGEX = Regex("(?m)^[ \\t]*[\\*\\-\\+][ \\t]+")
    private val FENCE_LINE_REGEX = Regex("(?m)^[ \\t]*```[a-zA-Z0-9_+#.-]*[ \\t]*$")
    private val ITALIC_UNDERSCORE_REGEX = Regex("(?<!\\w)_([^_\\n]+)_(?!\\w)")
    private val MULTI_NEWLINES_REGEX = Regex("\\n{3,}")

    fun cleanResponse(raw: String, preserveCodeBlocks: Boolean = false): String {
        if (raw.isEmpty()) return raw
        val normalized = raw.replace("\r\n", "\n").replace("\r", "\n")

        if (!preserveCodeBlocks) {
            return cleanProse(normalized)
        }

        val sb = StringBuilder()
        var idx = 0
        var inCodeBlock = false
        while (idx < normalized.length) {
            val fenceIdx = normalized.indexOf("```", idx)
            if (fenceIdx == -1) {
                val tail = normalized.substring(idx)
                sb.append(if (inCodeBlock) tail else cleanProse(tail))
                break
            }
            val chunk = normalized.substring(idx, fenceIdx)
            if (inCodeBlock) {
                sb.append(chunk)
                sb.append("\n")
                inCodeBlock = false
                idx = fenceIdx + 3
            } else {
                sb.append(cleanProse(chunk))
                // Skip optional language tag on opening ``` line
                val lineEnd = normalized.indexOf('\n', fenceIdx + 3)
                if (lineEnd == -1) {
                    idx = normalized.length
                } else {
                    val langTag = normalized.substring(fenceIdx + 3, lineEnd).trim()
                    if (langTag.isNotEmpty()) {
                        sb.append("\n[").append(langTag.uppercase()).append("]\n")
                    } else {
                        sb.append("\n")
                    }
                    inCodeBlock = true
                    idx = lineEnd + 1
                }
            }
        }
        return MULTI_NEWLINES_REGEX.replace(sb.toString(), "\n\n").trimStart()
    }

    private fun cleanProse(input: String): String {
        var text = input
        text = FENCE_LINE_REGEX.replace(text, "")
        text = HORIZONTAL_RULE_REGEX.replace(text, "")
        text = HEADING_REGEX.replace(text, "")
        text = BLOCKQUOTE_REGEX.replace(text, "")
        text = BULLET_LINE_REGEX.replace(text, "• ")
        text = text.replace("**", "")
            .replace("__", "")
            .replace("~~", "")
            .replace("*", "")
            .replace("^", "")
            .replace("`", "")
        text = ITALIC_UNDERSCORE_REGEX.replace(text, "$1")
        text = MULTI_NEWLINES_REGEX.replace(text, "\n\n")
        return text
    }
}
