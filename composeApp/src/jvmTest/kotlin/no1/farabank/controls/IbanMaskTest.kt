package no1.farabank.controls

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IbanMaskTest {
    private val digits = "820540102680020817909002"
    private val grouped = "IR8205-4010-2680-0208-1790-9002"

    @Test
    fun `when an IBAN is typed, then hyphens are inserted`() {
        // Arrange
        val previous = "IR820"
        val typed = "IR8205"

        // Act
        val edit = IbanMask.apply(previous, typed, 6)

        // Assert
        assertEquals("IR8205-", edit.text)
        assertEquals(7, edit.cursor)
        assertEquals("0000-0000-0000-0000-0000", edit.remainder)
    }

    @Test
    fun `when the first character is typed, then the untyped tail is shown`() {
        // Arrange
        val typed = "i"

        // Act
        val edit = IbanMask.apply("", typed, 1)

        // Assert
        assertEquals("I", edit.text)
        assertEquals("X0000-0000-0000-0000-0000-0000", edit.remainder)
        // Act
        val cleared = IbanMask.apply(null, "", 0)

        // Assert
        assertEquals("", cleared.remainder)
    }

    @Test
    fun `when a complete IBAN is entered, then it is formatted and the tail is cleared`() {
        // Arrange
        val typed = "ir$digits"

        // Act
        val edit = IbanMask.apply(null, typed, digits.length + 2)

        // Assert
        assertEquals(grouped, edit.text)
        assertEquals("", edit.remainder)
        assertEquals(grouped.length, edit.cursor)
    }

    @Test
    fun `when non-English digits are entered, then they are converted`() {
        listOf('\u06F0', '\u0660', '\u0966', '\uFF10').forEach { zero ->
            // Arrange
            val typed = "IR" + local(zero)

            // Act
            val edit = IbanMask.apply("", typed, digits.length + 2)

            // Assert
            assertEquals(grouped, edit.text)
        }
    }

    @Test
    fun `when a valid IBAN is pasted, then it is grouped`() {
        // Arrange
        val pasted = "ir82 0540 1026 8002 0817 9090 02"

        // Act
        val edit = IbanMask.apply("NO", "NO$pasted", pasted.length + 2)

        // Assert
        assertEquals(grouped, edit.text)
        assertEquals(grouped.length, edit.cursor)
    }

    @Test
    fun `when a labeled IBAN is pasted, then it is formatted`() {
        // Arrange
        val pasted = "IBAN: IR82-0540-1026-8002-0817-9090-02"

        // Act
        val edit = IbanMask.apply("", pasted, 42)

        // Assert
        assertEquals(grouped, edit.text)
    }

    @Test
    fun `when an invalid IBAN is pasted, then it stays editable`() {
        // Arrange
        val pasted = "not-an-iban"

        // Act
        val edit = IbanMask.apply("", pasted, 11)

        // Assert
        assertEquals("NO", edit.text)
        assertEquals(IbanMask.PATTERN.substring(2), edit.remainder)
        // Act
        val letterInNumber = IbanMask.apply("IR82O540", "IR82O5401", 9)

        // Assert
        assertEquals("IR8254-01", letterInNumber.text)
    }

    @Test
    fun `when a digit is typed in the country code or a letter in the number, then it is ignored`() {
        // Arrange
        // Act
        // Assert
        assertEquals("", IbanMask.apply("", "8", 1).text)
        assertEquals("IR", IbanMask.apply("IR", "IRA", 3).text)
    }

    @Test
    fun `when backspace is pressed on a hyphen, then the preceding digit is deleted`() {
        // Arrange
        val previous = "IR8205-4010"
        val typed = "IR82054010"

        // Act
        val edit = IbanMask.apply(previous, typed, 6)

        // Assert
        assertEquals("IR8204-010", edit.text)
        assertEquals(5, edit.cursor)
    }

	@Test
	fun `when a digit is inserted in the middle, then the caret stays there`() {
		// Arrange
		val previous = "IR8205-40"
		val typed = "IR98205-40"

		// Act
		val edit = IbanMask.apply(previous, typed, 3)

		// Assert
		assertEquals("IR9820-540", edit.text)
		assertEquals(3, edit.cursor)
	}

	@Test
	fun `when the caret moves left onto a hyphen, then it stops before the hyphen`() {
		// Arrange
		val text = "IR8205-"

		// Act
		val before = IbanMask.apply(text, text, 6)
		val after = IbanMask.apply(text, text, 7)

		// Assert
		assertEquals(text, before.text)
		assertEquals(6, before.cursor)
		assertEquals(text, after.text)
		assertEquals(7, after.cursor)

		// Arrange
		val longer = "IR8205-4010-2"

		// Act
		val atHyphen = IbanMask.apply(longer, longer, 6)
		val atLaterHyphen = IbanMask.apply(longer, longer, 11)

		// Assert
		assertEquals(6, atHyphen.cursor)
		assertEquals(11, atLaterHyphen.cursor)
	}

    @Test
    fun `when more digits are entered than the pattern allows, then the extra digits are dropped`() {
        // Arrange
        val typed = grouped + "99"

        // Act
        val edit = IbanMask.apply(grouped, typed, grouped.length + 2)

        // Assert
        assertEquals(grouped, edit.text)
        assertTrue(edit.remainder.isEmpty())
    }

    private fun local(zero: Char): String {
        return buildString(digits.length) {
            for (character in digits) {
                append(zero + (character - '0'))
            }
        }
    }
}
