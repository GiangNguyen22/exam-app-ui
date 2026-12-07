package com.internalexam

import android.content.SharedPreferences
import com.internalexam.data.AppConstants
import com.internalexam.data.ExamAttemptStore
import com.internalexam.data.ExamWorkflowStatus
import com.internalexam.data.SessionManager
import com.internalexam.data.auth.backendName
import com.internalexam.data.auth.toAppRole
import com.internalexam.data.network.AnswerOptionResponse
import com.internalexam.data.network.AuditLogResponse
import com.internalexam.data.network.ExamQuestionResponse
import com.internalexam.data.network.ExamReportItemResponse
import com.internalexam.data.network.ExamReportResponse
import com.internalexam.data.report.LocalReportExporter
import com.internalexam.data.security.DeviceIdentityProvider
import com.internalexam.data.security.KeystoreCryptoManager
import com.internalexam.model.mock.Role
import com.internalexam.monitor.ProctoringEventBuffer
import com.internalexam.monitor.ProctoringStompClient
import com.internalexam.monitor.SecurityEventType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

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

    private lateinit var sessionPrefs: InMemorySharedPreferences
    private lateinit var attemptPrefs: InMemorySharedPreferences
    private lateinit var bufferPrefs: InMemorySharedPreferences

    @Before
    fun setUp() {
        sessionPrefs = InMemorySharedPreferences()
        attemptPrefs = InMemorySharedPreferences()
        bufferPrefs = InMemorySharedPreferences()
        SessionManager.resetForTesting(sessionPrefs)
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
        assertFalse(ExamWorkflowStatus.isReleasable(ExamWorkflowStatus.REVOKED))
        assertFalse(ExamWorkflowStatus.isReleasable(ExamWorkflowStatus.DRAFT))
    }

    @Test
    fun testProctoringStompWsUrlResolution() {
        assertEquals(
            "ws://10.0.2.2:8080/ws-proctoring",
            ProctoringStompClient.buildWsUrl("http://10.0.2.2:8080/")
        )
        assertEquals(
            "wss://api.internalexam.com/ws-proctoring",
            ProctoringStompClient.buildWsUrl("https://api.internalexam.com")
        )
    }

    @Test
    fun testProctoringEventBufferRetainsUnsentEventsOnFailureAndLargeBatch() = runBlocking {
        // Push 25 events (> MAX_BATCH_SIZE = 20) using non-immediate event types
        repeat(25) { idx ->
            ProctoringEventBuffer.push(SecurityEventType.APP_BACKGROUND, "event-$idx")
        }
        assertEquals(25, ProctoringEventBuffer.getPendingCountForTesting())

        // Without auth header, flushAndClear must NOT wipe unsent events
        ProctoringEventBuffer.flushAndClear(77L)
        assertEquals(25, ProctoringEventBuffer.getPendingCountForTesting())
        assertNotNull(ProctoringEventBuffer.rawStoredPayloadForTesting())

        // With auth header, fail after first 5 uploads -> only 5 removed, 20 retained
        SessionManager.saveSession("jwt-token", Role.STUDENT)
        val uploadedDetails = mutableListOf<String?>()
        val attempts = AtomicInteger(0)
        ProctoringEventBuffer.setEventUploaderForTesting { _, _, event ->
            val currentAttempt = attempts.incrementAndGet()
            if (currentAttempt > 5) {
                throw IOException("Simulated network error")
            }
            uploadedDetails.add(event.details)
        }

        ProctoringEventBuffer.flushAndClear(77L)
        assertEquals(5, uploadedDetails.size)
        assertEquals(20, ProctoringEventBuffer.getPendingCountForTesting())
        val remainingAfterPartial = ProctoringEventBuffer.loadEventsForTesting()
        assertEquals("event-5", remainingAfterPartial.first().details)
        assertEquals("event-24", remainingAfterPartial.last().details)

        // Once network recovers, flushAndClear uploads all remaining batches and clears
        ProctoringEventBuffer.setEventUploaderForTesting { _, _, event ->
            uploadedDetails.add(event.details)
        }
        ProctoringEventBuffer.flushAndClear(77L)
        assertEquals(25, uploadedDetails.size)
        assertEquals(0, ProctoringEventBuffer.getPendingCountForTesting())
        assertNull(ProctoringEventBuffer.rawStoredPayloadForTesting())
    }

    @Test
    fun testProctoringEventBufferPreservesAlertCountOnSameExamAndClearsExamIdOnStop() {
        ProctoringEventBuffer.setEventUploaderForTesting { _, _, _ -> }
        ProctoringEventBuffer.start(77L)
        ProctoringEventBuffer.push(SecurityEventType.APP_BACKGROUND, "bg1")
        ProctoringEventBuffer.push(SecurityEventType.SCREENSHOT_ATTEMPT, "ss1")
        assertEquals(2, ProctoringEventBuffer.sessionAlertCount.value)

        // Returning to same exam (e.g. Submit -> Taking) must preserve sessionAlertCount
        ProctoringEventBuffer.start(77L)
        assertEquals(2, ProctoringEventBuffer.sessionAlertCount.value)

        // Stopping with flushNow=true must clear examId so subsequent pushes are ignored
        val beforeStop = ProctoringEventBuffer.getPendingCountForTesting()
        ProctoringEventBuffer.stop(flushNow = true)
        ProctoringEventBuffer.push(SecurityEventType.APP_BACKGROUND, "after-stop")
        assertEquals(beforeStop, ProctoringEventBuffer.getPendingCountForTesting())

        // Starting a different exam resets sessionAlertCount
        ProctoringEventBuffer.start(88L)
        assertEquals(0, ProctoringEventBuffer.sessionAlertCount.value)
        ProctoringEventBuffer.stop(flushNow = false)
    }

    @Test
    fun testPendingSubmissionPreservesAnswersAcrossReloadAndResetClearsQuestions() {
        val questions = listOf(
            ExamQuestionResponse(
                examQuestionId = 1L,
                questionId = 12L,
                orderIndex = 1,
                score = "5.0",
                subjectId = 1L,
                topicId = 1L,
                content = "Choice question",
                imageUrl = null,
                type = "SINGLE_CHOICE",
                difficulty = "EASY",
                answers = listOf(AnswerOptionResponse(888L, "Option A", null, null))
            ),
            ExamQuestionResponse(
                examQuestionId = 2L,
                questionId = 13L,
                orderIndex = 2,
                score = "5.0",
                subjectId = 1L,
                topicId = 1L,
                content = "Fill blank question",
                imageUrl = null,
                type = "FILL_BLANK",
                difficulty = "MEDIUM",
                answers = emptyList()
            )
        )

        ExamAttemptStore.selectExam(77L)
        ExamAttemptStore.setBackendQuestions(questions)
        ExamAttemptStore.ensureAttemptDeadline(45)
        ExamAttemptStore.selectBackendAnswer(questionId = 12L, answerId = 888L, type = "SINGLE_CHOICE")
        ExamAttemptStore.setFillAnswer(questionId = 13L, value = "RESTORED_FILL_42")
        ExamAttemptStore.savePendingSubmission(examId = 77L, note = "OFFLINE_NOTE")

        // Simulate full process kill + restart (backendQuestions is now empty)
        ExamAttemptStore.resetForTesting(attemptPrefs)
        assertTrue(ExamAttemptStore.backendQuestions.value.isEmpty())
        assertTrue(ExamAttemptStore.restoreState())
        assertTrue(ExamAttemptStore.backendQuestions.value.isEmpty())

        val pending = ExamAttemptStore.getPendingSubmission()
        assertNotNull(pending)
        assertEquals(77L, pending!!.examId)
        assertEquals("OFFLINE_NOTE", pending.note)
        assertEquals(2, pending.answers.size)
        assertEquals(listOf(888L), pending.answers.first { it.questionId == 12L }.selectedAnswerIds)
        assertEquals("RESTORED_FILL_42", pending.answers.first { it.questionId == 13L }.fillContent)

        // reset() must also clear backendQuestions in memory
        ExamAttemptStore.setBackendQuestions(questions)
        assertEquals(2, ExamAttemptStore.backendQuestions.value.size)
        ExamAttemptStore.reset()
        assertTrue(ExamAttemptStore.backendQuestions.value.isEmpty())
    }

    @Test
    fun testRestoreStateHandlesMalformedKeysAndClearsCorruptedState() {
        // Non-numeric keys in JSON should not throw NumberFormatException
        val jsonWithBadKey = """{"selectedAnswers":{"not_a_long":["1"],"12":["888"]},"fillAnswers":{"bad":"x"},"answerSavedAt":{"bad":10},"attemptEndAtMillis":null,"backendExamId":77,"selectedExam":null}"""
        attemptPrefs.edit().putString("saved_state", jsonWithBadKey).apply()
        assertTrue(ExamAttemptStore.restoreState())
        assertEquals(setOf("888"), ExamAttemptStore.selectedAnswerIds(12L))

        // Corrupted ciphertext/payload must return false and wipe saved_state
        attemptPrefs.edit().putString("saved_state", AppConstants.BASE64_ENC_PREFIX + "corrupted-ciphertext").apply()
        assertFalse(ExamAttemptStore.restoreState())
        assertNull(ExamAttemptStore.rawSavedStatePayloadForTesting())
    }

    @Test
    fun testSessionManagerClearWipesExamAttemptAndProctoringPrefs() {
        SessionManager.saveSession("token-abc", "refresh-xyz", Role.STUDENT)
        ExamAttemptStore.selectExam(77L)
        ExamAttemptStore.setBackendQuestions(
            listOf(
                ExamQuestionResponse(1L, 12L, 1, "5", 1L, 1L, "Q", null, "SINGLE_CHOICE", "EASY", emptyList())
            )
        )
        ExamAttemptStore.selectBackendAnswer(12L, 888L, "SINGLE_CHOICE")
        ExamAttemptStore.savePendingSubmission(77L, "PENDING")
        ProctoringEventBuffer.push(SecurityEventType.APP_BACKGROUND, "bg")

        assertNotNull(ExamAttemptStore.rawSavedStatePayloadForTesting())
        assertNotNull(ExamAttemptStore.rawPendingSubmitPayloadForTesting())
        assertNotNull(ProctoringEventBuffer.rawStoredPayloadForTesting())

        SessionManager.clear()

        assertNull(SessionManager.accessToken)
        assertNull(SessionManager.refreshToken)
        assertNull(SessionManager.currentRole)
        assertTrue(sessionPrefs.all.isEmpty())
        assertNull(ExamAttemptStore.rawSavedStatePayloadForTesting())
        assertNull(ExamAttemptStore.rawPendingSubmitPayloadForTesting())
        assertFalse(ExamAttemptStore.hasPendingSubmission())
        assertTrue(ExamAttemptStore.backendQuestions.value.isEmpty())
        assertEquals(0, ProctoringEventBuffer.getPendingCountForTesting())
        assertNull(ProctoringEventBuffer.rawStoredPayloadForTesting())
    }

    @Test
    fun testKeystoreCryptoManagerAadDomainSeparation() {
        val secret = "sensitive-payload-123"
        val encrypted = KeystoreCryptoManager.encrypt(secret, associatedData = "domain:a")
        assertEquals(secret, KeystoreCryptoManager.decrypt(encrypted, associatedData = "domain:a"))
        assertNull(KeystoreCryptoManager.decrypt(encrypted, associatedData = "domain:b"))
        assertNull(KeystoreCryptoManager.decrypt(encrypted))
    }

    @Test
    fun testDeviceIdentityProviderAndKioskSecurityEvents() {
        val devicePrefs = InMemorySharedPreferences()
        DeviceIdentityProvider.initializeForTest(devicePrefs)

        val firstId = DeviceIdentityProvider.getOrCreateDeviceId()
        assertTrue(firstId.length >= AppConstants.MIN_DEVICE_ID_LENGTH)

        val rawStored = devicePrefs.getString("encrypted_device_id", null)
        assertTrue(rawStored != null && rawStored.startsWith(AppConstants.BASE64_ENC_PREFIX))
        assertFalse(rawStored!!.contains(firstId))

        // Re-initializing from same encrypted prefs restores identical stable deviceId
        DeviceIdentityProvider.initializeForTest(devicePrefs)
        assertEquals(firstId, DeviceIdentityProvider.getOrCreateDeviceId())

        // Verify new TASK-T16 security event types & aliases
        assertEquals(SecurityEventType.DEVICE_MISMATCH_DETECTED, SecurityEventType.fromString("DEVICE_MISMATCH"))
        assertEquals(SecurityEventType.KIOSK_EXITED, SecurityEventType.fromString("KIOSK_EXIT"))
    }

    @Test
    fun testLocalReportExporterExcelGenerationAndFormulaSanitization() {
        val report = ExamReportResponse(
            examId = 10L,
            examCode = "SEC-101",
            examTitle = "An toàn ứng dụng",
            totalResults = 1,
            submittedCount = 1,
            doingCount = 0,
            averageScore = "8.5",
            highestScore = "8.5",
            lowestScore = "8.5",
            results = listOf(
                ExamReportItemResponse(
                    resultId = 1L,
                    studentId = 2L,
                    studentCode = "SV001",
                    studentName = "=SUM(A1)",
                    username = "student1",
                    score = "8.5",
                    status = "SUBMITTED",
                    startedAt = "2026-12-07T08:00:00",
                    submittedAt = "2026-12-07T08:45:00"
                )
            )
        )
        val examXlsx = LocalReportExporter.buildExamReportExcelBytes(report)
        assertTrue(examXlsx.size > 100)
        assertEquals('P'.code.toByte(), examXlsx[0])
        assertEquals('K'.code.toByte(), examXlsx[1])

        val sheetXml = extractZipEntryUtf8(examXlsx, "xl/worksheets/sheet1.xml")
        assertNotNull(sheetXml)
        assertTrue(sheetXml!!.contains("SEC-101"))
        assertTrue(sheetXml.contains("&apos;=SUM(A1)"))

        val auditXlsx = LocalReportExporter.buildAuditLogsExcelBytes(
            logs = listOf(
                AuditLogResponse(
                    id = 99L,
                    userId = 1L,
                    username = "admin",
                    action = "EXPORT_AUDIT_LOG",
                    resourceType = "auth",
                    resourceId = null,
                    result = "allow",
                    reason = "Exported audit logs",
                    description = "Xuất nhật ký audit hệ thống",
                    createdAt = "2026-12-07T09:00:00"
                )
            ),
            action = "EXPORT_AUDIT_LOG",
            resourceType = "auth"
        )
        assertEquals('P'.code.toByte(), auditXlsx[0])
        assertEquals('K'.code.toByte(), auditXlsx[1])
        val auditSheetXml = extractZipEntryUtf8(auditXlsx, "xl/worksheets/sheet1.xml")
        assertNotNull(auditSheetXml)
        assertTrue(auditSheetXml!!.contains("EXPORT_AUDIT_LOG"))
        assertTrue(auditSheetXml.contains("admin"))
    }

    private fun extractZipEntryUtf8(zipBytes: ByteArray, entryName: String): String? {
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == entryName) {
                    return zis.readBytes().toString(StandardCharsets.UTF_8)
                }
                entry = zis.nextEntry
            }
        }
        return null
    }
}
