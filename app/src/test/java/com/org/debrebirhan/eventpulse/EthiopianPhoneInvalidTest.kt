package com.org.debrebirhan.eventpulse

import com.org.debrebirhan.eventpulse.ui.isValidEthiopianPhone
import org.junit.Assert.assertFalse
import org.junit.Test

class EthiopianPhoneInvalidTest {

    @Test
    fun isValidEthiopianPhone_invalidShortNumber_returnsFalse() {
        assertFalse(isValidEthiopianPhone("1234567"))
    }
}
