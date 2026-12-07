package com.internalexam.data

object ExamWorkflowStatus {
    const val DRAFT = "DRAFT"
    const val SUBMITTED = "SUBMITTED"
    const val IN_REVIEW = "IN_REVIEW"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val CHANGES_REQUESTED = "CHANGES_REQUESTED"
    const val SCHEDULED = "SCHEDULED"
    const val RELEASED = "RELEASED"
    const val CLOSED = "CLOSED"
    const val REVOKED = "REVOKED"

    fun isEditable(status: String?): Boolean {
        val normalized = status?.trim()?.uppercase()
        return normalized.isNullOrEmpty() || normalized == DRAFT || normalized == CHANGES_REQUESTED
    }

    fun isReleasable(status: String?): Boolean {
        val normalized = status?.trim()?.uppercase()
        return normalized == APPROVED || normalized == SCHEDULED || normalized == RELEASED
    }
}

object AppConstants {
    const val MIN_REJECTION_COMMENT_LENGTH = 10
    const val MIN_REVOKE_REASON_LENGTH = 5
    const val MIN_SPLIT_SCREEN_WIDTH_RATIO = 0.72f
    const val MIN_SPLIT_SCREEN_HEIGHT_RATIO = 0.65f
    const val BASE64_ENC_PREFIX = "ENC_V1:"
    const val HEADER_DEVICE_ID = "X-Device-Id"
    const val MIN_DEVICE_ID_LENGTH = 16

    const val ERR_REJECTION_COMMENT_TOO_SHORT =
        "Vui lòng nhập lý do từ chối / yêu cầu sửa tối thiểu $MIN_REJECTION_COMMENT_LENGTH ký tự."
    const val ERR_REVOKE_REASON_TOO_SHORT =
        "Vui lòng nhập lý do thu hồi tối thiểu $MIN_REVOKE_REASON_LENGTH ký tự."

    const val MSG_LOGIN_REQUIRED = "Vui lòng đăng nhập lại."
    const val MSG_OFFLINE_DEMO_APPROVER = "Backend offline — Đang hiển thị dữ liệu mẫu để demo quy trình phê duyệt."
    const val MSG_OFFLINE_DEMO_RELEASE = "Backend offline — Đang sử dụng dữ liệu mẫu cho phát hành đề thi."
    const val MSG_CLIPBOARD_CLEARED = "Bộ nhớ tạm đã được làm sạch để bảo vệ nội dung đề thi."
    const val MSG_SCREENSHOT_WARNING = "Cảnh báo bảo mật: Phát hiện thao tác chụp màn hình và đã ghi nhận sự kiện giám sát."
    const val MSG_SPLIT_SCREEN_WARNING = "Cảnh báo bảo mật: Không sử dụng chế độ chia đôi màn hình khi đang thi."
    const val MSG_KIOSK_EXIT_WARNING = "Cảnh báo bảo mật: Phát hiện thoát chế độ khóa màn hình thi (Lock Task Mode)."
    const val MSG_DEVICE_MISMATCH = "Phiên làm bài đã được gắn với một thiết bị khác. Không thể truy cập từ thiết bị này."
}
