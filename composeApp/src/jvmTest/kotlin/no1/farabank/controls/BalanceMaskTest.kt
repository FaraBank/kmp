package no1.farabank.controls

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BalanceMaskTest {
    @Test
    fun groupsDigitsWhileTyping() {
        assertEquals(BalanceEdit("1", 1), BalanceMask.apply("", "1", 1))
        assertEquals(BalanceEdit("12", 2), BalanceMask.apply("1", "12", 2))
        assertEquals(BalanceEdit("123", 3), BalanceMask.apply("12", "123", 3))
        assertEquals(BalanceEdit("1,234", 5), BalanceMask.apply("123", "1234", 4))
        assertEquals(BalanceEdit("12,345,678", 10), BalanceMask.apply("", "12345678", 8))
    }

    @Test
    fun keepsADecimalAndDropsExtraFractionDigits() {
        assertEquals(BalanceEdit("1,234.", 6), BalanceMask.apply("1,234", "1,234.", 6))
        assertEquals(BalanceEdit("1,234.5", 7), BalanceMask.apply("1,234.", "1,234.5", 7))
        assertEquals(BalanceEdit("1,234.56", 8), BalanceMask.apply("1,234.5", "1,234.56", 8))
        assertEquals(BalanceEdit("1,234.56", 8), BalanceMask.apply("1,234.56", "1,234.569", 9))
        assertEquals(BalanceEdit("0.5", 3), BalanceMask.apply("", ".5", 2))
        assertEquals(BalanceEdit("12.5", 4), BalanceMask.apply("", "12/5", 4))
    }

    @Test
    fun convertsNonEnglishDigits() {
        listOf('\u06F0', '\u0660', '\u0966', '\uFF10').forEach { zero ->
            val edit = BalanceMask.apply("", local("1234.5", zero), 6)

            assertEquals("1,234.5", edit.text)
        }
        assertEquals("1,234.56", BalanceMask.apply("", "۱٬۲۳۴٫۵۶", 8).text)
    }

    @Test
    fun dropsLeadingZeros() {
        assertEquals("12", BalanceMask.apply("", "00012", 5).text)
        assertEquals("0.50", BalanceMask.apply("", "0.50", 4).text)
        assertEquals("0.5", BalanceMask.apply("", "00.5", 4).text)
    }

    @Test
    fun backspaceOnACommaDeletesThePrecedingDigit() {
        val edit = BalanceMask.apply("1,234", "1234", 1)

        assertEquals("234", edit.text)
        assertEquals(0, edit.cursor)
    }

    @Test
    fun keepsTheCaretWhenADigitIsInsertedInTheMiddle() {
        val edit = BalanceMask.apply("1,234", "19,234", 2)

        assertEquals("19,234", edit.text)
        assertEquals(3, edit.cursor)
    }

    @Test
    fun movingTheCaretLeavesTheTextAlone() {
        val text = "1,234.50"

        assertEquals(BalanceEdit(text, 2), BalanceMask.apply(text, text, 2))
        assertEquals(BalanceEdit(text, 5), BalanceMask.apply(text, text, 5))
    }

    @Test
    fun parseReadsTheGroupedAmount() {
        assertEquals(BigDecimal.parseString("1234.5"), BalanceMask.parse("1,234.5"))
        assertEquals(BigDecimal.parseString("0"), BalanceMask.parse("0."))
        assertNull(BalanceMask.parse(""))
    }

    private fun local(english: String, zero: Char): String {
        return buildString(english.length) {
            for (character in english) {
                append(if (character in '0'..'9') zero + (character - '0') else character)
            }
        }
    }
}
