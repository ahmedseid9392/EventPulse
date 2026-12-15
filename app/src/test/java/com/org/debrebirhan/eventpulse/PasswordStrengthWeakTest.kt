package com.org.debrebirhan.eventpulse

import com.org.debrebirhan.eventpulse.ui.calculatePasswordStrength
import org.junit.Assert.assertEquals
import org.junit.Test

class PasswordStrengthWeakTest {

    @Test
    fun calculatePasswordStrength_weakPassword_returnsWeak() {
        val result = calculatePasswordStrength("12345")
        assertEquals("Weak", result.label)
    }
}
