package com.pim.wspolnemieszkanie.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InviteCodeTest {

    @Test
    fun shouldHaveCorrectLengthAndOnlyAllowedCharacters_whenGeneratingCode() {
        repeat(1000) {
            // when
            val code = generateInviteCode()

            // then
            assertEquals(INVITE_CODE_LENGTH, code.length)
            assertTrue(code, code.all { it in INVITE_CODE_ALPHABET })
        }
    }

    @Test
    fun shouldNotContainConfusingCharacters_whenDefiningAlphabet() {
        assertTrue(INVITE_CODE_ALPHABET.none { it in "01OI" })
    }

    @Test
    fun shouldTrimAndUppercase_whenNormalizingCode() {
        // when
        val normalized = normalizeInviteCode("  mchbdx ")

        // then
        assertEquals("MCHBDX", normalized)
    }

    @Test
    fun shouldBeValid_whenCodeIsGenerated() {
        // given
        val code = generateInviteCode()

        // when
        val valid = isValidInviteCode(code)

        // then
        assertTrue(valid)
    }

    @Test
    fun shouldBeInvalid_whenCodeHasWrongLengthOrCharacters() {
        assertFalse(isValidInviteCode(""))
        assertFalse(isValidInviteCode("ABC"))
        assertFalse(isValidInviteCode("ABCDEFG"))
        assertFalse(isValidInviteCode("ABC0EF"))
        assertFalse(isValidInviteCode("AB/DEF"))
        assertFalse(isValidInviteCode("https://example.com"))
    }
}
