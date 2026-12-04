package pk.farmapp

import org.junit.Assert.assertEquals
import org.junit.Test
import pk.farmapp.data.Crop
import pk.farmapp.data.CropEntry
import pk.farmapp.data.Tubewell
import pk.farmapp.data.pkr

/**
 * Plain JUnit4 tests — no Android framework calls, so they run on the JVM.
 * Covers pkr() lakh grouping (Minor 7), profit split math and tubewell
 * bill math (the money logic the whole app relies on).
 */
class ModelsTest {

    @Test
    fun pkr_lakhGrouping() {
        assertEquals("Rs 0", pkr(0))
        assertEquals("Rs 500", pkr(500))
        assertEquals("Rs 999", pkr(999))
        assertEquals("Rs 1,000", pkr(1000))
        assertEquals("Rs 12,500", pkr(12500))
        assertEquals("Rs 1,25,000", pkr(125000))
        assertEquals("Rs 12,34,567", pkr(1234567))
        assertEquals("Rs 1,00,00,000", pkr(10000000))
        assertEquals("Rs -1,25,000", pkr(-125000))
    }

    @Test
    fun profitSplit_matchesReferenceScreenshot() {
        // Screenshot 02 numbers: khad 2400 + pani 1200 + kharcha 5600 = 9200,
        // bikri 34200 -> profit 25000, partner Ahmed Khan 50% -> 12500 each.
        val tomato = Crop(
            partnerPct = 50,
            entries = listOf(
                CropEntry(kind = "KHAD", amount = 2400),
                CropEntry(kind = "PANI", amount = 1200),
                CropEntry(kind = "KHARCHA", amount = 5600),
                CropEntry(kind = "BIKRI", amount = 34200)
            )
        )
        assertEquals(9200L, tomato.kharcha)
        assertEquals(34200L, tomato.bikri)
        assertEquals(25000L, tomato.profit)
        assertEquals(12500L, tomato.partnerShare)
        assertEquals(12500L, tomato.myShare)
    }

    @Test
    fun profitSplit_noPartner() {
        val crop = Crop(
            partnerPct = 0,
            entries = listOf(
                CropEntry(kind = "KHARCHA", amount = 1000),
                CropEntry(kind = "BIKRI", amount = 5000)
            )
        )
        assertEquals(4000L, crop.profit)
        assertEquals(0L, crop.partnerShare)
        assertEquals(4000L, crop.myShare)
    }

    @Test
    fun profitSplit_sharesLoss() {
        val crop = Crop(
            partnerPct = 25,
            entries = listOf(
                CropEntry(kind = "KHARCHA", amount = 1000),
                CropEntry(kind = "BIKRI", amount = 600)
            )
        )
        assertEquals(-400L, crop.profit)
        assertEquals(-100L, crop.partnerShare)
        assertEquals(-300L, crop.myShare)
    }

    @Test
    fun tubewellBill_math() {
        // 10:00 -> 13:30 = 3.5 hours at Rs 1000/hour = Rs 3500.
        val t = Tubewell(
            ratePerHour = 1000,
            startDate = "2026-12-04", startTime = "10:00",
            endDate = "2026-12-04", endTime = "13:30"
        )
        assertEquals(3.5, t.hours, 0.001)
        assertEquals(3500L, t.bill)
    }

    @Test
    fun tubewellBill_zeroHours() {
        val t = Tubewell(
            ratePerHour = 1000,
            startDate = "2026-12-04", startTime = "10:00",
            endDate = "2026-12-04", endTime = "10:00"
        )
        assertEquals(0.0, t.hours, 0.001)
        assertEquals(0L, t.bill)
    }
}
