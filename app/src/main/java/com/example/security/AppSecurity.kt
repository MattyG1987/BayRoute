package com.example.security

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object SecurityValidators {
    const val MAX_XML_BYTES: Long = 10L * 1024L * 1024L
    const val MAX_IMAGE_BYTES: Long = 20L * 1024L * 1024L
    const val MAX_BLUETOOTH_PAYLOAD_BYTES: Int = 8 * 1024 * 1024
    const val MAX_SYNC_ITEMS: Int = 25_000
    const val PAIRING_PIN_LENGTH: Int = 6

    private val bluetoothMacRegex = Regex("""^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$""")
    private val sixDigitPinRegex = Regex("""^\d{6}$""")
    private val bearerRegex = Regex("""(?i)Bearer\s+[A-Za-z0-9._\-+/=]+""")
    private val apiKeyRegex = Regex("""AIza[0-9A-Za-z\-_]{20,}""")

    fun isValidBluetoothAddress(address: String): Boolean {
        return bluetoothMacRegex.matches(address.trim())
    }

    fun normalizePairingPin(raw: String): String {
        return raw.filter { it.isDigit() }.take(PAIRING_PIN_LENGTH)
    }

    fun isValidPairingPin(pin: String): Boolean {
        return sixDigitPinRegex.matches(pin.trim())
    }

    fun sanitizeTextField(raw: String, maxLen: Int = 240): String {
        val cleaned = buildString(raw.length.coerceAtMost(maxLen)) {
            for (ch in raw) {
                when {
                    ch == '\u0000' -> Unit
                    ch.code < 0x20 -> append(' ')
                    else -> append(ch)
                }
                if (length >= maxLen) break
            }
        }.trim()
        return neutralizeFormulaPrefix(cleaned)
    }

    fun neutralizeFormulaPrefix(raw: String): String {
        if (raw.isEmpty()) return raw
        val first = raw.first()
        return if (first == '=' || first == '@' || first == '\t' || first == '\r') {
            raw.dropWhile { it == '=' || it == '@' || it == '\t' || it == '\r' }.trimStart()
        } else {
            raw
        }
    }

    fun redactSensitive(message: String?): String {
        val base = message?.takeIf { it.isNotBlank() } ?: return "Sync failed"
        return base
            .replace(bearerRegex, "Bearer [REDACTED]")
            .replace(apiKeyRegex, "[REDACTED_KEY]")
            .take(220)
    }
}

object BluetoothSyncCrypto {
    private val secureRandom = SecureRandom()
    private const val DOMAIN_TAG = "BayRoute-BT-Sync-v1"
    private const val HEX_CHARS = "0123456789abcdef"

    fun generateSixDigitPin(): String {
        val value = secureRandom.nextInt(1_000_000)
        return value.toString().padStart(SecurityValidators.PAIRING_PIN_LENGTH, '0')
    }

    fun generateNonceHex(byteLength: Int = 16): String {
        val bytes = ByteArray(byteLength.coerceIn(16, 64))
        secureRandom.nextBytes(bytes)
        return bytesToHex(bytes)
    }

    fun deriveSessionKey(pin: String, hostNonceHex: String, clientNonceHex: String): ByteArray {
        require(SecurityValidators.isValidPairingPin(pin)) { "6-digit pairing PIN required" }
        require(hostNonceHex.length >= 16 && clientNonceHex.length >= 16) { "Invalid handshake nonce" }
        val material = "$DOMAIN_TAG|$pin|$hostNonceHex|$clientNonceHex".toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.getInstance("SHA-256").digest(material)
    }

    fun computeHmacHex(sessionKey: ByteArray, data: ByteArray): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(sessionKey, "HmacSHA256"))
        return bytesToHex(mac.doFinal(data))
    }

    fun computeHmacHex(sessionKey: ByteArray, text: String): String {
        return computeHmacHex(sessionKey, text.toByteArray(StandardCharsets.UTF_8))
    }

    fun verifyHmacHex(sessionKey: ByteArray, data: ByteArray, expectedHex: String): Boolean {
        if (expectedHex.length != 64) return false
        val actualBytes = hexToBytesOrNull(computeHmacHex(sessionKey, data)) ?: return false
        val expectedBytes = hexToBytesOrNull(expectedHex.lowercase()) ?: return false
        return MessageDigest.isEqual(actualBytes, expectedBytes)
    }

    fun verifyHmacHex(sessionKey: ByteArray, text: String, expectedHex: String): Boolean {
        return verifyHmacHex(sessionKey, text.toByteArray(StandardCharsets.UTF_8), expectedHex)
    }

    fun sha256Hex(data: ByteArray): String {
        return bytesToHex(MessageDigest.getInstance("SHA-256").digest(data))
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = HEX_CHARS[v ushr 4]
            out[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(out)
    }

    private fun hexToBytesOrNull(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            val hi = hex[i * 2].digitToIntOrNull(16) ?: return null
            val lo = hex[i * 2 + 1].digitToIntOrNull(16) ?: return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }
}
