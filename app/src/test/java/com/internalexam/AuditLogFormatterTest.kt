package com.internalexam

import com.internalexam.data.network.AuditLogResponse
import com.internalexam.ui.admin.AuditLogFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuditLogFormatterTest {

    @Test
    fun displayTitlePrefersServerDescriptionWhenPresent() {
        val log = AuditLogResponse(
            id = 1L,
            userId = 2L,
            username = "approver1",
            action = "APPROVE_EXAM",
            resourceType = "exam",
            resourceId = 15L,
            result = "allow",
            reason = null,
            description = "Phê duyệt đề thi \"Giữa kỳ Java\" (v2)",
            meta = mapOf("examId" to 15, "versionNo" to 2),
            createdAt = "2026-12-07T14:32:00"
        )

        assertEquals("Phê duyệt đề thi \"Giữa kỳ Java\" (v2)", AuditLogFormatter.displayTitle(log))
    }

    @Test
    fun displayTitleFallsBackToVietnameseActionLabelForLegacyLogs() {
        val legacyLog = AuditLogResponse(
            id = 2L,
            userId = 3L,
            username = "teacher1",
            action = "exam:submit",
            resourceType = "exam",
            resourceId = 20L,
            result = "allow",
            reason = "Exam submitted",
            description = null,
            meta = null,
            createdAt = "2026-12-06T10:00:00"
        )

        assertEquals("Nộp bài thi", AuditLogFormatter.displayTitle(legacyLog))
    }

    @Test
    fun actionLabelReturnsRawCodeWhenUnknown() {
        assertEquals("CUSTOM_FUTURE_ACTION", AuditLogFormatter.actionLabel("CUSTOM_FUTURE_ACTION"))
        assertEquals("Thao tác hệ thống", AuditLogFormatter.actionLabel("   "))
    }

    @Test
    fun resourceLabelFormatsTypeAndIdSafely() {
        assertEquals("Đề thi #15", AuditLogFormatter.resourceLabel("exam", 15L))
        assertEquals("Đợt phát hành #8", AuditLogFormatter.resourceLabel("exam_release", 8L))
        assertEquals("Xác thực", AuditLogFormatter.resourceLabel("auth", null))
        assertEquals("#99", AuditLogFormatter.resourceLabel(null, 99L))
        assertNull(AuditLogFormatter.resourceLabel(null, null))
    }

    @Test
    fun resultLabelMapsAllowDenyErrorAndUnknown() {
        assertEquals("Cho phép", AuditLogFormatter.resultLabel("allow"))
        assertEquals("Từ chối", AuditLogFormatter.resultLabel("DENY"))
        assertEquals("Lỗi", AuditLogFormatter.resultLabel("error"))
        assertEquals("Khác", AuditLogFormatter.resultLabel(null))
    }
}
