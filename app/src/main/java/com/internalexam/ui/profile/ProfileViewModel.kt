package com.internalexam.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.internalexam.data.SessionManager
import com.internalexam.data.network.ApiClient
import com.internalexam.data.network.MfaSetupResponse
import com.internalexam.data.network.UserProfileResponse
import com.internalexam.ui.exam.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

class ProfileViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<UserProfileResponse>>(UiState.Loading)
    val uiState: StateFlow<UiState<UserProfileResponse>> = _uiState.asStateFlow()

    private val _mfaSetup = MutableStateFlow<MfaSetupResponse?>(null)
    val mfaSetup: StateFlow<MfaSetupResponse?> = _mfaSetup.asStateFlow()

    private val _mfaBusy = MutableStateFlow(false)
    val mfaBusy: StateFlow<Boolean> = _mfaBusy.asStateFlow()

    private val _mfaMessage = MutableStateFlow<String?>(null)
    val mfaMessage: StateFlow<String?> = _mfaMessage.asStateFlow()

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            val authorization = SessionManager.authorizationHeader()
            if (authorization == null) {
                _uiState.value = UiState.Error("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.")
                return@launch
            }

            try {
                val response = ApiClient.getCurrentUser(authorization)
                val profile = response.data
                if (response.success && profile != null) {
                    _uiState.value = UiState.Success(profile)
                } else {
                    val msg = response.message.ifBlank { "Không thể tải thông tin cá nhân." }
                    _uiState.value = UiState.Error(msg)
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error("Không thể kết nối đến máy chủ. Vui lòng kiểm tra mạng.")
            }
        }
    }

    fun startMfaSetup() {
        val auth = SessionManager.authorizationHeader() ?: return
        viewModelScope.launch {
            _mfaBusy.value = true
            _mfaMessage.value = null
            try {
                val res = ApiClient.setupMfa(auth)
                if (res.success && res.data != null) {
                    _mfaSetup.value = res.data
                } else {
                    _mfaMessage.value = res.message.ifBlank { "Không thể khởi tạo 2FA." }
                }
            } catch (e: HttpException) {
                _mfaMessage.value = if (e.code() == 403) "2FA chỉ áp dụng cho ADMIN và APPROVER." else "Lỗi khởi tạo 2FA (${e.code()})."
            } catch (e: Exception) {
                _mfaMessage.value = "Không thể kết nối máy chủ để thiết lập 2FA."
            } finally {
                _mfaBusy.value = false
            }
        }
    }

    fun confirmMfa(code: String) {
        val auth = SessionManager.authorizationHeader() ?: return
        viewModelScope.launch {
            _mfaBusy.value = true
            _mfaMessage.value = null
            try {
                val res = ApiClient.confirmMfa(auth, code.trim())
                if (res.success) {
                    _mfaSetup.value = null
                    _mfaMessage.value = "Đã bật bảo mật 2 lớp (TOTP 2FA) thành công!"
                    loadProfile()
                } else {
                    _mfaMessage.value = res.message.ifBlank { "Mã OTP không hợp lệ." }
                }
            } catch (e: HttpException) {
                _mfaMessage.value = if (e.code() == 401) "Mã OTP không chính xác." else "Xác nhận 2FA thất bại (${e.code()})."
            } catch (e: Exception) {
                _mfaMessage.value = "Không thể kết nối máy chủ."
            } finally {
                _mfaBusy.value = false
            }
        }
    }

    fun disableMfa(code: String) {
        val auth = SessionManager.authorizationHeader() ?: return
        viewModelScope.launch {
            _mfaBusy.value = true
            _mfaMessage.value = null
            try {
                val res = ApiClient.disableMfa(auth, code.trim())
                if (res.success) {
                    _mfaSetup.value = null
                    _mfaMessage.value = "Đã tắt 2FA."
                    loadProfile()
                } else {
                    _mfaMessage.value = res.message.ifBlank { "Không thể tắt 2FA." }
                }
            } catch (e: HttpException) {
                _mfaMessage.value = if (e.code() == 401) "Mã OTP không chính xác." else "Tắt 2FA thất bại (${e.code()})."
            } catch (e: Exception) {
                _mfaMessage.value = "Không thể kết nối máy chủ."
            } finally {
                _mfaBusy.value = false
            }
        }
    }
}
