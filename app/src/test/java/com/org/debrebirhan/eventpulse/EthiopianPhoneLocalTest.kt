package com.org.debrebirhan.eventpulse

import com.org.debrebirhan.eventpulse.ui.isValidEthiopianPhone
import org.junit.Assert.assertTrue
import org.junit.Test

class EthiopianPhoneLocalTest {

    @Test
    fun isValidEthiopianPhone_validLocalNumber_returnsTrue() {
        assertTrue(isValidEthiopianPhone("0911234567"))
    }
}
