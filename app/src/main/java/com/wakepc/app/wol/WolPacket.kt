package com.wakepc.app.wol

/**
 * Pure Kotlin Wake-on-LAN Magic Packet builder and MAC / SecureON validation utilities.
 *
 * Magic Packet format (AMD / IEEE 802.3):
 * - 6 bytes of 0xFF (synchronization stream)
 * - 16 repetitions of the target 6-byte MAC address (96 bytes)
 * - Optional 4-byte or 6-byte SecureON password
 * Total size: 102 bytes (standard), 106 bytes (4-byte SecureON), or 108 bytes (6-byte SecureON).
 */
object WolPacket {

    const val STANDARD_PACKET_SIZE = 102
    const val MAC_BYTE_LENGTH = 6
    const val HEADER_FF_COUNT = 6
    const val MAC_REPETITIONS = 16

    private val HEX_CLEAN_REGEX = Regex("[^0-9A-Fa-f]")
    private val VALID_MAC_SEPARATORS = Regex("^[0-9A-Fa-f]{2}([:\\-.]?[0-9A-Fa-f]{2}){5}$")
    private val VALID_MAC_CISCO = Regex("^[0-9A-Fa-f]{4}\\.[0-9A-Fa-f]{4}\\.[0-9A-Fa-f]{4}$")

    /**
     * Parses a MAC address string (e.g. "AA:BB:CC:DD:EE:FF", "aa-bb-cc-dd-ee-ff",
     * "AABB.CCDD.EEFF", or "AABBCCDDEEFF") into 6 raw bytes.
     *
     * @throws IllegalArgumentException if the MAC address format is invalid.
     */
    fun parseMacAddress(input: String): ByteArray {
        val trimmed = input.trim()
        require(trimmed.isNotEmpty()) { "MAC address cannot be empty" }
        require(VALID_MAC_SEPARATORS.matches(trimmed) || VALID_MAC_CISCO.matches(trimmed)) {
            "Invalid MAC address format. Expected 12 hex digits (e.g. AA:BB:CC:DD:EE:FF)"
        }
        val hex = trimmed.replace(HEX_CLEAN_REGEX, "")
        require(hex.length == MAC_BYTE_LENGTH * 2) {
            "MAC address must contain exactly 12 hex characters"
        }
        return ByteArray(MAC_BYTE_LENGTH) { index ->
            hex.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }

    fun isValidMacAddress(input: String): Boolean {
        return runCatching { parseMacAddress(input) }.isSuccess
    }

    /**
     * Normalizes a valid MAC address into uppercase colon-separated form: AA:BB:CC:DD:EE:FF.
     */
    fun normalizeMacAddress(input: String): String {
        val bytes = parseMacAddress(input)
        return bytes.joinToString(":") { byte -> "%02X".format(byte.toInt() and 0xFF) }
    }

    /**
     * Formats partial user input as they type into uppercase colon-separated pairs
     * (up to 12 hex characters -> "AA:BB:CC:DD:EE:FF").
     */
    fun formatMacInput(raw: String): String {
        val hex = raw.replace(HEX_CLEAN_REGEX, "").uppercase().take(12)
        if (hex.isEmpty()) return ""
        return hex.chunked(2).joinToString(":")
    }

    /**
     * Parses an optional SecureON password (empty, 4 bytes / 8 hex chars, or 6 bytes / 12 hex chars).
     */
    fun parseSecureOnPassword(input: String): ByteArray {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ByteArray(0)
        val hex = trimmed.replace(HEX_CLEAN_REGEX, "")
        require(hex.length == 8 || hex.length == 12) {
            "SecureON password must be 4 or 6 bytes in hex (e.g. 11:22:33:44 or 11:22:33:44:55:66)"
        }
        // Ensure no stray invalid characters besides common separators
        val allowedOnly = trimmed.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '-' || it == '.' || it == ' ' }
        require(allowedOnly) { "SecureON password contains invalid characters" }
        return ByteArray(hex.length / 2) { index ->
            hex.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }

    fun isValidSecureOnPassword(input: String): Boolean {
        return runCatching { parseSecureOnPassword(input) }.isSuccess
    }

    /**
     * Builds the raw Magic Packet byte array for the given [macAddress] and optional [secureOnPassword].
     */
    fun buildMagicPacket(macAddress: String, secureOnPassword: String = ""): ByteArray {
        val macBytes = parseMacAddress(macAddress)
        val passwordBytes = parseSecureOnPassword(secureOnPassword)
        val packet = ByteArray(STANDARD_PACKET_SIZE + passwordBytes.size)

        // 6 bytes of 0xFF
        for (i in 0 until HEADER_FF_COUNT) {
            packet[i] = 0xFF.toByte()
        }

        // 16 repetitions of the 6-byte MAC address
        var offset = HEADER_FF_COUNT
        repeat(MAC_REPETITIONS) {
            System.arraycopy(macBytes, 0, packet, offset, MAC_BYTE_LENGTH)
            offset += MAC_BYTE_LENGTH
        }

        // Optional SecureON password
        if (passwordBytes.isNotEmpty()) {
            System.arraycopy(passwordBytes, 0, packet, offset, passwordBytes.size)
        }

        return packet
    }

    fun isValidPort(port: Int): Boolean = port in 1..65535

    /**
     * Computes an IPv4 directed broadcast address from an IPv4 address string and prefix length (0..32).
     * Example: ("192.168.1.42", 24) -> "192.168.1.255"
     */
    fun computeIpv4Broadcast(ipv4: String, prefixLength: Int): String? {
        if (prefixLength !in 0..32) return null
        val octets = ipv4.split(".")
        if (octets.size != 4) return null
        val parsed = octets.map { it.toIntOrNull() ?: return null }
        if (parsed.any { it !in 0..255 }) return null

        val ipInt = (parsed[0] shl 24) or (parsed[1] shl 16) or (parsed[2] shl 8) or parsed[3]
        val mask = if (prefixLength == 0) 0 else (-1 shl (32 - prefixLength))
        val broadcastInt = ipInt or mask.inv()
        return listOf(
            (broadcastInt ushr 24) and 0xFF,
            (broadcastInt ushr 16) and 0xFF,
            (broadcastInt ushr 8) and 0xFF,
            broadcastInt and 0xFF
        ).joinToString(".")
    }

    /**
     * Checks whether an IPv4 address string belongs to RFC 1918 / RFC 6598 / Link-Local private ranges.
     */
    fun isPrivateIpv4(ipv4: String): Boolean {
        val parts = ipv4.split(".").map { it.toIntOrNull() ?: return false }
        if (parts.size != 4 || parts.any { it !in 0..255 }) return false
        val a = parts[0]
        val b = parts[1]
        return a == 10 ||
            (a == 172 && b in 16..31) ||
            (a == 192 && b == 168) ||
            (a == 100 && b in 64..127) || // CGNAT / Tailscale
            (a == 169 && b == 254)
    }
}
