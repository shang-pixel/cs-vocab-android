package com.csvocab.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import com.csvocab.app.data.HighlightScene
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
 * 将名场面词汇按是否直接出现在原声解说逐字稿中分为两组：
 * - first：解说原声中逐字出现的词（在解说正文中直接高亮）
 * - second：该名场面衍生的「战场情报词卡」（地图报点 / 战队名，不强行塞入原声以保持 100% 原声忠实）
 */
fun partitionSceneWords(scene: HighlightScene): Pair<List<VocabWord>, List<VocabWord>> {
    val matchedKeys = findWordMatches(scene.commentary, scene.words)
        .map { it.word.word.lowercase() }
        .toSet()
    return scene.words.partition { it.word.lowercase() in matchedKeys }
}

/**
 * 为听解说填空（Cloze Test）解析最佳语境句：
 * - 若目标词出现在真实原声解说逐字稿中，直接使用 scene.commentary（返回 isFromCommentary = true）
 * - 若目标词为战场情报扩展词（地图报点 / 战队名），回退至 word.example（返回 isFromCommentary = false）
 */
fun resolveClozeContext(scene: HighlightScene, targetWord: VocabWord): Pair<String, Boolean> {
    if (findWordMatches(scene.commentary, listOf(targetWord)).isNotEmpty()) {
        return scene.commentary to true
    }
    if (targetWord.example.isNotBlank() && findWordMatches(targetWord.example, listOf(targetWord)).isNotEmpty()) {
        return targetWord.example to false
    }
    return scene.commentary to true
}

/**
 * 从较长的官方解说逐字稿中提取包含目标词的精准上下文句（通常 1–2 句，<= 170 字符），
 * 确保在听解说填空（Cloze）与 3D 闪卡背面一屏完整呈现，无需反复滚动寻找选项与按钮。
 */
fun extractFocusedContext(fullText: String, targetWord: VocabWord, maxChars: Int = 175): String {
    val trimmed = fullText.trim()
    if (trimmed.length <= maxChars) return trimmed
    val matches = findWordMatches(trimmed, listOf(targetWord))
    if (matches.isEmpty()) return trimmed

    val sentences = Regex("(?<=[.!?])\\s+").split(trimmed).filter { it.isNotBlank() }
    if (sentences.size <= 1) return trimmed

    val targetIdx = sentences.indexOfFirst { findWordMatches(it, listOf(targetWord)).isNotEmpty() }
    if (targetIdx < 0) return trimmed

    val focus = sentences[targetIdx]
    if (focus.length >= 75) return focus

    // 目标句较短时顺带拼上一句相邻原话，保持解说节奏感
    val next = sentences.getOrNull(targetIdx + 1)
    if (next != null && focus.length + next.length + 1 <= maxChars) {
        return "$focus $next"
    }
    val prev = sentences.getOrNull(targetIdx - 1)
    if (prev != null && prev.length + focus.length + 1 <= maxChars) {
        return "$prev $focus"
    }
    return focus
}

/**
 * 将解说原句构建为带 LinkAnnotation.Clickable 的 AnnotatedString：
 * 采用 Liquid Glass 温润琥珀光晕高亮（去除生硬下划线），点击弹出详情抽屉。
 */
fun buildCommentaryAnnotatedString(
    text: String,
    words: List<VocabWord>,
    onWordClick: (VocabWord) -> Unit,
): AnnotatedString {
    val matches = findWordMatches(text, words)
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = Hud.AmberBright,
            fontWeight = FontWeight.SemiBold,
            background = Hud.Amber.copy(alpha = 0.16f),
        ),
        pressedStyle = SpanStyle(
            color = Color(0xFF140F06),
            fontWeight = FontWeight.Bold,
            background = Hud.AmberBright,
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
 * - 未作答时，将目标词替换为温润发光的琥珀挖空槽 `[ ________ ]`
 * - 作答后，自动填回原句中的准确词形并按对错标翠绿/琥珀高亮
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
                        color = Hud.AmberBright,
                        fontWeight = FontWeight.Bold,
                        background = Hud.Amber.copy(alpha = 0.22f),
                    )
                ) {
                    append(" [ ________ ] ")
                }
            } else {
                val fillColor = if (isCorrect) Hud.SuccessGreen else Hud.AmberBright
                withStyle(
                    SpanStyle(
                        color = fillColor,
                        fontWeight = FontWeight.Bold,
                        background = fillColor.copy(alpha = 0.20f),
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

/** 闪卡背面：纯高亮标注当前单词的解说原句或战场情报例句 */
fun buildSingleWordHighlight(
    commentary: String,
    targetWord: VocabWord,
): AnnotatedString = buildClozeAnnotatedString(
    commentary = commentary,
    targetWord = targetWord,
    answered = true,
    isCorrect = false,
)
