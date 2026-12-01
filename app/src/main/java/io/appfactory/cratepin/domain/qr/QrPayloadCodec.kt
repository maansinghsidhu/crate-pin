package io.appfactory.cratepin.domain.qr

import java.util.Locale

sealed interface ParsedQrCode {
    data class CratePinBin(val binId: String, val rawPayload: String) : ParsedQrCode

    data class CratePinBreaker(val breakerId: String, val rawPayload: String) : ParsedQrCode

    data class ExternalSticker(val rawPayload: String) : ParsedQrCode
}

object QrPayloadCodec {
    private const val BIN_PREFIX = "cratepin://bin/"
    private const val BREAKER_PREFIX = "cratepin://breaker/"

    fun encodeBinPayload(binId: String): String = "$BIN_PREFIX${binId.trim()}"

    fun encodeBreakerPayload(breakerId: String): String = "$BREAKER_PREFIX${breakerId.trim()}"

    fun parse(raw: String): ParsedQrCode? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase(Locale.ROOT)
        return when {
            lower.startsWith(BIN_PREFIX) -> {
                val id = trimmed.substring(BIN_PREFIX.length).trim()
                if (id.isEmpty()) null else ParsedQrCode.CratePinBin(id, trimmed)
            }
            lower.startsWith(BREAKER_PREFIX) -> {
                val id = trimmed.substring(BREAKER_PREFIX.length).trim()
                if (id.isEmpty()) null else ParsedQrCode.CratePinBreaker(id, trimmed)
            }
            else -> ParsedQrCode.ExternalSticker(trimmed)
        }
    }

    fun suggestCodeTag(roomName: String, nextNumber: Int): String {
        val cleanLetters =
            roomName
                .uppercase(Locale.ROOT)
                .filter { it in 'A'..'Z' }
                .take(3)
                .ifEmpty { "BIN" }
        val num = nextNumber.coerceIn(1, 9999).toString().padStart(2, '0')
        return "BIN-$cleanLetters-$num"
    }
}
