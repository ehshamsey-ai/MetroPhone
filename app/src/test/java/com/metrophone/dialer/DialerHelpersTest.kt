package com.metrophone.dialer

import com.metrophone.dialer.data.DialerRepository
import com.metrophone.dialer.data.SettingsStore
import com.metrophone.dialer.model.ContactItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DialerHelpersTest {

    @Test
    fun normalizePhoneKey_stripsSpacesAndDashes() {
        assertEquals("+201005550194", SettingsStore.normalizePhoneKey("+20 100-555 (0194)"))
        assertEquals("0123456789", SettingsStore.normalizePhoneKey("012 345 6789"))
    }

    @Test
    fun matchT9_matchesByNumberAndArabicAndLatinName() {
        val arabicContact = ContactItem(1, "عمر الشريف", "+20 100 555 0194", null)
        val englishContact = ContactItem(2, "Omar Sharif", "+20 102 555 0142", null)

        assertTrue(DialerRepository.matchT9("0194", arabicContact))
        assertTrue(DialerRepository.matchT9("عمر", arabicContact))
        assertTrue(DialerRepository.matchT9("674", arabicContact)) // ع(6) م(7) ر(4)
        assertTrue(DialerRepository.matchT9("6627", englishContact)) // o(6) m(6) a(2) r(7)
        assertFalse(DialerRepository.matchT9("9999", englishContact))
    }
}
