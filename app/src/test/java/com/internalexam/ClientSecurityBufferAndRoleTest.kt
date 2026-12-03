package com.internalexam

import android.content.SharedPreferences
import com.internalexam.data.AppConstants
import com.internalexam.data.ExamAttemptStore
import com.internalexam.data.ExamWorkflowStatus
import com.internalexam.data.SessionManager
import com.internalexam.data.auth.backendName
import com.internalexam.data.auth.toAppRole
import com.internalexam.model.mock.Role
import com.internalexam.monitor.ProctoringEventBuffer
import com.internalexam.monitor.SecurityEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap

class ClientSecurityBufferAndRoleTest {

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = ConcurrentHashMap<String, Any>()

        override fun getAll(): MutableMap<String, *> = data
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = null
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = key != null && data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = Editor(data)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        private class Editor(private val target: ConcurrentHashMap<String, Any>) : SharedPreferences.Editor {
            private val updates = mutableMapOf<String, Any?>()
            private var shouldClear = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor {
                if (key != null) updates[key] = value
                return this
            }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = this
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = this
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = this
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = this
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = this
            override fun remove(key: String?): SharedPreferences.Editor {
                if (key != null) updates[key] = null
                return this
            }
            override fun clear(): SharedPreferences.Editor {
                shouldClear = true
                return this
            }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (shouldClear) target.clear()
                updates.forEach { (k, v) ->
                    if (v == null) target.remove(k) else target[k] = v
                }
            }
        }
    }

    private lateinit var attemptPrefs: InMemorySharedPreferences
    private lateinit var bufferPrefs: InMemorySharedPreferences

    @Before
    fun setUp() {
        attemptPrefs = InMemorySharedPreferences()
        bufferPrefs = InMemorySharedPreferences()
        SessionManager.resetForTesting(InMemorySharedPreferences())
        ExamAttemptStore.resetForTesting(attemptPrefs)
        ProctoringEventBuffer.resetForTesting(bufferPrefs, testExamId = 77L)
    }

    @Test
    fun testExamAttemptStoreEncryptsAndWipesState() {
        ExamAttemptStore.ensureAttemptDeadline(45)
        ExamAttemptStore.selectBackendAnswer(questionId = 12L, answerId = 888L, type = "SINGLE_CHOICE")
        ExamAttemptStore.setFillAnswer(questionId = 13L, value = "SECRET_FILL_ANSWER_999")
        ExamAttemptStore.savePendingSubmission(examId = 77L, note = "OFFLINE_PENDING_NOTE")

        val rawSavedState = ExamAttemptStore.rawSavedStatePayloadForTesting()
        assertNotNull(rawSavedState)
        assertTrue(rawSavedState!!.startsWith(AppConstants.BASE64_ENC_PREFIX))
        assertFalse(rawSavedState.contains("SECRET_FILL_ANSWER_999"))
        assertFalse(rawSavedState.contains("888"))

        val rawPending = ExamAttemptStore.rawPendingSubmitPayloadForTesting()
        assertNotNull(rawPending)
        assertTrue(rawPending!!.startsWith(AppConstants.BASE64_ENC_PREFIX))
        assertFalse(rawPending.contains("OFFLINE_PENDING_NOTE"))

        // Restore into a clean in-memory state backed by the same encrypted prefs
        ExamAttemptStore.resetForTesting(attemptPrefs)
        assertTrue(ExamAttemptStore.restoreState())
        assertEquals(setOf("888"), ExamAttemptStore.selectedAnswerIds(12L))
        assertEquals("SECRET_FILL_ANSWER_999", ExamAttemptStore.fillAnswer(13L))
        val pending = ExamAttemptStore.getPendingSubmission()
        assertEquals(77L, pending?.examId)
        assertEquals("OFFLINE_PENDING_NOTE", pending?.note)

        // Wipe after successful submit
        ExamAttemptStore.reset()
        assertNull(ExamAttemptStore.rawSavedStatePayloadForTesting())
        assertNull(ExamAttemptStore.rawPendingSubmitPayloadForTesting())
        assertFalse(ExamAttemptStore.hasPendingSubmission())
    }

    @Test
    fun testProctoringEventBufferEncryptsAndWipesEvents() {
        ProctoringEventBuffer.push(SecurityEventType.SCREENSHOT_ATTEMPT, "Captured attempt on question 1")
        ProctoringEventBuffer.push(SecurityEventType.SPLIT_SCREEN_DETECTED, "Multi-window ratio below threshold")

        val rawPayload = ProctoringEventBuffer.rawStoredPayloadForTesting()
        assertNotNull(rawPayload)
        assertTrue(rawPayload!!.startsWith(AppConstants.BASE64_ENC_PREFIX))
        assertFalse(rawPayload.contains("SCREENSHOT_ATTEMPT"))
        assertFalse(rawPayload.contains("SPLIT_SCREEN_DETECTED"))

        assertEquals(2, ProctoringEventBuffer.getPendingCountForTesting())
        val decryptedEvents = ProctoringEventBuffer.loadEventsForTesting()
        assertEquals(2, decryptedEvents.size)
        assertEquals("SCREENSHOT_ATTEMPT", decryptedEvents[0].eventType)
        assertEquals("SPLIT_SCREEN_DETECTED", decryptedEvents[1].eventType)

        ProctoringEventBuffer.clearBuffer()
        assertEquals(0, ProctoringEventBuffer.getPendingCountForTesting())
        assertNull(ProctoringEventBuffer.rawStoredPayloadForTesting())
    }

    @Test
    fun testSecurityEventTypeNormalization() {
        assertEquals(SecurityEventType.APP_BACKGROUND, SecurityEventType.fromString("FOCUS_LOST"))
        assertEquals(SecurityEventType.APP_BACKGROUND, SecurityEventType.fromString("APP_BACKGROUND"))
        assertEquals(SecurityEventType.APP_FOREGROUND, SecurityEventType.fromString("FOCUS_RESTORED"))
        assertEquals(SecurityEventType.SCREENSHOT_ATTEMPT, SecurityEventType.fromString("SCREENSHOT"))
        assertEquals(SecurityEventType.SPLIT_SCREEN_DETECTED, SecurityEventType.fromString("split_screen"))
        assertEquals(SecurityEventType.CONNECTION_LOST, SecurityEventType.fromString("CONNECTION_LOST"))
        assertEquals(SecurityEventType.CONNECTION_RESTORED, SecurityEventType.fromString("CONNECTION_RESTORED"))
    }

    @Test
    fun testApproverRoleMappingAndWorkflowHelpers() {
        assertEquals(Role.APPROVER, listOf("ROLE_APPROVER").toAppRole())
        assertEquals("APPROVER", Role.APPROVER.backendName())

        assertTrue(ExamWorkflowStatus.isEditable(ExamWorkflowStatus.DRAFT))
        assertTrue(ExamWorkflowStatus.isEditable(ExamWorkflowStatus.CHANGES_REQUESTED))
        assertFalse(ExamWorkflowStatus.isEditable(ExamWorkflowStatus.SUBMITTED))
        assertFalse(ExamWorkflowStatus.isEditable(ExamWorkflowStatus.APPROVED))
        assertFalse(ExamWorkflowStatus.isEditable(ExamWorkflowStatus.RELEASED))

        assertTrue(ExamWorkflowStatus.isReleasable(ExamWorkflowStatus.APPROVED))
        assertTrue(ExamWorkflowStatus.isReleasable(ExamWorkflowStatus.RELEASED))
        assertTrue(ExamWorkflowStatus.isReleasable(ExamWorkflowStatus.REVOKED))
        assertFalse(ExamWorkflowStatus.isReleasable(ExamWorkflowStatus.DRAFT))
    }
}
