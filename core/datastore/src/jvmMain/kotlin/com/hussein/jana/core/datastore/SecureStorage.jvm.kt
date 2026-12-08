package com.hussein.jana.core.datastore

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.security.SecureRandom
import java.util.Base64
import java.util.prefs.Preferences
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Desktop/JVM SecureStorage backed by [java.util.prefs.Preferences] with AES-256-GCM encryption.
 *
 * Each value is stored in the `jana/secure` preferences node as Base64(12-byte IV + ciphertext).
 * The 256-bit key is generated once with [SecureRandom] and kept Base64-encoded in
 * `~/.jana/secure.key` (owner read/write only where POSIX permissions are supported).
 *
 * **Limit:** the key lives on the same disk as the encrypted values, so this protects against
 * casual inspection of the OS preferences store (Windows registry / macOS plist / Linux XML),
 * not against an attacker with access to the user's home directory. A DPAPI (Windows) /
 * Keychain Services (macOS) backed key would be required for stronger guarantees.
 */
private val node: Preferences = Preferences.userRoot().node("jana/secure")

private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val KEY_SIZE_BYTES = 32
private const val IV_SIZE_BYTES = 12
private const val TAG_SIZE_BITS = 128

private val secureRandom = SecureRandom()

private val secretKey: SecretKey by lazy { loadOrCreateKey() }

private fun loadOrCreateKey(): SecretKey {
    val keyFile = File(System.getProperty("user.home"), ".jana/secure.key")
    if (keyFile.exists()) {
        val bytes = runCatching { Base64.getDecoder().decode(keyFile.readText().trim()) }.getOrNull()
        if (bytes != null && bytes.size == KEY_SIZE_BYTES) return SecretKeySpec(bytes, "AES")
    }
    val bytes = ByteArray(KEY_SIZE_BYTES).also(secureRandom::nextBytes)
    keyFile.parentFile?.mkdirs()
    keyFile.writeText(Base64.getEncoder().encodeToString(bytes))
    try {
        Files.setPosixFilePermissions(keyFile.toPath(), PosixFilePermissions.fromString("rw-------"))
    } catch (_: UnsupportedOperationException) {
        // Non-POSIX file system (Windows): rely on the user profile's default ACLs.
    }
    return SecretKeySpec(bytes, "AES")
}

private fun encrypt(plain: String): String {
    val iv = ByteArray(IV_SIZE_BYTES).also(secureRandom::nextBytes)
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(TAG_SIZE_BITS, iv))
    val cipherText = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
    return Base64.getEncoder().encodeToString(iv + cipherText)
}

private fun decrypt(encoded: String): String? = runCatching {
    val bytes = Base64.getDecoder().decode(encoded)
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(
        Cipher.DECRYPT_MODE,
        secretKey,
        GCMParameterSpec(TAG_SIZE_BITS, bytes, 0, IV_SIZE_BYTES),
    )
    String(cipher.doFinal(bytes, IV_SIZE_BYTES, bytes.size - IV_SIZE_BYTES), Charsets.UTF_8)
}.getOrNull()

actual class SecureStorage actual constructor() {

    actual fun putString(key: String, value: String) {
        node.put(key, encrypt(value))
        node.flush()
    }

    actual fun getString(key: String): String? {
        val v = node.get(key, "")
        if (v.isEmpty()) return null
        return decrypt(v)
    }

    actual fun remove(key: String) {
        node.remove(key)
        node.flush()
    }

    actual fun clear() {
        node.clear()
        node.flush()
    }
}
