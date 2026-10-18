package no1.farabank.di

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import no1.farabank.commons.PayamakPatternLinePosition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ColumnAdapterTest {
    @Test
    fun instantAdapterRoundTripsEpochMilliseconds() {
        val instant = Instant.fromEpochMilliseconds(1_720_000_000_000)

        assertEquals(1_720_000_000_000, InstantColumnAdapter.encode(instant))
        assertEquals(instant, InstantColumnAdapter.decode(1_720_000_000_000))
    }

    @Test
    fun bigDecimalAdapterRoundTripsDecimalText() {
        val amount = BigDecimal.parseString("-12.50")

        assertEquals(amount, BigDecimalColumnAdapter.decode(BigDecimalColumnAdapter.encode(amount)))
    }

    @Test
    fun payamakPositionAdapterStoresLineAndPosition() {
        val position = PayamakPatternLinePosition(line = 4, position = 9)

        assertEquals("4,9", PayamakPatternLinePositionColumnAdapter.encode(position))
        assertEquals(position, PayamakPatternLinePositionColumnAdapter.decode("4,9"))
    }
}
