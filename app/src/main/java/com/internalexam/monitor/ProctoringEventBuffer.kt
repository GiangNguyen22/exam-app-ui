package com.internalexam.monitor

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.VisibleForTesting
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.internalexam.data.AppConstants
import com.internalexam.data.SessionManager
import com.internalexam.data.network.ApiClient
import com.internalexam.data.network.ProctoringEventRequest
import com.internalexam.data.security.KeystoreCryptoManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object ProctoringEventBuffer {

    private var prefs: SharedPreferences? = null
    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var flushJob: Job? = null
    private var examId: Long? = null
    private val gson = Gson()

    private val _sessionAlertCount = MutableStateFlow(0)
    val sessionAlertCount: StateFlow<Int> = _sessionAlertCount.asStateFlow()

    private const val PREFS_NAME = "proctoring_buffer"
    private const val KEY_EVENTS = "pending_events"
    private const val FLUSH_INTERVAL_MS = 10_000L
    private const val MAX_BATCH_SIZE = 20

    fun initialize(context: Context) {
        if (prefs == null) {
            prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    fun start(eid: Long) {
        examId = eid
        _sessionAlertCount.value = 0
        flushJob?.cancel()
        flushJob = scope.launch {
            while (isActive) {
                delay(FLUSH_INTERVAL_MS)
                flushAsync()
            }
        }
    }

    fun stop(flushNow: Boolean = false) {
        flushJob?.cancel()
        flushJob = null
        if (flushNow) {
            scope.launch { flushAsync() }
        } else {
            examId = null
        }
    }

    fun push(type: SecurityEventType, details: String? = null) {
        if (type == SecurityEventType.APP_BACKGROUND ||
            type == SecurityEventType.SCREENSHOT_ATTEMPT ||
            type == SecurityEventType.SPLIT_SCREEN_DETECTED ||
            type == SecurityEventType.CONNECTION_LOST
        ) {
            _sessionAlertCount.value = _sessionAlertCount.value + 1
        }
        push(type.name, details ?: type.description)
    }

    fun push(eventType: String, details: String?) {
        val normalized = SecurityEventType.fromString(eventType)?.name ?: eventType
        val eid = examId ?: return
        val event = ProctoringEventRequest(
            eventType = normalized,
            details = details
        )
        persistEvent(event)
        if (pendingEventCount() >= MAX_BATCH_SIZE ||
            normalized == SecurityEventType.SCREENSHOT_ATTEMPT.name ||
            normalized == SecurityEventType.SPLIT_SCREEN_DETECTED.name
        ) {
            flush(eid)
        }
    }

    fun flush(targetExamId: Long? = examId) {
        val eid = targetExamId ?: return
        scope.launch {
            flushAsync(eid)
        }
    }

    suspend fun flushAndClear(targetExamId: Long? = examId) {
        flushAsync(targetExamId)
        clearBuffer()
    }

    suspend fun flushAsync(targetExamId: Long? = examId) {
        val auth = SessionManager.authorizationHeader() ?: return
        val eid = targetExamId ?: examId ?: return
        val events = takePendingEvents(MAX_BATCH_SIZE)
        if (events.isEmpty()) return
        withContext(Dispatchers.IO) {
            val remaining = mutableListOf<ProctoringEventRequest>()
            events.forEach { event ->
                val result = runCatching { ApiClient.createProctoringEvent(auth, eid, event) }
                if (result.isFailure) {
                    remaining.add(event)
                }
            }
            if (remaining.isNotEmpty()) {
                prependRemainingEvents(remaining)
            }
        }
    }

    @Synchronized
    fun clearBuffer() {
        prefs?.edit()?.remove(KEY_EVENTS)?.apply()
        _sessionAlertCount.value = 0
    }

    @Synchronized
    private fun persistEvent(event: ProctoringEventRequest) {
        val p = prefs ?: return
        val events = loadEvents()
        events.add(event)
        saveEncryptedEvents(p, events)
    }

    @Synchronized
    private fun prependRemainingEvents(remaining: List<ProctoringEventRequest>) {
        val p = prefs ?: return
        val current = loadEvents()
        val merged = mutableListOf<ProctoringEventRequest>().apply {
            addAll(remaining)
            addAll(current)
        }
        saveEncryptedEvents(p, merged)
    }

    @Synchronized
    private fun pendingEventCount(): Int {
        return loadEvents().size
    }

    @Synchronized
    private fun takePendingEvents(max: Int): List<ProctoringEventRequest> {
        val p = prefs ?: return emptyList()
        val events = loadEvents()
        if (events.isEmpty()) return emptyList()
        val batch = events.take(max)
        val remaining = events.drop(max)
        if (remaining.isEmpty()) {
            p.edit().remove(KEY_EVENTS).apply()
        } else {
            saveEncryptedEvents(p, remaining.toMutableList())
        }
        return batch
    }

    private fun saveEncryptedEvents(p: SharedPreferences, events: List<ProctoringEventRequest>) {
        val plainJson = gson.toJson(events)
        val encrypted = AppConstants.BASE64_ENC_PREFIX + KeystoreCryptoManager.encrypt(plainJson)
        p.edit().putString(KEY_EVENTS, encrypted).apply()
    }

    @Synchronized
    private fun loadEvents(): MutableList<ProctoringEventRequest> {
        val p = prefs ?: return mutableListOf()
        val stored = p.getString(KEY_EVENTS, null) ?: return mutableListOf()
        val json = decryptPayload(stored) ?: run {
            p.edit().remove(KEY_EVENTS).apply()
            return mutableListOf()
        }
        return try {
            val type = object : TypeToken<MutableList<ProctoringEventRequest>>() {}.type
            gson.fromJson(json, type) ?: mutableListOf()
        } catch (_: Exception) {
            p.edit().remove(KEY_EVENTS).apply()
            mutableListOf()
        }
    }

    private fun decryptPayload(stored: String): String? {
        return when {
            stored.startsWith(AppConstants.BASE64_ENC_PREFIX) -> {
                KeystoreCryptoManager.decrypt(stored.removePrefix(AppConstants.BASE64_ENC_PREFIX))
            }
            stored.trimStart().startsWith("[") -> stored
            else -> KeystoreCryptoManager.decrypt(stored)
        }
    }

    @VisibleForTesting
    @Synchronized
    fun resetForTesting(customPrefs: SharedPreferences? = null, testExamId: Long? = null) {
        flushJob?.cancel()
        flushJob = null
        prefs = customPrefs
        examId = testExamId
        _sessionAlertCount.value = 0
    }

    @VisibleForTesting
    fun getPendingCountForTesting(): Int = pendingEventCount()

    @VisibleForTesting
    fun rawStoredPayloadForTesting(): String? = prefs?.getString(KEY_EVENTS, null)

    @VisibleForTesting
    fun loadEventsForTesting(): List<ProctoringEventRequest> = loadEvents().toList()
}
