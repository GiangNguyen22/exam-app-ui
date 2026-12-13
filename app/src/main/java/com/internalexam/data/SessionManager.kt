package com.internalexam.data

import android.content.Context
import com.internalexam.data.security.KeystoreCryptoManager
import com.internalexam.model.mock.Role
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SessionManager {
    private const val PREFS_NAME = "internal_exam_session"
    private const val PREFS_EXAM_ATTEMPT = "exam_attempt_v2"
    private const val PREFS_PROCTORING_BUFFER = "proctoring_buffer"
    private const val KEY_ACCESS_TOKEN = "access_token"
    private const val KEY_REFRESH_TOKEN = "refresh_token"
    private const val KEY_CURRENT_ROLE = "current_role"
    private const val AAD_ACCESS_TOKEN = "session:access_token"
    private const val AAD_REFRESH_TOKEN = "session:refresh_token"

    private var prefsInitialized = false
    private lateinit var prefs: android.content.SharedPreferences
    private var appContext: Context? = null

    var accessToken: String? = null
        private set

    var refreshToken: String? = null
        private set

    var currentRole: Role? = null
        private set

    private val _sessionActive = MutableStateFlow(false)
    val sessionActive: StateFlow<Boolean> = _sessionActive.asStateFlow()

    fun initialize(context: Context) {
        if (prefsInitialized) return
        val resolvedContext = context.applicationContext ?: context
        appContext = resolvedContext
        prefs = resolvedContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val storedToken = prefs.getString(KEY_ACCESS_TOKEN, null)
        accessToken = KeystoreCryptoManager.decrypt(storedToken, AAD_ACCESS_TOKEN)
        val storedRefreshToken = prefs.getString(KEY_REFRESH_TOKEN, null)
        refreshToken = KeystoreCryptoManager.decrypt(storedRefreshToken, AAD_REFRESH_TOKEN)
        currentRole = prefs.getString(KEY_CURRENT_ROLE, null)?.toRole()
        _sessionActive.value = hasActiveSession()
        prefsInitialized = true
    }

    fun saveSession(token: String, role: Role) {
        saveSession(token, null, role)
    }

    fun saveSession(token: String, refresh: String?, role: Role) {
        accessToken = token
        refreshToken = refresh
        currentRole = role
        _sessionActive.value = true
        ensureInitialized()
        val encryptedToken = KeystoreCryptoManager.encrypt(token, AAD_ACCESS_TOKEN)
        val encryptedRefresh = refresh?.let { KeystoreCryptoManager.encrypt(it, AAD_REFRESH_TOKEN) }
        val editor = prefs.edit()
            .putString(KEY_ACCESS_TOKEN, encryptedToken)
            .putString(KEY_CURRENT_ROLE, role.name)
        if (encryptedRefresh != null) {
            editor.putString(KEY_REFRESH_TOKEN, encryptedRefresh)
        } else {
            editor.remove(KEY_REFRESH_TOKEN)
        }
        editor.apply()
    }

    fun updateTokens(newAccessToken: String, newRefreshToken: String) {
        accessToken = newAccessToken
        refreshToken = newRefreshToken
        ensureInitialized()
        val encryptedToken = KeystoreCryptoManager.encrypt(newAccessToken, AAD_ACCESS_TOKEN)
        val encryptedRefresh = KeystoreCryptoManager.encrypt(newRefreshToken, AAD_REFRESH_TOKEN)
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, encryptedToken)
            .putString(KEY_REFRESH_TOKEN, encryptedRefresh)
            .apply()
    }

    fun saveToken(token: String) {
        accessToken = token
        ensureInitialized()
        val encryptedToken = KeystoreCryptoManager.encrypt(token, AAD_ACCESS_TOKEN)
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, encryptedToken)
            .apply()
    }

    fun authorizationHeader(): String? {
        return accessToken?.let { "Bearer $it" }
    }

    fun hasActiveSession(): Boolean {
        return !accessToken.isNullOrBlank() && currentRole != null
    }

    fun clear() {
        clearSession()
    }

    fun clearSession() {
        accessToken = null
        refreshToken = null
        currentRole = null
        _sessionActive.value = false
        if (prefsInitialized) {
            prefs.edit().clear().apply()
        }
        appContext?.let { ctx ->
            ctx.getSharedPreferences(PREFS_EXAM_ATTEMPT, Context.MODE_PRIVATE).edit().clear().apply()
            ctx.getSharedPreferences(PREFS_PROCTORING_BUFFER, Context.MODE_PRIVATE).edit().clear().apply()
        }
        ExamAttemptStore.reset()
        ExamAttemptStore.clearExamContext()
        com.internalexam.monitor.ProctoringEventBuffer.stop(flushNow = false)
        com.internalexam.monitor.ProctoringEventBuffer.clearBuffer()
    }

    @androidx.annotation.VisibleForTesting
    fun resetForTesting(customPrefs: android.content.SharedPreferences? = null) {
        if (customPrefs != null) {
            prefs = customPrefs
            prefsInitialized = true
        } else {
            prefsInitialized = false
        }
        appContext = null
        accessToken = null
        refreshToken = null
        currentRole = null
    }

    private fun ensureInitialized() {
        check(prefsInitialized) {
            "SessionManager must be initialized before use"
        }
    }

    private fun String.toRole(): Role? {
        return runCatching { Role.valueOf(trim().uppercase()) }.getOrNull()
    }
}
