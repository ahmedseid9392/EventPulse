package com.org.debrebirhan.eventpulse

import com.org.debrebirhan.eventpulse.ui.calculatePasswordStrength
import org.junit.Assert.assertEquals
import org.junit.Test

class PasswordStrengthEmptyTest {

    @Test
    fun calculatePasswordStrength_emptyPassword_returnsZeroAndEmptyLabel() {
        val result = calculatePasswordStrength("")
        assertEquals(0, result.score)
        assertEquals("", result.label)
    }
}
