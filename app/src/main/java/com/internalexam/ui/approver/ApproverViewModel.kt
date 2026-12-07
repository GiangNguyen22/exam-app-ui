package com.internalexam.ui.approver

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.internalexam.data.AppConstants
import com.internalexam.data.ExamWorkflowStatus
import com.internalexam.data.SessionManager
import com.internalexam.data.network.ApiClient
import com.internalexam.data.network.ExamApprovalResponse
import com.internalexam.data.network.ExamIntegrityVerifyResponse
import com.internalexam.data.network.ExamResponse
import com.internalexam.data.network.ExamReviewDetailResponse
import com.internalexam.model.mock.MockData
import com.internalexam.ui.exam.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class ApproverViewModel : ViewModel() {

    private val _pendingExamsState = MutableStateFlow<UiState<List<ExamResponse>>>(UiState.Loading)
    val pendingExamsState: StateFlow<UiState<List<ExamResponse>>> = _pendingExamsState.asStateFlow()

    private val _reviewDetailState = MutableStateFlow<UiState<ExamReviewDetailResponse>>(UiState.Loading)
    val reviewDetailState: StateFlow<UiState<ExamReviewDetailResponse>> = _reviewDetailState.asStateFlow()

    private val _integrityResult = MutableStateFlow<ExamIntegrityVerifyResponse?>(null)
    val integrityResult: StateFlow<ExamIntegrityVerifyResponse?> = _integrityResult.asStateFlow()

    private val _offlineFallback = MutableStateFlow(false)
    val offlineFallback: StateFlow<Boolean> = _offlineFallback.asStateFlow()

    private val _actionInProgress = MutableStateFlow(false)
    val actionInProgress: StateFlow<Boolean> = _actionInProgress.asStateFlow()

    fun loadPendingExams() {
        viewModelScope.launch {
            _pendingExamsState.value = UiState.Loading
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _offlineFallback.value = true
                _pendingExamsState.value = UiState.Success(MockData.pendingApprovalExams)
                return@launch
            }
            try {
                val res = ApiClient.getPendingApprovals(auth)
                if (res.success) {
                    _offlineFallback.value = false
                    _pendingExamsState.value = UiState.Success(res.data.orEmpty())
                } else {
                    _pendingExamsState.value = UiState.Error(res.message.ifBlank { "Không tải được danh sách chờ duyệt." })
                }
            } catch (_: IOException) {
                _offlineFallback.value = true
                _pendingExamsState.value = UiState.Success(MockData.pendingApprovalExams)
            } catch (e: HttpException) {
                val msg = if (e.code() == 403) {
                    "Tài khoản không có quyền kiểm duyệt đề thi."
                } else {
                    "Lỗi máy chủ (${e.code()}) khi tải danh sách chờ duyệt."
                }
                _pendingExamsState.value = UiState.Error(msg)
            } catch (e: Exception) {
                _pendingExamsState.value = UiState.Error("Không tải được danh sách chờ duyệt: ${e.localizedMessage ?: "Lỗi không xác định"}")
            }
        }
    }

    fun loadReviewDetail(examId: Long) {
        viewModelScope.launch {
            _reviewDetailState.value = UiState.Loading
            _integrityResult.value = null
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _offlineFallback.value = true
                _reviewDetailState.value = UiState.Success(MockData.mockReviewDetail(examId))
                return@launch
            }
            try {
                val res = ApiClient.getExamReviewDetail(auth, examId)
                if (res.success && res.data != null) {
                    _offlineFallback.value = false
                    _reviewDetailState.value = UiState.Success(res.data)
                } else {
                    _reviewDetailState.value = UiState.Error(res.message.ifBlank { "Không tải được chi tiết đề thi." })
                }
            } catch (_: IOException) {
                _offlineFallback.value = true
                _reviewDetailState.value = UiState.Success(MockData.mockReviewDetail(examId))
            } catch (e: HttpException) {
                _reviewDetailState.value = UiState.Error(mapHttpError(e, "Không tải được chi tiết đề thi."))
            } catch (e: Exception) {
                _reviewDetailState.value = UiState.Error("Lỗi tải chi tiết đề thi: ${e.localizedMessage ?: "Lỗi không xác định"}")
            }
        }
    }

    fun startReview(examId: Long, comment: String? = null, onComplete: (Boolean, String?) -> Unit) {
        performApprovalAction(onComplete) { auth ->
            val res = ApiClient.startExamReview(auth, examId, comment)
            res.success to res.message
        }
    }

    fun approveExam(examId: Long, comment: String? = null, otpCode: String? = null, onComplete: (Boolean, String?) -> Unit) {
        performApprovalAction(onComplete) { auth ->
            val res = ApiClient.approveExam(auth, examId, comment, otpCode)
            res.success to res.message
        }
    }

    fun requestChanges(examId: Long, comment: String, onComplete: (Boolean, String?) -> Unit) {
        val trimmed = comment.trim()
        if (trimmed.length < AppConstants.MIN_REJECTION_COMMENT_LENGTH) {
            onComplete(false, AppConstants.ERR_REJECTION_COMMENT_TOO_SHORT)
            return
        }
        performApprovalAction(onComplete) { auth ->
            val res = ApiClient.requestExamChanges(auth, examId, trimmed)
            res.success to res.message
        }
    }

    fun rejectExam(examId: Long, comment: String, onComplete: (Boolean, String?) -> Unit) {
        val trimmed = comment.trim()
        if (trimmed.length < AppConstants.MIN_REJECTION_COMMENT_LENGTH) {
            onComplete(false, AppConstants.ERR_REJECTION_COMMENT_TOO_SHORT)
            return
        }
        performApprovalAction(onComplete) { auth ->
            val res = ApiClient.rejectExam(auth, examId, trimmed)
            res.success to res.message
        }
    }

    fun verifyIntegrity(examId: Long, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _actionInProgress.value = true
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _actionInProgress.value = false
                applyOfflineVerifyIntegrity(examId, onComplete)
                return@launch
            }
            try {
                val res = ApiClient.verifyExamIntegrity(auth, examId)
                _actionInProgress.value = false
                if (res.success && res.data != null) {
                    _integrityResult.value = res.data
                    val msg = if (res.data.valid) {
                        "Chữ ký toàn vẹn HMAC-SHA256 hợp lệ."
                    } else {
                        "CẢNH BÁO: Dữ liệu đề thi không khớp chữ ký toàn vẹn!"
                    }
                    onComplete(res.data.valid, msg)
                } else {
                    onComplete(false, res.message.ifBlank { "Không thể xác minh chữ ký toàn vẹn." })
                }
            } catch (_: IOException) {
                _actionInProgress.value = false
                applyOfflineVerifyIntegrity(examId, onComplete)
            } catch (e: HttpException) {
                _actionInProgress.value = false
                onComplete(false, mapHttpError(e, "Không thể xác minh tính toàn vẹn."))
            } catch (e: Exception) {
                _actionInProgress.value = false
                onComplete(false, "Lỗi xác minh: ${e.localizedMessage ?: "Lỗi không xác định"}")
            }
        }
    }

    private fun applyOfflineVerifyIntegrity(examId: Long, onComplete: (Boolean, String?) -> Unit) {
        val detail = (_reviewDetailState.value as? UiState.Success)?.data?.exam
            ?: MockData.mockReviewDetail(examId).exam
        _integrityResult.value = ExamIntegrityVerifyResponse(
            examId = examId,
            versionNo = detail.versionNo ?: 1,
            status = detail.status ?: ExamWorkflowStatus.SUBMITTED,
            integrityTag = "HMAC-SHA256-OFFLINE-PREVIEW",
            valid = true,
            verifiedAt = "Chế độ Offline"
        )
        onComplete(true, "Đã hiển thị trạng thái xác minh mẫu (Offline).")
    }

    private fun performApprovalAction(
        onComplete: (Boolean, String?) -> Unit,
        block: suspend (String) -> Pair<Boolean, String>
    ) {
        viewModelScope.launch {
            _actionInProgress.value = true
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _actionInProgress.value = false
                onComplete(false, "Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val (success, msg) = block(auth)
                _actionInProgress.value = false
                if (success) {
                    loadPendingExams()
                    onComplete(true, msg.ifBlank { null })
                } else {
                    onComplete(false, msg.ifBlank { "Thao tác kiểm duyệt thất bại." })
                }
            } catch (_: IOException) {
                _actionInProgress.value = false
                onComplete(false, "Không có kết nối máy chủ. Không thể gửi quyết định duyệt khi ngoại tuyến.")
            } catch (e: HttpException) {
                _actionInProgress.value = false
                onComplete(false, mapHttpError(e, "Thao tác kiểm duyệt thất bại."))
            } catch (e: Exception) {
                _actionInProgress.value = false
                onComplete(false, "Lỗi hệ thống: ${e.localizedMessage ?: "Lỗi không xác định"}")
            }
        }
    }

    private fun mapHttpError(e: HttpException, fallback: String): String = when (e.code()) {
        403 -> "Bạn không có quyền hoặc không thể tự duyệt đề do chính mình tạo."
        409 -> "Trạng thái đề thi đã thay đổi hoặc không hợp lệ cho thao tác này."
        400 -> "Dữ liệu yêu cầu chưa hợp lệ (kiểm tra lý do từ chối / trạng thái)."
        else -> "$fallback (HTTP ${e.code()})"
    }
}
