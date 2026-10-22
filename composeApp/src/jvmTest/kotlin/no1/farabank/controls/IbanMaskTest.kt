package no1.farabank.controls

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IbanMaskTest {
    private val digits = "820540102680020817909002"
    private val grouped = "IR8205-4010-2680-0208-1790-9002"

    @Test
    fun insertsHyphensWhileTyping() {
        val edit = IbanMask.apply("IR820", "IR8205", 6)

        assertEquals("IR8205-", edit.text)
        assertEquals(7, edit.cursor)
        assertEquals("5678-9012-3456-7890-1234", edit.remainder)
    }

    @Test
    fun showsTheUntypedTailAfterTheFirstCharacter() {
        val edit = IbanMask.apply("", "i", 1)

        assertEquals("I", edit.text)
        assertEquals("X1234-5678-9012-3456-7890-1234", edit.remainder)
        assertEquals("", IbanMask.apply(null, "", 0).remainder)
    }

    @Test
    fun formatsACompleteValueAndClearsTheTail() {
        val edit = IbanMask.apply(null, "ir$digits", digits.length + 2)

        assertEquals(grouped, edit.text)
        assertEquals("", edit.remainder)
        assertEquals(grouped.length, edit.cursor)
    }

    @Test
    fun convertsNonEnglishDigits() {
        listOf('\u06F0', '\u0660', '\u0966', '\uFF10').forEach { zero ->
            val edit = IbanMask.apply("", "IR" + local(zero), digits.length + 2)

            assertEquals(grouped, edit.text)
        }
    }

    @Test
    fun pastesAValidIbanInStandardGroups() {
        val pasted = "ir82 0540 1026 8002 0817 9090 02"

        val edit = IbanMask.apply("NO", "NO$pasted", pasted.length + 2)

        assertEquals(grouped, edit.text)
        assertEquals(grouped.length, edit.cursor)
    }

    @Test
    fun pastesALabeledIban() {
        val edit = IbanMask.apply("", "IBAN: IR82-0540-1026-8002-0817-9090-02", 42)

        assertEquals(grouped, edit.text)
    }

    @Test
    fun keepsAnInvalidPasteEditable() {
        val edit = IbanMask.apply("", "not-an-iban", 11)

        assertEquals("NO", edit.text)
        assertEquals(IbanMask.PATTERN.substring(2), edit.remainder)
        assertEquals("IR8254-01", IbanMask.apply("IR82O540", "IR82O5401", 9).text)
    }

    @Test
    fun ignoresADigitInTheCountryCodeAndALetterInTheNumber() {
        assertEquals("", IbanMask.apply("", "8", 1).text)
        assertEquals("IR", IbanMask.apply("IR", "IRA", 3).text)
    }

    @Test
    fun backspaceOnAHyphenDeletesThePrecedingDigit() {
        val edit = IbanMask.apply("IR8205-4010", "IR82054010", 6)

        assertEquals("IR8204-010", edit.text)
        assertEquals(5, edit.cursor)
    }

	@Test
	fun keepsTheCaretWhenADigitIsInsertedInTheMiddle() {
		val edit = IbanMask.apply("IR8205-40", "IR98205-40", 3)

		assertEquals("IR9820-540", edit.text)
		assertEquals(3, edit.cursor)
	}

	@Test
	fun leftArrowStopsBeforeAHyphen() {
		val text = "IR8205-"

		val before = IbanMask.apply(text, text, 6)
		val after = IbanMask.apply(text, text, 7)

		assertEquals(text, before.text)
		assertEquals(6, before.cursor)
		assertEquals(text, after.text)
		assertEquals(7, after.cursor)

		val longer = "IR8205-4010-2"
		assertEquals(6, IbanMask.apply(longer, longer, 6).cursor)
		assertEquals(11, IbanMask.apply(longer, longer, 11).cursor)
	}

    @Test
    fun dropsDigitsBeyondThePattern() {
        val edit = IbanMask.apply(grouped, grouped + "99", grouped.length + 2)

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
