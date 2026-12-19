package com.auradock.ben

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzyMatchTest {
    private fun find(query: String, vararg items: String) = FuzzyMatch.find(query, items.toList()) { it }

    @Test fun `case, punctuation and word order do not matter`() {
        assertEquals(FuzzyMatch.Result.One("Buy milk"), find("MILK, buy!", "Buy milk", "Call the bank"))
    }

    @Test fun `a part of a long title is enough when it is clear`() {
        assertEquals(FuzzyMatch.Result.One("Send the invoice to Priya"), find("invoice", "Send the invoice to Priya", "Stretch"))
    }

    @Test fun `one slip in a word still matches`() {
        assertEquals(FuzzyMatch.Result.One("Stretch"), find("strech", "Stretch", "Water plants"))
    }

    @Test fun `nothing close is none`() {
        assertEquals(FuzzyMatch.Result.None, find("dentist", "Stretch", "Water plants"))
        assertEquals(FuzzyMatch.Result.None, find("", "Stretch"))
    }

    @Test fun `two equally good matches are asked about, at most three`() {
        val r = find("call", "Call Mum", "Call Dad", "Call the bank", "Call school")
        assertTrue(r is FuzzyMatch.Result.Many)
        assertTrue((r as FuzzyMatch.Result.Many<String>).items.size <= FuzzyMatch.MAX_CHOICES)
    }

    @Test fun `an exact title wins over longer ones that contain it`() {
        assertEquals(FuzzyMatch.Result.One("Call Mum"), find("call mum", "Call Mum", "Call Mum about Sunday"))
    }

    @Test fun `template names are found from how they are said`() {
        val names = listOf("Bold", "Digital", "Analog", "Solar", "Classic", "Focus", "World", "Split")
        assertEquals(FuzzyMatch.Result.One("Analog"), FuzzyMatch.find("analogue", names) { it })
        assertEquals(FuzzyMatch.Result.One("Solar"), FuzzyMatch.find("the solar one", names) { it })
    }
}
