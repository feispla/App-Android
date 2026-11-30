package com.vants.app.domain

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Validadores puros JVM para autenticación multifactor TOTP (solo app autenticadora, sin SMS).
 */
object VantsTotpValidator {
    private val SIX_DIGITS = Regex("^\\d{6}$")

    fun sanitizeTotpCode(raw: String): String =
        raw.filter { it.isDigit() }.take(6)

    fun isValidTotpCode(code: String): Boolean =
        SIX_DIGITS.matches(code.trim())

    fun sanitizeFactorLabel(raw: String): String =
        raw.trim().take(40).ifBlank { "App autenticadora" }

    fun formatSecretForDisplay(secret: String): String {
        val clean = secret.replace(" ", "").uppercase()
        return clean.chunked(4).joinToString(" ")
    }

    /**
     * Garantiza que la URI QR sea estrictamente un esquema local `otpauth://totp/...`
     * y nunca una URL HTTP/HTTPS externa que filtre el secreto Base32.
     */
    fun isSafeLocalOtpAuthUri(uri: String): Boolean {
        val trimmed = uri.trim()
        return trimmed.startsWith("otpauth://totp/", ignoreCase = true) &&
            trimmed.contains("secret=", ignoreCase = true) &&
            !trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
    }
}

/**
 * Generador 100 % local de matrices QR usando ZXing Core (sin llamadas de red).
 */
object LocalQrGenerator {
    fun generateMatrix(content: String, size: Int = 256): Array<BooleanArray> {
        require(content.isNotBlank()) { "El contenido del QR no puede estar vacío." }
        require(size in 64..1024) { "El tamaño del QR debe estar entre 64 y 1024." }
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        return Array(bitMatrix.height) { y ->
            BooleanArray(bitMatrix.width) { x -> bitMatrix.get(x, y) }
        }
    }
}
