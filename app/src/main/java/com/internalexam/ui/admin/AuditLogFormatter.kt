package com.internalexam.ui.admin

import com.internalexam.data.network.AuditLogResponse

data class AuditFilterOption(
    val value: String?,
    val label: String
)

object AuditLogFormatter {

    val resourceFilterOptions: List<AuditFilterOption> = listOf(
        AuditFilterOption(null, "Tất cả đối tượng"),
        AuditFilterOption("exam", "Đề thi"),
        AuditFilterOption("exam_release", "Phát hành"),
        AuditFilterOption("exam_version", "Phiên bản đề"),
        AuditFilterOption("question", "Câu hỏi"),
        AuditFilterOption("auth", "Xác thực"),
        AuditFilterOption("permission", "Phân quyền")
    )

    val actionFilterOptions: List<AuditFilterOption> = listOf(
        AuditFilterOption(null, "Tất cả hành động"),
        AuditFilterOption("UNAUTHORIZED_ACCESS", "Truy cập trái phép"),
        AuditFilterOption("APPROVE_EXAM", "Phê duyệt đề"),
        AuditFilterOption("REJECT_EXAM", "Từ chối đề"),
        AuditFilterOption("RELEASE_EXAM", "Phát hành đề"),
        AuditFilterOption("REVOKE_EXAM", "Thu hồi đề"),
        AuditFilterOption("exam:submit", "Nộp bài"),
        AuditFilterOption("DEVICE_MISMATCH_DETECTED", "Lệch thiết bị"),
        AuditFilterOption("MFA_VERIFY_FAILED", "Sai mã MFA"),
        AuditFilterOption("EXPORT_EXAM_REPORT", "Xuất BC đề thi"),
        AuditFilterOption("EXPORT_AUDIT_LOG", "Xuất Audit Log")
    )

    private val actionLabels: Map<String, String> = mapOf(
        "CREATE_EXAM" to "Tạo đề thi",
        "SUBMIT_REVIEW" to "Gửi duyệt đề thi",
        "START_REVIEW" to "Bắt đầu rà soát đề thi",
        "APPROVE_EXAM" to "Phê duyệt đề thi",
        "REJECT_EXAM" to "Từ chối đề thi",
        "REQUEST_CHANGES_EXAM" to "Yêu cầu chỉnh sửa đề thi",
        "RELEASE_EXAM" to "Phát hành đề thi",
        "REVOKE_EXAM" to "Thu hồi đề thi",
        "INTEGRITY_MISMATCH" to "Phát hiện sai lệch toàn vẹn đề thi",
        "INTEGRITY_VERIFIED" to "Xác minh toàn vẹn đề thi",
        "UNAUTHORIZED_ACCESS" to "Truy cập trái phép",
        "MAKER_CHECKER_VIOLATION" to "Vi phạm Maker-Checker",
        "SESSION_DISPLACED" to "Thu hồi phiên đăng nhập cũ",
        "DEVICE_MISMATCH_DETECTED" to "Phát hiện lệch thiết bị",
        "MFA_SETUP" to "Thiết lập MFA",
        "MFA_ENABLED" to "Bật xác thực hai lớp (MFA)",
        "MFA_DISABLED" to "Tắt xác thực hai lớp (MFA)",
        "MFA_VERIFY_SUCCESS" to "Xác thực MFA thành công",
        "MFA_VERIFY_FAILED" to "Xác thực MFA thất bại",
        "PROCTOR_ALERT_SENT" to "Gửi cảnh báo giám thị",
        "EXPORT_EXAM_REPORT" to "Xuất báo cáo đề thi",
        "EXPORT_AUDIT_LOG" to "Xuất nhật ký audit",
        "exam:create" to "Cập nhật đề thi",
        "exam:delete" to "Xóa đề thi",
        "exam:generate" to "Sinh đề thi tự động",
        "exam:submit" to "Nộp bài thi",
        "question:create" to "Tạo câu hỏi",
        "question:update" to "Cập nhật câu hỏi",
        "question:delete" to "Xóa câu hỏi",
        "question:import" to "Nhập câu hỏi từ Excel"
    )

    private val resourceLabels: Map<String, String> = mapOf(
        "exam" to "Đề thi",
        "exam_version" to "Phiên bản đề",
        "exam_release" to "Đợt phát hành",
        "exam_question" to "Câu hỏi đề thi",
        "question" to "Câu hỏi",
        "user" to "Người dùng",
        "permission" to "Phân quyền",
        "auth" to "Xác thực"
    )

    /**
     * Trả về mô tả chính của bản ghi audit:
     * ưu tiên `description` do server sinh; nếu bản ghi cũ (`description` null/rỗng)
     * thì fallback sang nhãn tiếng Việt của `action`.
     */
    fun displayTitle(item: AuditLogResponse): String {
        val desc = item.description?.trim()
        if (!desc.isNullOrEmpty()) {
            return desc
        }
        return actionLabel(item.action)
    }

    fun actionLabel(action: String?): String {
        val key = action?.trim().orEmpty()
        if (key.isEmpty()) return "Thao tác hệ thống"
        return actionLabels[key] ?: key
    }

    fun resourceLabel(resourceType: String?, resourceId: Long?): String? {
        val typeKey = resourceType?.trim()?.lowercase().orEmpty()
        if (typeKey.isEmpty()) {
            return resourceId?.let { "#$it" }
        }
        val label = resourceLabels[typeKey] ?: resourceType!!.trim()
        return if (resourceId != null) "$label #$resourceId" else label
    }

    fun resultLabel(result: String?): String {
        return when (result?.trim()?.lowercase()) {
            "allow" -> "Cho phép"
            "deny" -> "Từ chối"
            "error" -> "Lỗi"
            else -> "Khác"
        }
    }
}
