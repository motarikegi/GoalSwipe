package com.motarikegi.goalswipe.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class GlossaryTest {

    @Test
    fun terms_mapsLegacyWordsToNeutralWords() {
        assertEquals("生活領域フォーカス", Glossary.terms["週間コンパス"])
        assertEquals("生活領域フォーカス", Glossary.terms["コンパス"])
        assertEquals("今週のフォーカス", Glossary.terms["週テーマ"])
    }

    @Test
    fun terms_returnsNullForUnknownWord() {
        assertNull("未定義語は置換不要のため null を返す", Glossary.terms["未知の用語"])
    }

    @Test
    fun terms_doesNotContainBlankKey() {
        assertFalse("空文字キーは用語集に含めない", Glossary.terms.containsKey(""))
    }
}
