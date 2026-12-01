package com.example

import com.example.data.remote.brevo.BrevoOtpManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrevoOtpTest {

    @Test
    fun `generate6DigitOtp produces 6 digit numeric code`() {
        val manager = BrevoOtpManager()
        val code = manager.generate6DigitOtp()
        assertEquals(6, code.length)
        assertTrue(code.all { it.isDigit() })
    }

    @Test
    fun `verifyOtp returns failure when no pending OTP was sent`() {
        val manager = BrevoOtpManager()
        val result = manager.verifyOtp("test@example.com", "123456")
        assertTrue(result.isFailure)
        assertFalse(manager.hasPendingOtp())
    }
}
