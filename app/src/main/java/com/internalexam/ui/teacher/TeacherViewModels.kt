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
import com.internalexam.data.network.ProctorAlertRequest
import com.internalexam.data.network.ProctoringEventResponse
import com.internalexam.data.network.ProctoringSummaryResponse
import com.internalexam.data.network.QuestionResponse
import com.internalexam.data.network.StudentGroupResponse
import com.internalexam.data.network.StudentProctoringStatus
import com.internalexam.data.network.SubjectResponse
import com.internalexam.data.network.TopicResponse
import com.internalexam.data.report.LocalReportExporter
import com.internalexam.model.mock.MockData
import com.internalexam.monitor.ProctoringStompClient
import com.internalexam.monitor.SecurityEventType
import com.internalexam.ui.exam.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

private val sharedErrorGson = Gson()

private fun parseBackendErrorMessage(e: HttpException): String? {
    return runCatching {
        val body = e.response()?.errorBody()?.string().orEmpty()
        if (body.isBlank()) return@runCatching null
        sharedErrorGson.fromJson(body, ApiResponse::class.java)?.message?.takeIf { it.isNotBlank() }
    }.getOrNull()
}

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

    private val _isRealtimeConnected = MutableStateFlow(false)
    val isRealtimeConnected: StateFlow<Boolean> = _isRealtimeConnected.asStateFlow()

    private val _offlineDemoMode = MutableStateFlow(false)
    val offlineDemoMode: StateFlow<Boolean> = _offlineDemoMode.asStateFlow()

    private val gson = Gson()
    private var stompClient: ProctoringStompClient? = null
    private var simulatedEventCounter = -1L

    fun startMonitoring(examId: Long) {
        stopMonitoring()
        _isMonitoring.value = true
        val auth = SessionManager.authorizationHeader()
        if (auth == null) {
            loadDemoMonitoringData(examId)
            return
        }

        val wsUrl = ProctoringStompClient.buildWsUrl(ApiClient.currentBaseUrl())
        stompClient = ProctoringStompClient(
            wsUrl = wsUrl,
            authHeader = auth,
            destination = "/topic/exam/$examId/monitor",
            onConnected = { _isRealtimeConnected.value = true },
            onMessagePayload = { payload ->
                runCatching {
                    val event = gson.fromJson(payload, ProctoringEventResponse::class.java)
                    applyIncomingRealtimeEvent(event)
                }
            },
            onDisconnected = { _isRealtimeConnected.value = false }
        ).also { it.connect() }

        viewModelScope.launch {
            while (_isMonitoring.value) {
                val currentAuth = SessionManager.authorizationHeader() ?: break
                try {
                    val events = ApiClient.getProctoringEvents(currentAuth, examId).data.orEmpty()
                    val summary = ApiClient.getProctoringSummary(currentAuth, examId).data
                    _offlineDemoMode.value = false
                    _eventsState.value = events.sortedByDescending { it.createdAt.orEmpty() }
                    _summaryState.value = summary
                } catch (_: IOException) {
                    if (_eventsState.value.isEmpty() && _summaryState.value == null) {
                        loadDemoMonitoringData(examId)
                    }
                } catch (_: Exception) {
                }
                delay(4000L)
            }
        }
    }

    fun sendAlertToStudent(
        examId: Long,
        studentId: Long,
        message: String,
        severity: String = "WARNING",
        onComplete: (Boolean, String?) -> Unit
    ) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) {
            onComplete(false, "Vui lòng nhập nội dung cảnh báo.")
            return
        }
        viewModelScope.launch {
            val auth = SessionManager.authorizationHeader()
            if (auth == null || _offlineDemoMode.value) {
                onComplete(true, "Đã gửi cảnh báo mô phỏng (Demo Offline) tới thí sinh #$studentId.")
                return@launch
            }
            try {
                val res = ApiClient.sendProctorAlert(
                    auth,
                    examId,
                    studentId,
                    ProctorAlertRequest(trimmed, severity)
                )
                if (res.success) {
                    onComplete(true, "Đã gửi cảnh báo trực tiếp tới thí sinh.")
                } else {
                    onComplete(false, res.message.ifBlank { "Gửi cảnh báo thất bại." })
                }
            } catch (_: IOException) {
                onComplete(false, "Mất kết nối máy chủ, không thể gửi cảnh báo realtime.")
            } catch (e: HttpException) {
                onComplete(false, parseBackendErrorMessage(e) ?: "Không thể gửi cảnh báo (HTTP ${e.code()}).")
            } catch (e: Exception) {
                onComplete(false, "Lỗi gửi cảnh báo: ${e.localizedMessage ?: "Lỗi không xác định"}")
            }
        }
    }

    fun simulateViolationEvent(examId: Long, type: SecurityEventType) {
        val sampleStudent = _summaryState.value?.students.orEmpty().firstOrNull()
        val studentId = sampleStudent?.studentId ?: 1001L
        val studentName = sampleStudent?.studentName ?: "Nguyễn Minh Anh"
        val username = sampleStudent?.username ?: "student1"
        val delta = when (type) {
            SecurityEventType.SCREENSHOT_ATTEMPT -> 45
            SecurityEventType.SPLIT_SCREEN_DETECTED -> 35
            SecurityEventType.APP_BACKGROUND -> 20
            SecurityEventType.CONNECTION_LOST -> 10
            else -> 0
        }
        val currentRisk = (sampleStudent?.cheatRiskScore ?: 0) + delta
        val nextRisk = currentRisk.coerceAtMost(100)
        val riskLevel = when {
            nextRisk >= 75 -> "CRITICAL"
            nextRisk >= 40 -> "HIGH"
            nextRisk >= 20 -> "MEDIUM"
            else -> "LOW"
        }
        val simulatedEvent = ProctoringEventResponse(
            id = simulatedEventCounter--,
            examId = examId,
            studentId = studentId,
            studentName = studentName,
            username = username,
            eventType = type.name,
            details = "[Simulator] ${type.description}",
            createdAt = "Vừa xong",
            cheatRiskScore = nextRisk,
            riskLevel = riskLevel
        )
        applyIncomingRealtimeEvent(simulatedEvent)
    }

    fun clearSimulatedDemo(examId: Long) {
        loadDemoMonitoringData(examId)
    }

    private fun applyIncomingRealtimeEvent(event: ProctoringEventResponse) {
        val mergedEvents = listOf(event) + _eventsState.value.filterNot { it.id == event.id }
        _eventsState.value = mergedEvents

        val currentStudents = _summaryState.value?.students.orEmpty().toMutableList()
        val existingIdx = currentStudents.indexOfFirst { it.studentId == event.studentId }
        val existing = if (existingIdx >= 0) currentStudents[existingIdx] else null
        val score = event.cheatRiskScore ?: existing?.cheatRiskScore ?: 20
        val updatedStatus = StudentProctoringStatus(
            studentId = event.studentId,
            studentName = event.studentName ?: existing?.studentName ?: "Thí sinh #${event.studentId}",
            username = event.username ?: existing?.username,
            latestEventType = event.eventType,
            latestDetails = event.details,
            latestEventAt = event.createdAt ?: "Vừa xong",
            hasAlert = score >= 20 || event.eventType != SecurityEventType.APP_FOREGROUND.name,
            alertLabel = SecurityEventType.fromString(event.eventType)?.description ?: event.eventType,
            cheatRiskScore = score,
            violationCount = (existing?.violationCount ?: 0L) + 1L,
            riskLevel = event.riskLevel ?: existing?.riskLevel ?: "MEDIUM"
        )
        if (existingIdx >= 0) {
            currentStudents[existingIdx] = updatedStatus
        } else {
            currentStudents.add(0, updatedStatus)
        }
        _summaryState.value = ProctoringSummaryResponse(
            students = currentStudents.sortedByDescending { it.cheatRiskScore ?: 0 }
        )
    }

    private fun loadDemoMonitoringData(examId: Long) {
        _offlineDemoMode.value = true
        _isRealtimeConnected.value = false
        _summaryState.value = ProctoringSummaryResponse(
            students = listOf(
                StudentProctoringStatus(
                    studentId = 1001L,
                    studentName = "Nguyễn Minh Anh",
                    username = "SV2026001",
                    latestEventType = SecurityEventType.APP_BACKGROUND.name,
                    latestDetails = "Rời ứng dụng 2 lần",
                    latestEventAt = "Vừa xong",
                    hasAlert = true,
                    alertLabel = "Rời khỏi ứng dụng",
                    cheatRiskScore = 40,
                    violationCount = 2,
                    riskLevel = "HIGH"
                ),
                StudentProctoringStatus(
                    studentId = 1002L,
                    studentName = "Đỗ Gia Hân",
                    username = "SV2026002",
                    latestEventType = SecurityEventType.CONNECTION_RESTORED.name,
                    latestDetails = "Kết nối ổn định",
                    latestEventAt = "1 phút trước",
                    hasAlert = false,
                    alertLabel = null,
                    cheatRiskScore = 10,
                    violationCount = 1,
                    riskLevel = "LOW"
                )
            )
        )
        _eventsState.value = listOf(
            ProctoringEventResponse(
                id = -101L,
                examId = examId,
                studentId = 1001L,
                studentName = "Nguyễn Minh Anh",
                username = "SV2026001",
                eventType = SecurityEventType.APP_BACKGROUND.name,
                details = "[Demo] Thí sinh chuyển ra ngoài ứng dụng",
                createdAt = "Vừa xong",
                cheatRiskScore = 40,
                riskLevel = "HIGH"
            )
        )
    }

    fun stopMonitoring() {
        _isMonitoring.value = false
        _isRealtimeConnected.value = false
        stompClient?.close()
        stompClient = null
    }

    override fun onCleared() {
        super.onCleared()
        stopMonitoring()
    }
}

class TeacherReportViewModel : ViewModel() {

    private val _examsState = MutableStateFlow<List<ExamResponse>>(emptyList())
    val examsState: StateFlow<List<ExamResponse>> = _examsState.asStateFlow()

    private val _selectedExamId = MutableStateFlow(0L)
    val selectedExamId: StateFlow<Long> = _selectedExamId.asStateFlow()

    private val _reportState = MutableStateFlow<UiState<ExamReportResponse>>(UiState.Loading)
    val reportState: StateFlow<UiState<ExamReportResponse>> = _reportState.asStateFlow()

    private val _exporting = MutableStateFlow(false)
    val exporting: StateFlow<Boolean> = _exporting.asStateFlow()

    fun loadExamsAndInitialReport(preferredExamId: Long) {
        viewModelScope.launch {
            _reportState.value = UiState.Loading
            val auth = SessionManager.authorizationHeader()
            if (auth == null) {
                val fallbackExams = MockData.mockTeacherExams
                _examsState.value = fallbackExams
                val targetId = resolveTargetExamId(preferredExamId, fallbackExams)
                _selectedExamId.value = targetId
                _reportState.value = buildMockReport(targetId, fallbackExams)
                return@launch
            }
            val exams = try {
                ApiClient.getExams(auth).data.orEmpty()
            } catch (_: IOException) {
                MockData.mockTeacherExams
            } catch (_: Exception) {
                emptyList()
            }
            _examsState.value = exams
            val targetId = resolveTargetExamId(preferredExamId, exams)
            if (targetId > 0) {
                _selectedExamId.value = targetId
                loadReport(targetId)
            } else {
                _reportState.value = UiState.Error("Chưa có đề thi nào để xem báo cáo.")
            }
        }
    }

    fun selectExam(examId: Long) {
        if (examId <= 0 || examId == _selectedExamId.value) return
        _selectedExamId.value = examId
        loadReport(examId)
    }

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
            } catch (_: IOException) {
                val fallback = buildMockReport(examId, _examsState.value.ifEmpty { MockData.mockTeacherExams })
                _reportState.value = fallback
            } catch (e: HttpException) {
                _reportState.value = UiState.Error(
                    parseBackendErrorMessage(e) ?: "Không có quyền xem báo cáo đề thi (${e.code()})."
                )
            } catch (e: Exception) {
                _reportState.value = UiState.Error("Không tải được báo cáo đề thi.")
            }
        }
    }

    fun exportReport(isExcel: Boolean, onComplete: (Result<ByteArray>) -> Unit) {
        val examId = _selectedExamId.value
        if (examId <= 0) {
            onComplete(Result.failure(IllegalStateException("Vui lòng chọn đề thi trước khi xuất.")))
            return
        }
        viewModelScope.launch {
            _exporting.value = true
            try {
                val auth = SessionManager.authorizationHeader()
                val bytes = if (auth == null) {
                    exportLocally(isExcel)
                } else {
                    try {
                        if (isExcel) {
                            ApiClient.exportExamReportExcel(auth, examId)
                        } else {
                            ApiClient.exportExamReportPdf(auth, examId)
                        }
                    } catch (_: IOException) {
                        exportLocally(isExcel)
                    }
                }
                onComplete(Result.success(bytes))
            } catch (e: HttpException) {
                val msg = parseBackendErrorMessage(e)
                    ?: "Không có quyền xuất báo cáo đề thi (${e.code()})."
                onComplete(Result.failure(Exception(msg)))
            } catch (e: Exception) {
                onComplete(Result.failure(e))
            } finally {
                _exporting.value = false
            }
        }
    }

    private fun exportLocally(isExcel: Boolean): ByteArray {
        val report = (_reportState.value as? UiState.Success)?.data
            ?: throw IllegalStateException("Chưa có dữ liệu báo cáo để xuất ngoại tuyến.")
        return if (isExcel) {
            LocalReportExporter.buildExamReportExcelBytes(report)
        } else {
            LocalReportExporter.buildExamReportPdfBytes(report)
        }
    }

    private fun resolveTargetExamId(preferredId: Long, exams: List<ExamResponse>): Long {
        if (preferredId > 0 && (exams.isEmpty() || exams.any { it.id == preferredId })) {
            return preferredId
        }
        return exams.firstOrNull()?.id ?: preferredId.takeIf { it > 0 } ?: 0L
    }

    private fun buildMockReport(examId: Long, exams: List<ExamResponse>): UiState<ExamReportResponse> {
        val exam = exams.firstOrNull { it.id == examId } ?: exams.firstOrNull()
            ?: return UiState.Error("Chưa có dữ liệu báo cáo cho đề thi này.")
        return UiState.Success(
            ExamReportResponse(
                examId = exam.id,
                examCode = exam.code,
                examTitle = exam.title,
                totalResults = 0,
                submittedCount = 0,
                doingCount = 0,
                averageScore = "--",
                highestScore = "--",
                lowestScore = "--",
                results = emptyList()
            )
        )
    }
}
