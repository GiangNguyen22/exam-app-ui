package com.internalexam.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.internalexam.data.network.AuditLogResponse
import com.internalexam.data.network.PermissionResponse
import com.internalexam.data.network.RoleResponse
import com.internalexam.data.network.UserCreateRequest
import com.internalexam.data.network.UserProfileResponse
import com.internalexam.model.mock.Role
import com.internalexam.ui.theme.AppAmber
import com.internalexam.ui.theme.AppBlue
import com.internalexam.ui.theme.AppCardBorder
import com.internalexam.ui.theme.AppIndigo
import com.internalexam.ui.theme.AppMint
import com.internalexam.ui.theme.AppMuted
import com.internalexam.ui.theme.AppRed
import com.internalexam.ui.theme.AppSurface
import com.internalexam.ui.theme.AppText

@Composable
fun AuditLogCard(item: AuditLogResponse) {
    val badgeColor = when (item.result?.trim()?.lowercase()) {
        "allow" -> AppMint
        "deny" -> AppRed
        "error" -> AppAmber
        else -> AppMuted
    }
    val title = AuditLogFormatter.displayTitle(item)
    val resourceLabel = AuditLogFormatter.resourceLabel(item.resourceType, item.resourceId)
    val actorText = item.username?.takeIf { it.isNotBlank() } ?: "Hệ thống"
    val metadataLine = buildString {
        append("Thực hiện bởi: ")
        append(actorText)
        if (resourceLabel != null) {
            append(" · ")
            append(resourceLabel)
        }
    }
    val reasonText = item.reason?.trim()?.takeIf { it.isNotEmpty() }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppCardBorder, MaterialTheme.shapes.large)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = AuditLogFormatter.resultLabel(item.result),
                        color = badgeColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .background(badgeColor.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Default.History, null, tint = AppIndigo, modifier = Modifier.size(16.dp))
                }
                Text(formatAuditTime(item.createdAt), color = AppMuted, style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(8.dp))
            Text(title, fontWeight = FontWeight.Bold, color = AppText, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(4.dp))
            Text(metadataLine, color = AppMuted, style = MaterialTheme.typography.bodyMedium)
            if (reasonText != null) {
                Spacer(Modifier.height(4.dp))
                Text("Lý do / chi tiết: $reasonText", color = AppMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun CreateUserDialog(
    loading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (UserCreateRequest) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
    var employeeCode by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text("Tạo tài khoản mới", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Tên đăng nhập") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Mật khẩu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Họ và tên") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = studentId,
                    onValueChange = { studentId = it },
                    label = { Text("Mã học sinh (nếu có)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (username.isNotBlank() && password.isNotBlank() && fullName.isNotBlank()) {
                        onConfirm(
                            UserCreateRequest(
                                username = username.trim(),
                                password = password.trim(),
                                fullName = fullName.trim(),
                                email = email.blankToNull(),
                                phone = phone.blankToNull(),
                                studentId = studentId.blankToNull(),
                                employeeCode = employeeCode.blankToNull()
                            )
                        )
                    }
                },
                enabled = username.isNotBlank() && password.isNotBlank() && fullName.isNotBlank() && !loading
            ) {
                if (loading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Tạo mới", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !loading) {
                Text("Hủy")
            }
        }
    )
}

@Composable
fun AssignRolesDialog(
    user: UserProfileResponse,
    loading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val currentRoles = remember(user) { user.roles.orEmpty().toMutableSet() }
    val allRoles = listOf("ROLE_ADMIN", "ROLE_APPROVER", "ROLE_TEACHER", "ROLE_STUDENT")

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        title = { Text("Phân vai trò: ${user.displayName()}", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                allRoles.forEach { role ->
                    val isChecked = role in currentRoles
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                if (checked) currentRoles.add(role) else currentRoles.remove(role)
                            },
                            colors = CheckboxDefaults.colors(checkedColor = AppIndigo)
                        )
                        Text(
                            when (role) {
                                "ROLE_ADMIN" -> "Quản trị viên"
                                "ROLE_APPROVER" -> "Người phê duyệt"
                                "ROLE_TEACHER" -> "Giáo viên"
                                "ROLE_STUDENT" -> "Học sinh"
                                else -> role
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(currentRoles.toList()) },
                enabled = !loading
            ) {
                if (loading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Lưu thay đổi", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !loading) {
                Text("Hủy")
            }
        }
    )
}

@Composable
fun RoleSelector(
    selectedRoles: Set<Role>,
    loading: Boolean,
    onToggleRole: (Role) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Role.values().toList().chunked(2).forEach { rowRoles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowRoles.forEach { role ->
                    val isSelected = role in selectedRoles
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = if (isSelected) AppIndigo else AppSurface),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, AppCardBorder, MaterialTheme.shapes.medium)
                    ) {
                        TextButton(
                            onClick = { onToggleRole(role) },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                role.label(),
                                color = if (isSelected) AppSurface else AppText,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

fun rbacRoleAccent(roleName: String): Color = when (roleName.uppercase()) {
    "ADMIN" -> AppRed
    "TEACHER" -> AppIndigo
    "APPROVER" -> AppMint
    "STUDENT" -> AppBlue
    else -> AppIndigo
}

fun rbacRoleDisplayName(roleName: String): String = when (roleName.uppercase()) {
    "ADMIN" -> "Quản trị viên (ADMIN)"
    "TEACHER" -> "Giảng viên (TEACHER)"
    "APPROVER" -> "Kiểm duyệt viên (APPROVER)"
    "STUDENT" -> "Thí sinh (STUDENT)"
    else -> roleName
}

private data class RbacGroupMeta(
    val title: String,
    val icon: ImageVector,
    val accent: Color
)

private fun rbacGroupMeta(prefix: String): RbacGroupMeta = when (prefix.lowercase()) {
    "exam" -> RbacGroupMeta("Đề thi, Phê duyệt & Phát hành", Icons.AutoMirrored.Filled.Assignment, AppIndigo)
    "question" -> RbacGroupMeta("Ngân hàng câu hỏi", Icons.Default.Quiz, AppBlue)
    "user" -> RbacGroupMeta("Quản lý người dùng", Icons.Default.People, AppMint)
    "audit" -> RbacGroupMeta("Nhật ký kiểm toán (Audit)", Icons.Default.History, AppAmber)
    "rbac" -> RbacGroupMeta("Quản trị phân quyền RBAC", Icons.Default.Security, AppRed)
    else -> RbacGroupMeta("Nhóm quyền khác ($prefix)", Icons.Default.AdminPanelSettings, AppMuted)
}

@Composable
fun RbacRoleSummaryCard(
    role: RoleResponse,
    enabledCount: Int,
    totalCount: Int,
    hasUnsavedChanges: Boolean,
    onReset: () -> Unit
) {
    val accent = rbacRoleAccent(role.name)
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.35f), MaterialTheme.shapes.large)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, null, tint = accent, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = rbacRoleDisplayName(role.name),
                            fontWeight = FontWeight.Bold,
                            color = AppText,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = role.description?.takeIf { it.isNotBlank() } ?: "Vai trò hệ thống",
                            color = AppMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$enabledCount/$totalCount quyền",
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .background(accent.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            if (hasUnsavedChanges) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppAmber.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bạn có thay đổi chưa lưu cho vai trò này.",
                        color = AppAmber,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onReset) {
                        Text("Khôi phục", color = AppIndigo, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun RbacPermissionGroupCard(
    groupKey: String,
    permissions: List<PermissionResponse>,
    enabledPermissions: Set<String>,
    enabled: Boolean,
    onTogglePermission: (String) -> Unit,
    onToggleGroup: (List<String>, Boolean) -> Unit
) {
    val meta = rbacGroupMeta(groupKey)
    val groupNames = permissions.map { it.name }
    val activeInGroup = permissions.count { it.name in enabledPermissions }
    val allEnabled = permissions.isNotEmpty() && activeInGroup == permissions.size

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppCardBorder, MaterialTheme.shapes.large)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(meta.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(meta.icon, null, tint = meta.accent, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = meta.title,
                            fontWeight = FontWeight.Bold,
                            color = AppText,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Đã bật $activeInGroup/${permissions.size}",
                            color = AppMuted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                TextButton(
                    onClick = { onToggleGroup(groupNames, !allEnabled) },
                    enabled = enabled
                ) {
                    Text(
                        text = if (allEnabled) "Bỏ hết" else "Chọn hết",
                        color = meta.accent,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            permissions.forEachIndexed { index, permission ->
                val isChecked = permission.name in enabledPermissions
                if (index > 0) {
                    HorizontalDivider(color = AppCardBorder.copy(alpha = 0.6f))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isChecked) meta.accent.copy(alpha = 0.05f) else Color.Transparent)
                        .clickable(enabled = enabled) { onTogglePermission(permission.name) }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = permission.description?.takeIf { it.isNotBlank() } ?: permission.name,
                            color = AppText,
                            fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = permission.name,
                            color = if (isChecked) meta.accent else AppMuted,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Switch(
                        checked = isChecked,
                        onCheckedChange = { onTogglePermission(permission.name) },
                        enabled = enabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AppSurface,
                            checkedTrackColor = meta.accent
                        )
                    )
                }
            }
        }
    }
}
