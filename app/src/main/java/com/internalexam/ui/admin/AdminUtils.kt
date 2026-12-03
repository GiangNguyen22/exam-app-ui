package com.internalexam.ui.admin

import androidx.compose.ui.graphics.vector.ImageVector
import com.internalexam.data.network.RoleResponse
import com.internalexam.data.network.StudentGroupResponse
import com.internalexam.data.network.UserProfileResponse
import com.internalexam.model.mock.Role

data class AdminAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

fun Role.label(): String {
    return when (this) {
        Role.ADMIN -> "Quản trị viên"
        Role.APPROVER -> "Người phê duyệt"
        Role.TEACHER -> "Giáo viên"
        Role.STUDENT -> "Học sinh"
    }
}

fun RoleResponse.displayRoleName(): String {
    return when (name) {
        "ROLE_ADMIN", "ADMIN" -> "Quản trị viên"
        "ROLE_APPROVER", "APPROVER" -> "Người phê duyệt"
        "ROLE_TEACHER", "TEACHER" -> "Giáo viên"
        "ROLE_STUDENT", "STUDENT" -> "Học sinh"
        else -> name
    }
}

fun String.permissionGroup(): String {
    return this.substringBefore(":").uppercase()
}

fun String.permissionGroupLabel(): String {
    return when (this.permissionGroup()) {
        "USER" -> "Quản lý người dùng"
        "EXAM" -> "Quản lý đề thi"
        "QUESTION" -> "Quản lý câu hỏi"
        "REPORT" -> "Thống kê báo cáo"
        "AUDIT" -> "Nhật ký hệ thống"
        else -> this.permissionGroup()
    }
}

fun UserProfileResponse.displayName(): String {
    return fullName.takeIf { it.isNotBlank() } ?: username
}

fun UserProfileResponse.identityCode(): String {
    return studentId.orEmpty().ifBlank { employeeCode.orEmpty() }
}

fun UserProfileResponse.statusLabel(): String {
    return if (status == "LOCKED" || status == "INACTIVE") "Đã khóa" else "Đang hoạt động"
}

fun formatAuditTime(value: String?): String {
    return value?.takeIf { it.isNotBlank() }?.replace("T", " ")?.take(19) ?: "--"
}

fun String.isValidEmailLike(): Boolean {
    val trimmed = this.trim()
    return trimmed.contains("@") && trimmed.indexOf("@") > 0 && trimmed.indexOf("@") < trimmed.length - 1
}

fun String.blankToNull(): String? {
    return this.trim().ifBlank { null }
}

fun StudentGroupResponse.displayInfo(): String {
    return "$name (${memberCount ?: 0} HS)"
}
