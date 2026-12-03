package com.noteflow.app.features.notes

import com.noteflow.app.features.notes.domain.NoteLinkExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteLinkExtractorTest {

    @Test
    fun extractsSingleLink() {
        assertEquals(listOf("مشروع أمانة"), NoteLinkExtractor.extract("شوف [[مشروع أمانة]] بكرة"))
    }

    @Test
    fun extractsMultipleLinksInOrder() {
        val content = "[[أ]] وبعدين [[ب]] وفي الآخر [[ج]]"
        assertEquals(listOf("أ", "ب", "ج"), NoteLinkExtractor.extract(content))
    }

    @Test
    fun removesDuplicatesKeepingFirstOrder() {
        val content = "[[أ]] [[ب]] [[أ]]"
        assertEquals(listOf("أ", "ب"), NoteLinkExtractor.extract(content))
    }

    @Test
    fun trimsAndCollapsesWhitespace() {
        assertEquals(listOf("مشروع أمانة"), NoteLinkExtractor.extract("[[   مشروع    أمانة  ]]"))
    }

    @Test
    fun takesTargetBeforeAlias() {
        assertEquals(listOf("مشروع أمانة"), NoteLinkExtractor.extract("[[مشروع أمانة|المشروع]]"))
    }

    @Test
    fun ignoresEmptyBracketsAndUnwrapsNestedOnes() {
        assertEquals(emptyList<String>(), NoteLinkExtractor.extract("[[]] [ ]"))
        assertEquals(listOf("مشروع"), NoteLinkExtractor.extract("[[[مشروع]]]"))
    }

    @Test
    fun ignoresLinksInsideCodeBlocks() {
        val content = "نص عادي\n```\n[[جوه الكود]]\n```\n[[بره الكود]]"
        assertEquals(listOf("بره الكود"), NoteLinkExtractor.extract(content))
    }

    @Test
    fun blankContentHasNoLinks() {
        assertEquals(emptyList<String>(), NoteLinkExtractor.extract("   \n  "))
    }

    @Test
    fun referencesMatchesExactTitleIgnoringCaseAndSpacing() {
        val content = "راجع [[Buy Milk]] النهاردة"
        assertTrue(NoteLinkExtractor.references(content, "buy milk"))
        assertTrue(NoteLinkExtractor.references(content, "  Buy   Milk "))
        assertFalse(NoteLinkExtractor.references(content, "Buy"))
        assertFalse(NoteLinkExtractor.references(content, ""))
    }
}
