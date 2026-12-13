package com.csvocab.app.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import com.csvocab.app.data.VocabWord
import com.csvocab.app.ui.theme.Hud

data class WordMatch(
    val start: Int,
    val end: Int,
    val word: VocabWord,
)

/**
 * 纯 Kotlin 词汇匹配算法（支持词形变化、忽略大小写、全词边界、最长非重叠优先），
 * 抽离为顶层函数方便 JVM 单元测试。
 */
fun findWordMatches(text: String, words: List<VocabWord>): List<WordMatch> {
    if (text.isEmpty() || words.isEmpty()) return emptyList()
    val rawHits = mutableListOf<WordMatch>()
    words.forEach { vocab ->
        (listOf(vocab.word) + vocab.forms)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .forEach { form ->
                Regex("\\b${Regex.escape(form)}\\b", RegexOption.IGNORE_CASE)
                    .findAll(text)
                    .forEach { match ->
                        rawHits += WordMatch(
                            start = match.range.first,
                            end = match.range.last + 1,
                            word = vocab,
                        )
                    }
            }
    }

    val accepted = mutableListOf<WordMatch>()
    var cursor = 0
    rawHits
        .sortedWith(compareBy<WordMatch> { it.start }.thenByDescending { it.end - it.start })
        .forEach { hit ->
            if (hit.start >= cursor) {
                accepted += hit
                cursor = hit.end
            }
        }
    return accepted
}

/**
 * 将解说原句构建为带 LinkAnnotation.Clickable（Compose 现代替代 ClickableText）的 AnnotatedString，
 * 四六级核心词汇以琥珀橙 #DE9B35 高亮并支持点击弹出详情抽屉。
 */
fun buildCommentaryAnnotatedString(
    text: String,
    words: List<VocabWord>,
    onWordClick: (VocabWord) -> Unit,
): AnnotatedString {
    val matches = findWordMatches(text, words)
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = Hud.Amber,
            fontWeight = FontWeight.Bold,
            background = Hud.Amber.copy(alpha = 0.14f),
            textDecoration = TextDecoration.Underline,
        ),
        pressedStyle = SpanStyle(
            color = Hud.Bg,
            fontWeight = FontWeight.Bold,
            background = Hud.Amber,
        ),
    )

    return buildAnnotatedString {
        var cursor = 0
        matches.forEach { hit ->
            if (hit.start > cursor) {
                append(text.substring(cursor, hit.start))
            }
            withLink(
                LinkAnnotation.Clickable(
                    tag = hit.word.word,
                    styles = linkStyles,
                    linkInteractionListener = { onWordClick(hit.word) },
                )
            ) {
                append(text.substring(hit.start, hit.end))
            }
            cursor = hit.end
        }
        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
}
