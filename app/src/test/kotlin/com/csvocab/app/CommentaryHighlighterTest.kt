package com.csvocab.app

import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.VocabWord
import com.csvocab.app.ui.components.findWordMatches
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentaryHighlighterTest {

    private fun word(base: String, forms: List<String> = emptyList()) = VocabWord(
        word = base,
        forms = forms,
        phonetic = "/test/",
        level = CetLevel.CET6,
        pos = "v.",
        meaning = "测试",
        memoryTip = "记忆法",
    )

    @Test
    fun `matches base and inflected forms case-insensitively with word boundaries`() {
        val achieve = word("achieve", listOf("achieved", "achieving"))
        val claim = word("claim", listOf("claiming"))
        val text = "Cloud9 ACHIEVED greatness while reclaiming and claiming victory!"

        val matches = findWordMatches(text, listOf(achieve, claim))
        assertEquals(2, matches.size)
        assertEquals("ACHIEVED", text.substring(matches[0].start, matches[0].end))
        assertEquals("achieve", matches[0].word.word)
        // "reclaiming" must NOT match "claiming" due to \b word boundary
        assertEquals("claiming", text.substring(matches[1].start, matches[1].end))
        assertEquals("claim", matches[1].word.word)
    }

    @Test
    fun `prefers longest non-overlapping match when forms collide`() {
        val shortWord = word("shot")
        val longPhrase = word("shot clock")
        val text = "He beats the shot clock at B site."

        val matches = findWordMatches(text, listOf(shortWord, longPhrase))
        assertEquals(1, matches.size)
        assertEquals("shot clock", text.substring(matches[0].start, matches[0].end))
    }

    @Test
    fun `empty inputs return empty match list`() {
        assertTrue(findWordMatches("", listOf(word("insane"))).isEmpty())
        assertTrue(findWordMatches("going insane", emptyList()).isEmpty())
    }
}
