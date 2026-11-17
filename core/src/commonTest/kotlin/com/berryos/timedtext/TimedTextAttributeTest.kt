package com.berryos.timedtext

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimedTextAttributeTest {
    @Test
    fun looksUpByNamespaceAndLocalName() {
        val attributes = mapOf(
            TimedTextAttribute("style") to "s1",
            TimedTextAttribute("urn:test", "color") to "red",
        )

        assertEquals("s1", attributes["style"])
        assertEquals("s1", attributes[null, "style"])
        assertEquals("red", attributes["urn:test", "color"])
        assertNull(attributes["color"])
        assertNull(attributes["urn:other", "color"])
    }
}
