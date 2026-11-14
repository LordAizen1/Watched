package com.mohdk.watched.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LanguageTest {

    @Test
    fun `common codes become readable names`() {
        assertEquals("English", languageName("en"))
        assertEquals("Hindi", languageName("hi"))
        assertEquals("Korean", languageName("ko"))
        assertEquals("Japanese", languageName("ja"))
    }

    @Test
    fun `codes are matched without regard to case or spaces`() {
        assertEquals("Hindi", languageName(" HI "))
    }

    @Test
    fun `TMDB's own non-ISO codes get a name`() {
        assertEquals("Cantonese", languageName("cn"))
        assertEquals("No dialogue", languageName("xx"))
    }

    @Test
    fun `blank or missing means unknown`() {
        assertNull(languageName(null))
        assertNull(languageName(""))
        assertNull(languageName("  "))
    }

    @Test
    fun `a code Java does not know falls back to the code itself`() {
        assertEquals("ZZZZ", languageName("zzzz"))
    }
}
