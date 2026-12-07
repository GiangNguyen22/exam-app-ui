package com.internalexam.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.internalexam.data.SessionManager
import com.internalexam.data.network.ApiClient
import com.internalexam.data.network.AuditLogResponse
import com.internalexam.data.network.StudentGroupResponse
import com.internalexam.data.network.UserCreateRequest
import com.internalexam.data.network.UserProfileResponse
import com.internalexam.data.report.LocalReportExporter
import com.internalexam.ui.exam.UiState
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

    fun toggleUserLock(user: UserProfileResponse) {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader() ?: return@launch
            try {
                if (user.status == "LOCKED" || user.status == "INACTIVE") {
                    ApiClient.unlockUser(auth, user.id)
                } else {
                    ApiClient.lockUser(auth, user.id)
                }
                loadUsers()
            } catch (_: Exception) {}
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
