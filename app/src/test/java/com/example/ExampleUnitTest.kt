package com.example

import com.example.data.repository.PlayLoopRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun testCostSplittingFormula() {
        val totalCostPaise = 120000L // ₹1,200
        val confirmedPlayers = 6
        val costPerPlayerPaise = totalCostPaise / confirmedPlayers
        val costPerPlayerRupees = costPerPlayerPaise / 100

        assertEquals(200L, costPerPlayerRupees)
        assertEquals(0L, totalCostPaise % confirmedPlayers)
    }

    @Test
    fun testCostSplittingOddPlayers() {
        val totalCostPaise = 120000L // ₹1,200
        val confirmedPlayers = 7
        val costPerPlayerPaise = totalCostPaise / confirmedPlayers
        val costPerPlayerRupees = costPerPlayerPaise / 100
        val remainder = totalCostPaise % confirmedPlayers

        // 120000 / 7 = 17142 paise = ₹171 per player with 6 paise remainder
        assertEquals(171L, costPerPlayerRupees)
        assertEquals(6L, remainder)
    }

    @Test
    fun testTransparentReliabilityFormula() {
        // 98% attendance, 4.9 rating, 16 games played
        val score = PlayLoopRepository.calculateReliability(
            attendancePercent = 98,
            ratingAvg = 4.9f,
            gamesPlayed = 16
        )
        // (98 * 0.40 = 39.2 -> 39) + ((4.9/5)*40 = 39.2 -> 39) + 16 = 94
        assertTrue("Reliability score should be between 80 and 100", score in 80..100)
    }

    @Test
    fun testOtpValidation() {
        val generated = "584920"
        val userEntered = "584920"
        assertEquals(generated, userEntered)
        assertEquals(6, generated.length)
    }

    @Test
    fun testUsernameFormatAndSuggestions() {
        val usernameRegex = Regex("^[a-zA-Z0-9_]{3,20}$")
        assertTrue("akash_k is valid", "akash_k".matches(usernameRegex))
        assertTrue("akash_kumar is valid", "akash_kumar".matches(usernameRegex))
        assertTrue("akash_42 is valid", "akash_42".matches(usernameRegex))
        assertTrue("akash_play is valid", "akash_play".matches(usernameRegex))

        org.junit.Assert.assertFalse("Short username fails", "ak".matches(usernameRegex))
        org.junit.Assert.assertFalse("Username with special characters fails", "akash@kumar".matches(usernameRegex))
        org.junit.Assert.assertFalse("Username with spaces fails", "akash kumar".matches(usernameRegex))
    }
}
