package com.vants.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VantsTotpMfaTest {

    @Test
    fun sanitizeTotpCode_stripsSpacesAndNonDigitsAndCapsAtSix() {
        assertEquals("123456", VantsTotpValidator.sanitizeTotpCode("123 456"))
        assertEquals("654321", VantsTotpValidator.sanitizeTotpCode("65-43-21-99"))
        assertEquals("007", VantsTotpValidator.sanitizeTotpCode("a0b0c7"))
    }

    @Test
    fun isValidTotpCode_requiresExactSixDigits() {
        assertTrue(VantsTotpValidator.isValidTotpCode("004821"))
        assertFalse(VantsTotpValidator.isValidTotpCode("12345"))
        assertFalse(VantsTotpValidator.isValidTotpCode("1234567"))
        assertFalse(VantsTotpValidator.isValidTotpCode("12a456"))
    }

    @Test
    fun sanitizeFactorLabel_usesDefaultWhenBlankAndTruncates() {
        assertEquals("App autenticadora", VantsTotpValidator.sanitizeFactorLabel("   "))
        assertEquals("Google Auth", VantsTotpValidator.sanitizeFactorLabel("  Google Auth  "))
        assertEquals(40, VantsTotpValidator.sanitizeFactorLabel("X".repeat(60)).length)
    }

    @Test
    fun formatSecretForDisplay_groupsIntoFourCharBlocks() {
        assertEquals("JBSW Y3DP EHPK 3PXP", VantsTotpValidator.formatSecretForDisplay("jbswy3dpehpk3pxp"))
    }

    @Test
    fun isSafeLocalOtpAuthUri_acceptsOnlyOtpAuthTotpAndRejectsExternalUrls() {
        val valid = "otpauth://totp/VANTS:feiss@vants.cc?secret=JBSWY3DPEHPK3PXP&issuer=VANTS"
        assertTrue(VantsTotpValidator.isSafeLocalOtpAuthUri(valid))
        assertFalse(VantsTotpValidator.isSafeLocalOtpAuthUri("https://api.qrserver.com/v1/create-qr-code/?data=secret=ABC"))
        assertFalse(VantsTotpValidator.isSafeLocalOtpAuthUri("otpauth://totp/VANTS:user"))
    }

    @Test
    fun localQrGenerator_buildsNonEmptySquareMatrixLocally() {
        val uri = "otpauth://totp/VANTS:feiss@vants.cc?secret=JBSWY3DPEHPK3PXP&issuer=VANTS"
        val matrix = LocalQrGenerator.generateMatrix(uri, size = 128)
        assertEquals(128, matrix.size)
        assertEquals(128, matrix[0].size)
        val darkCount = matrix.sumOf { row -> row.count { it } }
        assertTrue("La matriz QR debe contener módulos oscuros y claros", darkCount in 100 until (128 * 128))
    }

    @Test(expected = IllegalArgumentException::class)
    fun localQrGenerator_rejectsBlankContent() {
        LocalQrGenerator.generateMatrix("   ")
    }
}
