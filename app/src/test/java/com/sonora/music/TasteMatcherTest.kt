package com.sonora.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TasteMatcherTest {
    @Test fun matchesOnlyExactUserTasteTags() {
        val result = matchMusicBrainzTags(listOf("dream pop", "indie"), "dream pop, indie rock", "", "")
        assertEquals(50, result.score)
        assertEquals(listOf("dream pop"), result.matchedTags)
    }

    @Test fun neverClaimsAudioAnalysis() {
        val result = matchMusicBrainzTags(listOf("ambient"), "", "ambient", "")
        assertTrue(result.explanation.contains("not audio analysis"))
    }

    @Test fun missingTagsDoNotCreateAMatch() {
        val result = matchMusicBrainzTags(emptyList(), "indie", "", "")
        assertEquals(0, result.score)
        assertTrue(result.explanation.contains("no community tags"))
    }

    @Test fun emptyPreferencesRemainExploratory() {
        val result = matchMusicBrainzTags(listOf("indie"), "", "", "")
        assertEquals(0, result.score)
        assertTrue(result.explanation.contains("exploratory"))
    }
}
