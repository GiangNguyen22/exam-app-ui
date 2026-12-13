package com.internalexam.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.internalexam.data.SessionManager
import com.internalexam.data.auth.toAppRole
import com.internalexam.data.network.ApiClient
import com.internalexam.data.network.ApiResponse
import com.internalexam.data.network.LoginRequest
import com.internalexam.model.mock.Role
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val userRole: Role? = null,
    val mfaRequired: Boolean = false,
    val mfaChallengeToken: String? = null
)

class AuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun checkActiveSession(onResult: () -> Unit) {
        viewModelScope.launch {
            val authorization = SessionManager.authorizationHeader()
            if (authorization != null && SessionManager.hasActiveSession()) {
                runCatching { ApiClient.getCurrentUser(authorization) }
                    .onFailure { exception ->
                        if (exception is HttpException && exception.code() in listOf(401, 403)) {
                            SessionManager.clear()
                        }
                    }
            }
            onResult()
        }
    }

    fun login(username: String, password: String, onLoginSuccess: (Role) -> Unit) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng nhập tên đăng nhập và mật khẩu")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val response = ApiClient.login(LoginRequest(username.trim(), password))
                val data = response.data
                if (response.success && data?.mfaRequired == true && !data.mfaChallengeToken.isNullOrBlank()) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        mfaRequired = true,
                        mfaChallengeToken = data.mfaChallengeToken,
                        errorMessage = null
                    )
                    return@launch
                }

                val token = data?.accessToken
                val role = data?.roles.toAppRole()

                if (response.success && !token.isNullOrBlank() && role != null) {
                    SessionManager.saveSession(token, data?.refreshToken, role)
                    _uiState.value = _uiState.value.copy(isLoading = false, userRole = role, mfaRequired = false, mfaChallengeToken = null)
                    onLoginSuccess(role)
                } else if (response.success && !token.isNullOrBlank()) {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = "Tài khoản của bạn chưa được gán vai trò")
                } else {
                    val msg = response.message.ifBlank { "Đăng nhập thất bại" }
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = msg)
                }
            } catch (exception: HttpException) {
                val backendMsg = parseErrorMessage(exception)
                val msg = when (exception.code()) {
                    401, 403 -> backendMsg ?: "Tên đăng nhập hoặc mật khẩu không chính xác"
                    429 -> backendMsg ?: "Quá nhiều yêu cầu. Vui lòng thử lại sau 1 phút."
                    else -> backendMsg ?: "Đăng nhập thất bại. Vui lòng thử lại sau."
                }
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = msg)
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Không thể đăng nhập lúc này. Vui lòng kiểm tra kết nối."
                )
            }
        }
    }

    fun verifyMfaLogin(otpCode: String, onLoginSuccess: (Role) -> Unit) {
        val challengeToken = _uiState.value.mfaChallengeToken
        if (challengeToken.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(mfaRequired = false, errorMessage = "Phiên MFA đã hết hạn. Vui lòng đăng nhập lại.")
            return
        }
        if (otpCode.trim().length != 6) {
            _uiState.value = _uiState.value.copy(errorMessage = "Vui lòng nhập đủ 6 chữ số mã OTP.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val response = ApiClient.verifyMfaLogin(challengeToken, otpCode.trim())
                val data = response.data
                val token = data?.accessToken
                val role = data?.roles.toAppRole()
                if (response.success && !token.isNullOrBlank() && role != null) {
                    SessionManager.saveSession(token, data?.refreshToken, role)
                    _uiState.value = _uiState.value.copy(isLoading = false, userRole = role, mfaRequired = false, mfaChallengeToken = null)
                    onLoginSuccess(role)
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = response.message.ifBlank { "Xác thực OTP thất bại." }
                    )
                }
            } catch (exception: HttpException) {
                val msg = when (exception.code()) {
                    401 -> "Mã OTP không chính xác hoặc đã hết hạn."
                    429 -> "Quá nhiều yêu cầu. Vui lòng thử lại sau 1 phút."
                    else -> "Xác thực OTP thất bại (mã ${exception.code()})."
                }
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = msg)
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Không thể xác thực OTP lúc này. Vui lòng kiểm tra kết nối."
                )
            }
        }
    }

    fun cancelMfaChallenge() {
        _uiState.value = _uiState.value.copy(mfaRequired = false, mfaChallengeToken = null, errorMessage = null)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    private fun parseErrorMessage(exception: HttpException): String? {
        return runCatching {
            val body = exception.response()?.errorBody()?.string().orEmpty()
            if (body.isBlank()) return@runCatching null
            Gson().fromJson(body, ApiResponse::class.java)?.message?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }
}
