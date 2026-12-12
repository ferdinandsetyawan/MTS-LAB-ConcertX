package com.ferdi.concertx

import com.ferdi.concertx.util.FormatUtils
import com.ferdi.concertx.util.OtpSmsHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConcertXUnitTest {

    @Test
    fun formatDate_parsesIsoDate() {
        assertEquals("29 Oct 2026", FormatUtils.formatDate("2026-10-29"))
        assertEquals("04 Jul 2026", FormatUtils.formatDate("2026-07-04"))
        assertEquals("01 May 2026", FormatUtils.formatDate("2026-05-01"))
    }

    @Test
    fun formatRupiah_formatsPrice() {
        val formatted = FormatUtils.formatRupiah(1500000)
        assertTrue(formatted.startsWith("Rp "))
        assertTrue(formatted.contains("1.500.000") || formatted.contains("1,500,000"))
    }

    @Test
    fun generateOtpCode_returnsSixDigits() {
        repeat(50) {
            val otp = OtpSmsHelper.generateOtpCode()
            assertEquals(6, otp.length)
            assertTrue(otp.all { it.isDigit() })
            assertTrue(otp.toInt() in 100000..999999)
        }
    }
}
