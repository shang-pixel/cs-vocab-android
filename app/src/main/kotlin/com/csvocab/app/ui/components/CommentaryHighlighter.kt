package com.csvocab.app.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import com.csvocab.app.data.VocabWord
import com.csvocab.app.ui.theme.Hud

data class WordMatch(
    val start: Int,
    val end: Int,
    val word: VocabWord,
)

/**
 * 纯 Kotlin 词汇匹配算法（支持词形变化、忽略大小写、全词边界、最长非重叠优先）。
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
 * 将解说原句构建为带 LinkAnnotation.Clickable 的 AnnotatedString，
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

/**
 * 听解说填空模式（Cloze Test）专用文本构建器：
 * - 未作答时，将目标词替换为醒目的琥珀橙战术挖空槽 `[ ______ ]`
 * - 作答后，自动填回原句中的准确词形并按对错标绿/标橙高亮
 */
fun buildClozeAnnotatedString(
    commentary: String,
    targetWord: VocabWord,
    answered: Boolean,
    isCorrect: Boolean,
): AnnotatedString {
    val matches = findWordMatches(commentary, listOf(targetWord))
    if (matches.isEmpty()) {
        return AnnotatedString(commentary)
    }
    return buildAnnotatedString {
        var cursor = 0
        matches.forEach { hit ->
            if (hit.start > cursor) {
                append(commentary.substring(cursor, hit.start))
            }
            if (!answered) {
                withStyle(
                    SpanStyle(
                        color = Hud.Amber,
                        fontWeight = FontWeight.ExtraBold,
                        background = Hud.Amber.copy(alpha = 0.20f),
                    )
                ) {
                    append(" [ ________ ] ")
                }
            } else {
                val fillColor = if (isCorrect) Hud.SuccessGreen else Hud.Amber
                withStyle(
                    SpanStyle(
                        color = fillColor,
                        fontWeight = FontWeight.ExtraBold,
                        background = fillColor.copy(alpha = 0.20f),
                        textDecoration = TextDecoration.Underline,
                    )
                ) {
                    append(commentary.substring(hit.start, hit.end))
                }
            }
            cursor = hit.end
        }
        if (cursor < commentary.length) {
            append(commentary.substring(cursor))
        }
    }
}

/** 闪卡背面：纯高亮标注当前单词的解说原句 */
fun buildSingleWordHighlight(
    commentary: String,
    targetWord: VocabWord,
): AnnotatedString = buildClozeAnnotatedString(
    commentary = commentary,
    targetWord = targetWord,
    answered = true,
    isCorrect = false,
)
