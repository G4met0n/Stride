package com.meatproxy.habittracker.features.security

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure-Kotlin salted SHA-256 PIN hasher (never stored in backups).
 */
object PinHasher {
    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$pin".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verify(pin: String, salt: String, expectedHash: String): Boolean {
        if (salt.isBlank() || expectedHash.isBlank()) return false
        val actual = hashPin(pin, salt)
        return MessageDigest.isEqual(actual.toByteArray(Charsets.UTF_8), expectedHash.toByteArray(Charsets.UTF_8))
    }
}

data class AppLockConfig(
    val lockEnabled: Boolean = false,
    val biometricEnabled: Boolean = true,
    val secureRecentsEnabled: Boolean = false,
    val hasPin: Boolean = false,
)

@Singleton
class AppLockManager @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences("stride_app_lock_prefs", Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(readConfig())
    val config: StateFlow<AppLockConfig> = _config.asStateFlow()

    private val _isLocked = MutableStateFlow(_config.value.lockEnabled && _config.value.hasPin)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private fun readConfig(): AppLockConfig {
        val hasPin = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()
        return AppLockConfig(
            lockEnabled = prefs.getBoolean(KEY_LOCK_ENABLED, false) && hasPin,
            biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true),
            secureRecentsEnabled = prefs.getBoolean(KEY_SECURE_RECENTS, false),
            hasPin = hasPin,
        )
    }

    fun setPinAndEnableLock(pin: String): Boolean {
        if (pin.length !in 4..8 || !pin.all { it.isDigit() }) return false
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .putBoolean(KEY_LOCK_ENABLED, true)
            .apply()
        _config.value = readConfig()
        _isLocked.value = false
        return true
    }

    fun disableLock() {
        prefs.edit()
            .putBoolean(KEY_LOCK_ENABLED, false)
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .apply()
        _config.value = readConfig()
        _isLocked.value = false
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
        _config.value = readConfig()
    }

    fun setSecureRecentsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SECURE_RECENTS, enabled).apply()
        _config.value = readConfig()
    }

    fun verifyPinAndUnlock(pin: String): Boolean {
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val hash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val ok = PinHasher.verify(pin, salt, hash)
        if (ok) _isLocked.value = false
        return ok
    }

    fun unlockWithBiometric() {
        _isLocked.value = false
    }

    fun lockIfEnabled() {
        if (_config.value.lockEnabled && _config.value.hasPin) {
            _isLocked.value = true
        }
    }

    companion object {
        private const val KEY_LOCK_ENABLED = "lock_enabled"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_SECURE_RECENTS = "secure_recents"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
    }
}
