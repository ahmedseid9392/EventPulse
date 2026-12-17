package com.org.debrebirhan.eventpulse

import com.org.debrebirhan.eventpulse.ui.isValidEthiopianPhone
import org.junit.Assert.assertTrue
import org.junit.Test

class EthiopianPhoneInternationalTest {

    @Test
    fun isValidEthiopianPhone_validInternationalNumber_returnsTrue() {
        assertTrue(isValidEthiopianPhone("+251911234567"))
    }
}
