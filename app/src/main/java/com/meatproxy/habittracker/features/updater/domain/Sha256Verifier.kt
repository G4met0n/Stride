package com.meatproxy.habittracker.features.updater.domain

import java.io.File
import java.security.MessageDigest

/**
 * Pure-Kotlin SHA-256 checksum parser (`SHA256SUMS.txt`) and streaming file verifier.
 */
object Sha256Verifier {
    private val LINE_REGEX = Regex("""^\s*([0-9a-fA-F]{64})\s+\*?(.+?)\s*$""")

    /**
     * Extracts the expected lowercase 64-char SHA-256 hex digest for [targetFileName] from `SHA256SUMS.txt`.
     */
    fun parseExpectedHash(checksumsContent: String, targetFileName: String): String? {
        for (line in checksumsContent.lineSequence()) {
            val match = LINE_REGEX.matchEntire(line) ?: continue
            val hash = match.groupValues[1].lowercase()
            val fileName = match.groupValues[2].trim().substringAfterLast('/')
            if (fileName.equals(targetFileName, ignoreCase = true)) {
                return hash
            }
        }
        return null
    }

    /**
     * Computes the lowercase hex SHA-256 digest of [file] using an 8 KB streaming buffer.
     */
    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8 * 1024)
            var bytesRead = input.read(buffer)
            while (bytesRead >= 0) {
                if (bytesRead > 0) {
                    digest.update(buffer, 0, bytesRead)
                }
                bytesRead = input.read(buffer)
            }
        }
        return digest.digest().joinToString(separator = "") { "%02x".format(it) }
    }

    fun verifyFile(file: File, expectedHexHash: String): Boolean {
        if (!file.exists() || !file.isFile) return false
        val expected = expectedHexHash.trim().lowercase()
        if (expected.length != 64) return false
        return computeSha256(file).equals(expected, ignoreCase = true)
    }
}
