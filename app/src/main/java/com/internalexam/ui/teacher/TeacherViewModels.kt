package com.internalexam.ui.teacher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.internalexam.data.AppConstants
import com.internalexam.data.ExamAttemptStore
import com.internalexam.data.SessionManager
import com.internalexam.data.network.ApiClient
import com.internalexam.data.network.ApiResponse
import com.internalexam.data.network.ExamReleaseRequest
import com.internalexam.data.network.ExamReleaseResponse
import com.internalexam.data.network.ExamReportResponse
import com.internalexam.data.network.ExamResponse
import com.internalexam.data.network.ProctoringEventResponse
import com.internalexam.data.network.ProctoringSummaryResponse
import com.internalexam.data.network.QuestionResponse
import com.internalexam.data.network.StudentGroupResponse
import com.internalexam.data.network.SubjectResponse
import com.internalexam.data.network.TopicResponse
import com.internalexam.model.mock.MockData
import com.internalexam.ui.exam.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class TeacherExamViewModel : ViewModel() {

    private val _examsState = MutableStateFlow<UiState<List<ExamResponse>>>(UiState.Loading)
    val examsState: StateFlow<UiState<List<ExamResponse>>> = _examsState.asStateFlow()

    private val _subjectsState = MutableStateFlow<List<SubjectResponse>>(emptyList())
    val subjectsState: StateFlow<List<SubjectResponse>> = _subjectsState.asStateFlow()

    private val _groupsState = MutableStateFlow<List<StudentGroupResponse>>(emptyList())
    val groupsState: StateFlow<List<StudentGroupResponse>> = _groupsState.asStateFlow()

    private val _releasesState = MutableStateFlow<UiState<List<ExamReleaseResponse>>>(UiState.Loading)
    val releasesState: StateFlow<UiState<List<ExamReleaseResponse>>> = _releasesState.asStateFlow()

    private val _releasesOfflineFallback = MutableStateFlow(false)
    val releasesOfflineFallback: StateFlow<Boolean> = _releasesOfflineFallback.asStateFlow()

    private val errorGson = Gson()

    fun loadExams() {
        viewModelScope.launch {
            _examsState.value = UiState.Loading
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _examsState.value = UiState.Success(MockData.mockTeacherExams)
                syncSelectedExam(MockData.mockTeacherExams)
                return@launch
            }
            try {
                val exams = ApiClient.getExams(auth).data.orEmpty()
                _examsState.value = UiState.Success(exams)
                syncSelectedExam(exams)
            } catch (_: IOException) {
                _examsState.value = UiState.Success(MockData.mockTeacherExams)
                syncSelectedExam(MockData.mockTeacherExams)
            } catch (e: Exception) {
                _examsState.value = UiState.Error("Không tải được danh sách đề thi.")
            }
        }
    }

    fun loadCatalogs() {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _subjectsState.value = MockData.mockSubjects
                _groupsState.value = MockData.mockGroups
                return@launch
            }
            try {
                _subjectsState.value = ApiClient.getSubjects(auth).data.orEmpty()
                _groupsState.value = ApiClient.getGroups(auth).data.orEmpty()
            } catch (_: IOException) {
                _subjectsState.value = MockData.mockSubjects
                _groupsState.value = MockData.mockGroups
            } catch (_: Exception) {
                // Keep current catalogs on unexpected errors
            }
        }
    }

    fun createExam(request: com.internalexam.data.network.ExamCreateRequest, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                onComplete(false, "Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val res = ApiClient.createExam(auth, request)
                if (res.success && res.data != null) {
                    loadExams()
                    onComplete(true, null)
                } else {
                    onComplete(false, res.message.ifBlank { "Tạo đề thi thất bại." })
                }
            } catch (e: Exception) {
                onComplete(false, "Có lỗi xảy ra: ${e.localizedMessage}")
            }
        }
    }

    fun updateExam(
        examId: Long,
        request: com.internalexam.data.network.ExamUpdateRequest,
        onComplete: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                onComplete(false, "Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val res = ApiClient.updateExam(auth, examId, request)
                if (res.success && res.data != null) {
                    loadExams()
                    onComplete(true, null)
                } else                {
                    onComplete(false, res.message.ifBlank { "Cập nhật đề thi thất bại." })
                }
            } catch (e: Exception) {
                onComplete(false, "Lỗi kết nối: ${e.localizedMessage}")
            }
        }
    }

    fun deleteExam(examId: Long, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                onComplete(false, "Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val res = ApiClient.deleteExam(auth, examId)
                if (res.success) {
                    loadExams()
                    onComplete(true, null)
                } else {
                    onComplete(false, res.message.ifBlank { "Xóa đề thi thất bại." })
                }
            } catch (e: Exception) {
                onComplete(false, "Lỗi kết nối: ${e.localizedMessage}")
            }
        }
    }

    fun submitExamForReview(examId: Long, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                onComplete(false, "Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val res = ApiClient.submitExamForReview(auth, examId)
                if (res.success && res.data != null) {
                    if (ExamAttemptStore.selectedExam.value?.id == examId) {
                        ExamAttemptStore.selectExam(examId, res.data)
                    }
                    refreshExamsAndSyncSelected(auth)
                    onComplete(true, res.message.ifBlank { "Đã gửi đề thi chờ phê duyệt." })
                } else {
                    onComplete(false, res.message.ifBlank { "Không thể gửi đề thi đi duyệt." })
                }
            } catch (_: IOException) {
                onComplete(false, "Không có kết nối máy chủ để gửi duyệt đề thi.")
            } catch (e: HttpException) {
                val backendMsg = parseBackendErrorMessage(e)
                onComplete(false, backendMsg ?: "Không thể gửi duyệt đề thi (HTTP ${e.code()}).")
            } catch (e: Exception) {
                onComplete(false, "Lỗi gửi duyệt: ${e.localizedMessage ?: "Lỗi không xác định"}")
            }
        }
    }

    fun loadReleases(examId: Long) {
        viewModelScope.launch {
            _releasesState.value = UiState.Loading
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _releasesOfflineFallback.value = true
                _releasesState.value = UiState.Success(MockData.mockExamReleases(examId))
                return@launch
            }
            try {
                val res = ApiClient.getExamReleases(auth, examId)
                if (res.success) {
                    _releasesOfflineFallback.value = false
                    _releasesState.value = UiState.Success(res.data.orEmpty())
                } else {
                    _releasesOfflineFallback.value = false
                    _releasesState.value = UiState.Error(res.message.ifBlank { "Không tải được danh sách phát hành." })
                }
            } catch (_: IOException) {
                _releasesOfflineFallback.value = true
                _releasesState.value = UiState.Success(MockData.mockExamReleases(examId))
            } catch (e: Exception) {
                _releasesOfflineFallback.value = false
                _releasesState.value = UiState.Error("Lỗi tải danh sách phát hành: ${e.localizedMessage ?: "Lỗi không xác định"}")
            }
        }
    }

    fun releaseExam(
        examId: Long,
        groupIds: List<Long>,
        startTime: String?,
        endTime: String?,
        onComplete: (Boolean, String?) -> Unit
    ) {
        if (groupIds.isEmpty()) {
            onComplete(false, "Vui lòng chọn ít nhất một lớp / nhóm sinh viên để phát hành.")
            return
        }
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                onComplete(false, "Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val res = ApiClient.releaseExam(auth, examId, ExamReleaseRequest(groupIds, startTime, endTime))
                if (res.success) {
                    refreshExamsAndSyncSelected(auth)
                    loadReleases(examId)
                    onComplete(true, res.message.ifBlank { "Phát hành đề thi thành công!" })
                } else {
                    onComplete(false, res.message.ifBlank { "Phát hành đề thi thất bại." })
                }
            } catch (_: IOException) {
                onComplete(false, "Không thể kết nối máy chủ khi phát hành đề thi.")
            } catch (e: HttpException) {
                val backendMsg = parseBackendErrorMessage(e)
                val msg = backendMsg ?: when (e.code()) {
                    409 -> "Không thể phát hành đề thi ở trạng thái hiện tại (HTTP 409)."
                    400 -> "Khung giờ hoặc danh sách nhóm không hợp lệ."
                    else -> "Phát hành thất bại (HTTP ${e.code()})."
                }
                onComplete(false, msg)
            } catch (e: Exception) {
                onComplete(false, "Lỗi phát hành: ${e.localizedMessage ?: "Lỗi không xác định"}")
            }
        }
    }

    fun revokeRelease(examId: Long, releaseId: Long, reason: String, onComplete: (Boolean, String?) -> Unit) {
        val trimmed = reason.trim()
        if (trimmed.length < AppConstants.MIN_REVOKE_REASON_LENGTH) {
            onComplete(false, AppConstants.ERR_REVOKE_REASON_TOO_SHORT)
            return
        }
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                onComplete(false, "Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val res = ApiClient.revokeRelease(auth, releaseId, trimmed)
                if (res.success) {
                    refreshExamsAndSyncSelected(auth)
                    loadReleases(examId)
                    onComplete(true, res.message.ifBlank { "Đã thu hồi ca phát hành." })
                } else {
                    onComplete(false, res.message.ifBlank { "Thu hồi ca phát hành thất bại." })
                }
            } catch (_: IOException) {
                onComplete(false, "Không có kết nối máy chủ để thu hồi ca phát hành.")
            } catch (e: HttpException) {
                val backendMsg = parseBackendErrorMessage(e)
                onComplete(false, backendMsg ?: "Thu hồi ca phát hành thất bại (HTTP ${e.code()}).")
            } catch (e: Exception) {
                onComplete(false, "Lỗi thu hồi: ${e.localizedMessage ?: "Lỗi không xác định"}")
            }
        }
    }

    fun revokeExamReleases(examId: Long, reason: String, onComplete: (Boolean, String?) -> Unit) {
        val trimmed = reason.trim()
        if (trimmed.length < AppConstants.MIN_REVOKE_REASON_LENGTH) {
            onComplete(false, AppConstants.ERR_REVOKE_REASON_TOO_SHORT)
            return
        }
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                onComplete(false, "Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val res = ApiClient.revokeExamReleases(auth, examId, trimmed)
                if (res.success) {
                    refreshExamsAndSyncSelected(auth)
                    loadReleases(examId)
                    onComplete(true, res.message.ifBlank { "Đã thu hồi toàn bộ phát hành của đề thi." })
                } else {
                    onComplete(false, res.message.ifBlank { "Thu hồi đề thi thất bại." })
                }
            } catch (_: IOException) {
                onComplete(false, "Không có kết nối máy chủ để thu hồi đề thi.")
            } catch (e: HttpException) {
                val backendMsg = parseBackendErrorMessage(e)
                onComplete(false, backendMsg ?: "Thu hồi đề thi thất bại (HTTP ${e.code()}).")
            } catch (e: Exception) {
                onComplete(false, "Lỗi thu hồi đề: ${e.localizedMessage ?: "Lỗi không xác định"}")
            }
        }
    }

    private suspend fun refreshExamsAndSyncSelected(auth: String) {
        runCatching {
            val exams = ApiClient.getExams(auth).data.orEmpty()
            _examsState.value = UiState.Success(exams)
            syncSelectedExam(exams)
        }
    }

    private fun syncSelectedExam(exams: List<ExamResponse>) {
        val currentSelectedId = ExamAttemptStore.selectedExam.value?.id ?: return
        exams.firstOrNull { it.id == currentSelectedId }?.let { updated ->
            ExamAttemptStore.selectExam(updated.id, updated)
        }
    }

    private fun parseBackendErrorMessage(e: HttpException): String? {
        return runCatching {
            val body = e.response()?.errorBody()?.string().orEmpty()
            if (body.isBlank()) return@runCatching null
            errorGson.fromJson(body, ApiResponse::class.java)?.message?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }
}

class QuestionBankViewModel : ViewModel() {

    private val _questionsState = MutableStateFlow<UiState<List<QuestionResponse>>>(UiState.Loading)
    val questionsState: StateFlow<UiState<List<QuestionResponse>>> = _questionsState.asStateFlow()

    private val _subjectsState = MutableStateFlow<List<SubjectResponse>>(emptyList())
    val subjectsState: StateFlow<List<SubjectResponse>> = _subjectsState.asStateFlow()

    private val _topicsState = MutableStateFlow<List<TopicResponse>>(emptyList())
    val topicsState: StateFlow<List<TopicResponse>> = _topicsState.asStateFlow()

    fun loadQuestions() {
        viewModelScope.launch {
            _questionsState.value = UiState.Loading
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _questionsState.value = UiState.Error("Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val questions = ApiClient.getQuestions(auth).data.orEmpty()
                _questionsState.value = UiState.Success(questions)
            } catch (e: Exception) {
                _questionsState.value = UiState.Error("Không tải được danh sách câu hỏi.")
            }
        }
    }

    fun loadSubjects() {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader() ?: return@launch
            runCatching {
                _subjectsState.value = ApiClient.getSubjects(auth).data.orEmpty()
            }
        }
    }

    fun loadTopicsForSubject(subjectId: Long) {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader() ?: return@launch
            runCatching {
                _topicsState.value = ApiClient.getTopics(auth, subjectId).data.orEmpty()
            }
        }
    }

    fun createQuestion(
        request: com.internalexam.data.network.QuestionCreateRequest,
        examId: Long? = null,
        onComplete: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                onComplete(false, "Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                if (examId != null && examId > 0) {
                    val examReq = com.internalexam.data.network.ExamQuestionCreateRequest(
                        subjectId = request.subjectId,
                        topicId = request.topicId,
                        content = request.content,
                        type = request.type,
                        difficulty = request.difficulty,
                        imageUrl = request.imageUrl,
                        orderIndex = null,
                        score = null,
                        answers = request.answers
                    )
                    val res = ApiClient.createQuestionForExam(auth, examId, examReq)
                    if (res.success) {
                        onComplete(true, null)
                    } else {
                        onComplete(false, res.message.ifBlank { "Thêm câu hỏi cho đề thi thất bại." })
                    }
                } else {
                    val res = ApiClient.createQuestion(auth, request)
                    if (res.success) {
                        loadQuestions()
                        onComplete(true, null)
                    } else {
                        onComplete(false, res.message.ifBlank { "Tạo câu hỏi thất bại." })
                    }
                }
            } catch (e: Exception) {
                onComplete(false, "Lỗi kết nối: ${e.localizedMessage}")
            }
        }
    }

    fun createSubject(name: String, onComplete: (SubjectResponse?) -> Unit) {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader() ?: return@launch
            try {
                val res = ApiClient.createSubject(auth, com.internalexam.data.network.SubjectCreateRequest(name))
                if (res.success && res.data != null) {
                    loadSubjects()
                    onComplete(res.data)
                } else {
                    onComplete(null)
                }
            } catch (e: Exception) {
                onComplete(null)
            }
        }
    }

    fun createTopic(subjectId: Long, name: String, onComplete: (TopicResponse?) -> Unit) {
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader() ?: return@launch
            try {
                val res = ApiClient.createTopic(auth, subjectId, com.internalexam.data.network.TopicCreateRequest(name))
                if (res.success && res.data != null) {
                    loadTopicsForSubject(subjectId)
                    onComplete(res.data)
                } else {
                    onComplete(null)
                }
            } catch (e: Exception) {
                onComplete(null)
            }
        }
    }
}

class LiveMonitoringViewModel : ViewModel() {

    private val _eventsState = MutableStateFlow<List<ProctoringEventResponse>>(emptyList())
    val eventsState: StateFlow<List<ProctoringEventResponse>> = _eventsState.asStateFlow()

    private val _summaryState = MutableStateFlow<ProctoringSummaryResponse?>(null)
    val summaryState: StateFlow<ProctoringSummaryResponse?> = _summaryState.asStateFlow()

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    fun startMonitoring(examId: Long) {
        _isMonitoring.value = true
        viewModelScope.launch {
            while (_isMonitoring.value) {
                val auth = SessionManager.authorizationHeader() ?: break
                runCatching {
                    val events = ApiClient.getProctoringEvents(auth, examId).data.orEmpty()
                    val summary = ApiClient.getProctoringSummary(auth, examId).data
                    _eventsState.value = events.sortedByDescending { it.createdAt.orEmpty() }
                    _summaryState.value = summary
                }
                delay(3000L)
            }
        }
    }

    fun stopMonitoring() {
        _isMonitoring.value = false
    }
}

class TeacherReportViewModel : ViewModel() {

    private val _reportState = MutableStateFlow<UiState<ExamReportResponse>>(UiState.Loading)
    val reportState: StateFlow<UiState<ExamReportResponse>> = _reportState.asStateFlow()

    fun loadReport(examId: Long) {
        viewModelScope.launch {
            _reportState.value = UiState.Loading
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                _reportState.value = UiState.Error("Vui lòng đăng nhập lại.")
                return@launch
            }
            try {
                val response = ApiClient.getExamReport(auth, examId)
                val report = response.data
                if (report != null) {
                    _reportState.value = UiState.Success(report)
                } else {
                    _reportState.value = UiState.Error("Chưa có báo cáo cho đề thi này.")
                }
            } catch (e: Exception) {
                _reportState.value = UiState.Error("Không tải được báo cáo đề thi.")
            }
        }
    }
}
