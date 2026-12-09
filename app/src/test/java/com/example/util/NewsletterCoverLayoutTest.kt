package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewsletterCoverLayoutTest {

    @Test
    fun `short date within 20 chars stays on line 2`() {
        val layout = NewsletterDownloader.buildCoverTitleLayout("HOT PROPERTY 22 - 28 JUNI 2026")

        assertEquals("HOT PROPERTY", layout.line1)
        assertEquals("22 - 28 JUNI 2026", layout.line2)
        assertEquals("", layout.line3)
        assertEquals(1370f, layout.line1Y)
        assertEquals(1510f, layout.line2Y)
        assertNull(layout.line3Y)
        assertEquals(1650f, layout.subtitleY)
        assertTrue(layout.subtitleY - layout.line2Y!! >= 140f)
    }

    @Test
    fun `exact 20 char date stays on line 2`() {
        val layout = NewsletterDownloader.buildCoverTitleLayout("HOT PROPERTY 1 - 7 SEPTEMBER 2026")

        assertEquals("HOT PROPERTY", layout.line1)
        assertEquals("1 - 7 SEPTEMBER 2026", layout.line2)
        assertEquals(20, layout.line2.length)
        assertEquals("", layout.line3)
        assertNull(layout.line3Y)
        assertEquals(1650f, layout.subtitleY)
    }

    @Test
    fun `same month date over 20 chars wraps to line 3 and clears subtitle`() {
        val layout = NewsletterDownloader.buildCoverTitleLayout("HOT PROPERTY 15 - 21 SEPTEMBER 2026")

        assertEquals("HOT PROPERTY", layout.line1)
        assertEquals("15 - 21 SEPTEMBER", layout.line2)
        assertEquals("2026", layout.line3)
        assertTrue(layout.line2.length <= 20)
        assertEquals(1340f, layout.line1Y)
        assertEquals(1470f, layout.line2Y)
        assertEquals(1600f, layout.line3Y)
        assertEquals(1740f, layout.subtitleY)
        assertTrue(layout.line2Y!! - layout.line1Y >= 120f)
        assertTrue(layout.line3Y!! - layout.line2Y!! >= 120f)
        assertTrue(layout.subtitleY - layout.line3Y!! >= 140f)
    }

    @Test
    fun `cross month date over 20 chars wraps cleanly after dash without orphaning day`() {
        val layout = NewsletterDownloader.buildCoverTitleLayout("HOT PROPERTY 28 SEPTEMBER - 4 OKTOBER 2026")

        assertEquals("HOT PROPERTY", layout.line1)
        assertEquals("28 SEPTEMBER -", layout.line2)
        assertEquals("4 OKTOBER 2026", layout.line3)
        assertTrue(layout.line2.length <= 20)
        assertNotNull(layout.line3Y)
        assertEquals(1740f, layout.subtitleY)
        assertTrue(layout.subtitleY - layout.line3Y!! >= 140f)
    }

    @Test
    fun `cross month 21 char date wraps cleanly to line 3`() {
        val layout = NewsletterDownloader.buildCoverTitleLayout("HOT PROPERTY 27 APRIL - 3 MEI 2026")

        assertEquals("HOT PROPERTY", layout.line1)
        assertEquals("27 APRIL - 3 MEI", layout.line2)
        assertEquals("2026", layout.line3)
        assertTrue(layout.line2.length <= 20)
        assertEquals(1600f, layout.line3Y)
        assertEquals(1740f, layout.subtitleY)
    }

    @Test
    fun `long date without spaces hard wraps at 20 chars`() {
        val (line2, line3) = NewsletterDownloader.splitCoverDateLines("28SEPTEMBER2026OKTOBER")

        assertEquals(20, line2.length)
        assertEquals("28SEPTEMBER2026OKTOB", line2)
        assertEquals("ER", line3)
    }

    @Test
    fun `title without date uses single line layout`() {
        val layout = NewsletterDownloader.buildCoverTitleLayout("HOT PROPERTY")

        assertEquals("HOT PROPERTY", layout.line1)
        assertEquals("", layout.line2)
        assertEquals("", layout.line3)
        assertEquals(1450f, layout.line1Y)
        assertNull(layout.line2Y)
        assertNull(layout.line3Y)
        assertEquals(1650f, layout.subtitleY)
    }

    @Test
    fun `duplicate trailing year is cleaned before wrapping`() {
        val layout = NewsletterDownloader.buildCoverTitleLayout("HOT PROPERTY 22 - 28 JUNI 2026 2026")

        assertEquals("HOT PROPERTY", layout.line1)
        assertEquals("22 - 28 JUNI 2026", layout.line2)
        assertEquals("", layout.line3)
    }
}
