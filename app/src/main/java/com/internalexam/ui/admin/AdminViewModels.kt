package com.internalexam.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.internalexam.data.SessionManager
import com.internalexam.data.network.ApiClient
import com.internalexam.data.network.AuditLogResponse
import com.internalexam.data.network.PermissionResponse
import com.internalexam.data.network.RolePermissionsUpdateRequest
import com.internalexam.data.network.RoleResponse
import com.internalexam.data.network.StudentGroupResponse
import com.internalexam.data.network.UserCreateRequest
import com.internalexam.data.network.UserProfileResponse
import com.internalexam.data.report.LocalReportExporter
import com.internalexam.ui.exam.UiState
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class UserManagementViewModel : ViewModel() {

    private val _usersState = MutableStateFlow<UiState<List<UserProfileResponse>>>(UiState.Loading)
    val usersState: StateFlow<UiState<List<UserProfileResponse>>> = _usersState.asStateFlow()

    fun loadUsers() {
        viewModelScope.launch {
            _usersState.value = UiState.Loading
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _usersState.value = UiState.Error("Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val users = ApiClient.getUsers(auth).data.orEmpty()
                _usersState.value = UiState.Success(users)
            } catch (e: Exception) {
                _usersState.value = UiState.Error("Không tải được danh sách người dùng.")
            }
        }
    }

    fun createUser(request: UserCreateRequest, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader() ?: return@launch
            try {
                ApiClient.createUser(auth, request)
                loadUsers()
                onComplete(true)
            } catch (e: Exception) {
                onComplete(false)
            }
        }
    }

    fun toggleUserLock(user: UserProfileResponse, onResult: (String) -> Unit = {}) {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader() ?: return@launch
            try {
                val shouldUnlock = user.status == "LOCKED" || user.status == "INACTIVE"
                val response = if (shouldUnlock) {
                    ApiClient.unlockUser(auth, user.id)
                } else {
                    ApiClient.lockUser(auth, user.id)
                }
                val updated = response.data
                val currentState = _usersState.value
                if (updated != null && currentState is UiState.Success) {
                    _usersState.value = UiState.Success(
                        currentState.data.map { if (it.id == updated.id) updated else it }
                    )
                } else {
                    loadUsers()
                }
                val msg = if (shouldUnlock) {
                    "Đã mở khóa tài khoản @${user.username}"
                } else {
                    "Đã khóa tài khoản @${user.username}"
                }
                onResult(msg)
            } catch (e: HttpException) {
                val msg = if (e.code() == 400) {
                    "Không thể tự khóa tài khoản đang đăng nhập."
                } else {
                    "Thao tác thất bại (HTTP ${e.code()})."
                }
                onResult(msg)
            } catch (_: Exception) {
                onResult("Không thể kết nối máy chủ.")
            }
        }
    }
}

class AdminAuditLogViewModel : ViewModel() {

    private val _logsState = MutableStateFlow<UiState<List<AuditLogResponse>>>(UiState.Loading)
    val logsState: StateFlow<UiState<List<AuditLogResponse>>> = _logsState.asStateFlow()

    private val _exporting = MutableStateFlow(false)
    val exporting: StateFlow<Boolean> = _exporting.asStateFlow()

    fun loadLogs(action: String? = null, resourceType: String? = null) {
        viewModelScope.launch {
            _logsState.value = UiState.Loading
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _logsState.value = UiState.Error("Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val logs = ApiClient.getAuditLogs(
                    authorization = auth,
                    action = action,
                    resourceType = resourceType
                ).data.orEmpty()
                _logsState.value = UiState.Success(logs)
            } catch (e: Exception) {
                _logsState.value = UiState.Error("Không tải được nhật ký hệ thống.")
            }
        }
    }

    fun exportAuditLogs(
        isExcel: Boolean,
        action: String?,
        resourceType: String?,
        onComplete: (Result<ByteArray>) -> Unit
    ) {
        viewModelScope.launch {
            _exporting.value = true
            try {
                val auth = SessionManager.authorizationHeader()
                val bytes = if (auth == null) {
                    exportLocally(isExcel, action, resourceType)
                } else {
                    try {
                        if (isExcel) {
                            ApiClient.exportAuditLogsExcel(auth, action, resourceType)
                        } else {
                            ApiClient.exportAuditLogsPdf(auth, action, resourceType)
                        }
                    } catch (_: IOException) {
                        exportLocally(isExcel, action, resourceType)
                    }
                }
                onComplete(Result.success(bytes))
            } catch (e: HttpException) {
                onComplete(Result.failure(Exception("Không có quyền xuất nhật ký audit (${e.code()}).")))
            } catch (e: Exception) {
                onComplete(Result.failure(e))
            } finally {
                _exporting.value = false
            }
        }
    }

    private fun exportLocally(isExcel: Boolean, action: String?, resourceType: String?): ByteArray {
        val currentLogs = (_logsState.value as? UiState.Success)?.data
            ?: throw IllegalStateException("Chưa có dữ liệu nhật ký để xuất ngoại tuyến.")
        return if (isExcel) {
            LocalReportExporter.buildAuditLogsExcelBytes(currentLogs, action, resourceType)
        } else {
            LocalReportExporter.buildAuditLogsPdfBytes(currentLogs, action, resourceType)
        }
    }
}

class AdminGroupViewModel : ViewModel() {

    private val _groupsState = MutableStateFlow<UiState<List<StudentGroupResponse>>>(UiState.Loading)
    val groupsState: StateFlow<UiState<List<StudentGroupResponse>>> = _groupsState.asStateFlow()

    fun loadGroups() {
        viewModelScope.launch {
            _groupsState.value = UiState.Loading
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _groupsState.value = UiState.Error("Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val groups = ApiClient.getGroups(auth).data.orEmpty()
                _groupsState.value = UiState.Success(groups)
            } catch (e: Exception) {
                _groupsState.value = UiState.Error("Không tải được danh sách nhóm/lớp.")
            }
        }
    }
}

data class RbacMatrixData(
    val roles: List<RoleResponse>,
    val permissions: List<PermissionResponse>
)

class AdminRbacViewModel : ViewModel() {

    private val _rbacState = MutableStateFlow<UiState<RbacMatrixData>>(UiState.Loading)
    val rbacState: StateFlow<UiState<RbacMatrixData>> = _rbacState.asStateFlow()

    private val _selectedRoleId = MutableStateFlow<Long?>(null)
    val selectedRoleId: StateFlow<Long?> = _selectedRoleId.asStateFlow()

    private val _draftPermissions = MutableStateFlow<Set<String>>(emptySet())
    val draftPermissions: StateFlow<Set<String>> = _draftPermissions.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    fun loadMatrix(preferredRoleId: Long? = _selectedRoleId.value) {
        viewModelScope.launch {
            _rbacState.value = UiState.Loading
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _rbacState.value = UiState.Error("Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val (roles, permissions) = coroutineScope {
                    val rolesDeferred = async { ApiClient.getRoles(auth).data.orEmpty() }
                    val permissionsDeferred = async { ApiClient.getPermissions(auth).data.orEmpty() }
                    rolesDeferred.await() to permissionsDeferred.await()
                }
                val sortedRoles = sortRoles(roles)
                _rbacState.value = UiState.Success(RbacMatrixData(sortedRoles, permissions))
                val targetRole = sortedRoles.firstOrNull { it.id == preferredRoleId } ?: sortedRoles.firstOrNull()
                _selectedRoleId.value = targetRole?.id
                _draftPermissions.value = targetRole?.permissions.orEmpty().toSet()
            } catch (e: HttpException) {
                val msg = if (e.code() == 403) {
                    "Tài khoản hiện tại không có quyền quản lý phân quyền (rbac:manage)."
                } else {
                    "Không tải được ma trận RBAC (HTTP ${e.code()})."
                }
                _rbacState.value = UiState.Error(msg)
            } catch (_: IOException) {
                _rbacState.value = UiState.Error("Không thể kết nối máy chủ để tải ma trận phân quyền.")
            } catch (_: Exception) {
                _rbacState.value = UiState.Error("Đã xảy ra lỗi khi tải cấu hình phân quyền.")
            }
        }
    }

    fun selectRole(roleId: Long) {
        val current = (_rbacState.value as? UiState.Success)?.data ?: return
        val role = current.roles.firstOrNull { it.id == roleId } ?: return
        _selectedRoleId.value = role.id
        _draftPermissions.value = role.permissions.orEmpty().toSet()
    }

    fun togglePermission(permissionName: String) {
        val updated = _draftPermissions.value.toMutableSet()
        if (!updated.add(permissionName)) {
            updated.remove(permissionName)
        }
        _draftPermissions.value = updated
    }

    fun setGroupEnabled(permissionNames: List<String>, enabled: Boolean) {
        val updated = _draftPermissions.value.toMutableSet()
        if (enabled) {
            updated.addAll(permissionNames)
        } else {
            updated.removeAll(permissionNames.toSet())
        }
        _draftPermissions.value = updated
    }

    fun resetDraft() {
        val current = (_rbacState.value as? UiState.Success)?.data ?: return
        val role = current.roles.firstOrNull { it.id == _selectedRoleId.value } ?: return
        _draftPermissions.value = role.permissions.orEmpty().toSet()
    }

    fun savePermissions(onResult: (Boolean, String) -> Unit) {
        val current = (_rbacState.value as? UiState.Success)?.data ?: return
        val roleId = _selectedRoleId.value ?: return
        val auth = SessionManager.authorizationHeader()
        if (auth == null) {
            onResult(false, "Phiên đăng nhập đã hết hạn.")
            return
        }

        viewModelScope.launch {
            _saving.value = true
            try {
                val payload = RolePermissionsUpdateRequest(_draftPermissions.value.sorted())
                val updatedRole = ApiClient.updateRolePermissions(auth, roleId, payload).data
                if (updatedRole != null) {
                    val updatedRoles = current.roles.map { if (it.id == updatedRole.id) updatedRole else it }
                    _rbacState.value = UiState.Success(current.copy(roles = updatedRoles))
                    _draftPermissions.value = updatedRole.permissions.orEmpty().toSet()
                    onResult(
                        true,
                        "Đã lưu ${updatedRole.permissions?.size ?: 0} quyền cho vai trò ${updatedRole.name}."
                    )
                } else {
                    loadMatrix(roleId)
                    onResult(true, "Đã cập nhật phân quyền thành công.")
                }
            } catch (e: HttpException) {
                onResult(false, "Lưu thất bại (HTTP ${e.code()}).")
            } catch (_: IOException) {
                onResult(false, "Mất kết nối máy chủ khi lưu phân quyền.")
            } catch (_: Exception) {
                onResult(false, "Không thể cập nhật phân quyền.")
            } finally {
                _saving.value = false
            }
        }
    }

    private fun sortRoles(roles: List<RoleResponse>): List<RoleResponse> {
        val order = listOf("ADMIN", "TEACHER", "APPROVER", "STUDENT")
        return roles.sortedWith(compareBy({
            val idx = order.indexOf(it.name.uppercase())
            if (idx >= 0) idx else Int.MAX_VALUE
        }, { it.name }))
    }
}
