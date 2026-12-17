package com.org.debrebirhan.eventpulse

import com.org.debrebirhan.eventpulse.ui.calculatePasswordStrength
import org.junit.Assert.assertEquals
import org.junit.Test

class PasswordStrengthStrongTest {

    @Test
    fun calculatePasswordStrength_strongPassword_returnsStrongAndScoreFive() {
        val result = calculatePasswordStrength("P@ssword123")
        assertEquals("Strong", result.label)
        assertEquals(5, result.score)
    }
}
