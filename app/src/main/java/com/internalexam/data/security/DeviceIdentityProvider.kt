package com.internalexam.data.security

import android.content.Context
import android.content.SharedPreferences
import com.internalexam.data.AppConstants
import java.util.UUID

/**
 * Generates and persists a stable per-installation device identifier encrypted via
 * Android Keystore (AES-256-GCM + AAD). Stored separately from user session prefs so
 * logging out does not alter the physical device identity.
 */
object DeviceIdentityProvider {

    private const val PREF_NAME = "device_identity_prefs"
    private const val KEY_DEVICE_ID = "encrypted_device_id"
    private const val AAD_DEVICE_ID = "device_identity:device_id"

    private var prefs: SharedPreferences? = null

    @Volatile
    private var cachedDeviceId: String? = null

    @Synchronized
    fun initialize(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        cachedDeviceId = null
        getOrCreateDeviceId()
    }

    @Synchronized
    fun initializeForTest(sharedPreferences: SharedPreferences) {
        prefs = sharedPreferences
        cachedDeviceId = null
    }

    @Synchronized
    fun getOrCreateDeviceId(): String {
        cachedDeviceId?.let { existing ->
            if (existing.length >= AppConstants.MIN_DEVICE_ID_LENGTH) {
                return existing
            }
        }

        val stored = prefs?.getString(KEY_DEVICE_ID, null)
        if (!stored.isNullOrBlank()) {
            val decrypted = runCatching {
                if (stored.startsWith(AppConstants.BASE64_ENC_PREFIX)) {
                    KeystoreCryptoManager.decrypt(
                        stored.removePrefix(AppConstants.BASE64_ENC_PREFIX),
                        AAD_DEVICE_ID
                    )
                } else {
                    stored
                }
            }.getOrNull()?.trim()

            if (!decrypted.isNullOrBlank() && decrypted.length >= AppConstants.MIN_DEVICE_ID_LENGTH) {
                cachedDeviceId = decrypted
                return decrypted
            }
        }

        val generated = UUID.randomUUID().toString()
        cachedDeviceId = generated
        runCatching {
            val encrypted = AppConstants.BASE64_ENC_PREFIX + KeystoreCryptoManager.encrypt(generated, AAD_DEVICE_ID)
            prefs?.edit()?.putString(KEY_DEVICE_ID, encrypted)?.apply()
        }
        return generated
    }
}
