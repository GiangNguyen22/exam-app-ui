package com.internalexam.data.network

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.DELETE
import retrofit2.http.Query
import retrofit2.http.Streaming

interface AuthApi {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<LoginResponse>

    @POST("api/auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): ApiResponse<TokenRefreshResponse>

    @POST("api/auth/logout")
    suspend fun logout(
        @Header("Authorization") authorization: String?,
        @Body request: LogoutRequest?
    ): ApiResponse<Void>

    @POST("api/auth/mfa/setup")
    suspend fun setupMfa(
        @Header("Authorization") authorization: String
    ): ApiResponse<MfaSetupResponse>

    @POST("api/auth/mfa/confirm")
    suspend fun confirmMfa(
        @Header("Authorization") authorization: String,
        @Body request: MfaCodeRequest
    ): ApiResponse<MfaSetupResponse>

    @POST("api/auth/mfa/disable")
    suspend fun disableMfa(
        @Header("Authorization") authorization: String,
        @Body request: MfaCodeRequest
    ): ApiResponse<MfaSetupResponse>

    @POST("api/auth/mfa/verify-login")
    suspend fun verifyMfaLogin(
        @Body request: MfaLoginVerifyRequest
    ): ApiResponse<LoginResponse>

    @POST("api/questions")
    suspend fun createQuestion(
        @Header("Authorization") authorization: String,
        @Body request: QuestionCreateRequest
    ): ApiResponse<QuestionResponse>

    @PUT("api/questions/{questionId}")
    suspend fun updateQuestion(
        @Header("Authorization") authorization: String,
        @Path("questionId") questionId: Long,
        @Body request: QuestionCreateRequest
    ): ApiResponse<QuestionResponse>

    @DELETE("api/questions/{questionId}")
    suspend fun deleteQuestion(
        @Header("Authorization") authorization: String,
        @Path("questionId") questionId: Long
    ): ApiResponse<String>

    @Multipart
    @POST("api/questions/import")
    suspend fun importQuestions(
        @Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part
    ): ApiResponse<QuestionImportResponse>

    @Multipart
    @POST("api/files/upload")
    suspend fun uploadFile(
        @Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part
    ): ApiResponse<FileUploadResponse>

    @POST("api/exams")
    suspend fun createExam(
        @Header("Authorization") authorization: String,
        @Body request: ExamCreateRequest
    ): ApiResponse<ExamResponse>

    @PUT("api/exams/{examId}")
    suspend fun updateExam(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long,
        @Body request: ExamUpdateRequest
    ): ApiResponse<ExamResponse>

    @DELETE("api/exams/{examId}")
    suspend fun deleteExam(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<String>

    @GET("api/exams")
    suspend fun getExams(
        @Header("Authorization") authorization: String
    ): ApiResponse<List<ExamResponse>>

    @GET("api/exams/scheduled")
    suspend fun getScheduledExams(
        @Header("Authorization") authorization: String
    ): ApiResponse<List<ExamResponse>>

    @GET("api/questions")
    suspend fun getQuestions(
        @Header("Authorization") authorization: String
    ): ApiResponse<List<QuestionResponse>>

    @GET("api/subjects")
    suspend fun getSubjects(
        @Header("Authorization") authorization: String
    ): ApiResponse<List<SubjectResponse>>

    @POST("api/subjects")
    suspend fun createSubject(
        @Header("Authorization") authorization: String,
        @Body request: SubjectCreateRequest
    ): ApiResponse<SubjectResponse>

    @GET("api/subjects/{subjectId}/topics")
    suspend fun getTopics(
        @Header("Authorization") authorization: String,
        @Path("subjectId") subjectId: Long
    ): ApiResponse<List<TopicResponse>>

    @POST("api/subjects/{subjectId}/topics")
    suspend fun createTopic(
        @Header("Authorization") authorization: String,
        @Path("subjectId") subjectId: Long,
        @Body request: TopicCreateRequest
    ): ApiResponse<TopicResponse>

    @POST("api/exams/generate")
    suspend fun generateExam(
        @Header("Authorization") authorization: String,
        @Body request: ExamGenerateRequest
    ): ApiResponse<ExamResponse>

    @POST("api/exams/{examId}/submit")
    suspend fun submitExam(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long,
        @Body request: ExamSubmitRequest
    ): ApiResponse<String>

    @GET("api/results/{examId}")
    suspend fun getResult(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<ExamResultResponse>

    @GET("api/results/students/{studentId}")
    suspend fun viewStudentResults(
        @Header("Authorization") authorization: String,
        @Path("studentId") studentId: Long
    ): ApiResponse<List<StudentExamResultResponse>>

    @GET("api/results/{examId}/detail")
    suspend fun getResultDetail(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<ExamResultDetailResponse>

    @GET("api/results/exams/{examId}/report")
    suspend fun getExamReport(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<ExamReportResponse>

    @Streaming
    @GET("api/results/exams/{examId}/report/export/excel")
    suspend fun exportExamReportExcel(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ResponseBody

    @Streaming
    @GET("api/results/exams/{examId}/report/export/pdf")
    suspend fun exportExamReportPdf(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ResponseBody

    @GET("api/exams/{examId}/questions")
    suspend fun getExamQuestions(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<List<ExamQuestionResponse>>

    @POST("api/exams/{examId}/questions")
    suspend fun createQuestionForExam(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long,
        @Body request: ExamQuestionCreateRequest
    ): ApiResponse<ExamQuestionResponse>

    @PUT("api/exams/{examId}/questions/{questionId}")
    suspend fun updateQuestionForExam(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long,
        @Path("questionId") questionId: Long,
        @Body request: ExamQuestionCreateRequest
    ): ApiResponse<ExamQuestionResponse>

    @GET("api/users/me")
    suspend fun getCurrentUser(
        @Header("Authorization") authorization: String
    ): ApiResponse<UserProfileResponse>

    @GET("api/users")
    suspend fun getUsers(
        @Header("Authorization") authorization: String
    ): ApiResponse<List<UserProfileResponse>>

    @POST("api/users")
    suspend fun createUser(
        @Header("Authorization") authorization: String,
        @Body request: UserCreateRequest
    ): ApiResponse<UserProfileResponse>

    @PUT("api/users/{userId}/lock")
    suspend fun lockUser(
        @Header("Authorization") authorization: String,
        @Path("userId") userId: Long
    ): ApiResponse<UserProfileResponse>

    @PUT("api/users/{userId}/unlock")
    suspend fun unlockUser(
        @Header("Authorization") authorization: String,
        @Path("userId") userId: Long
    ): ApiResponse<UserProfileResponse>

    @PUT("api/users/{userId}/roles")
    suspend fun updateUserRoles(
        @Header("Authorization") authorization: String,
        @Path("userId") userId: Long,
        @Body request: UserRolesRequest
    ): ApiResponse<UserProfileResponse>

    @GET("api/rbac/roles")
    suspend fun getRoles(
        @Header("Authorization") authorization: String
    ): ApiResponse<List<RoleResponse>>

    @GET("api/rbac/permissions")
    suspend fun getPermissions(
        @Header("Authorization") authorization: String
    ): ApiResponse<List<PermissionResponse>>

    @PUT("api/rbac/roles/{roleId}/permissions")
    suspend fun updateRolePermissions(
        @Header("Authorization") authorization: String,
        @Path("roleId") roleId: Long,
        @Body request: RolePermissionsUpdateRequest
    ): ApiResponse<RoleResponse>

    @GET("api/groups")
    suspend fun getGroups(
        @Header("Authorization") authorization: String
    ): ApiResponse<List<StudentGroupResponse>>

    @POST("api/groups")
    suspend fun createGroup(
        @Header("Authorization") authorization: String,
        @Body request: GroupCreateRequest
    ): ApiResponse<StudentGroupResponse>

    @PUT("api/groups/{id}")
    suspend fun updateGroup(
        @Header("Authorization") authorization: String,
        @Path("id") id: Long,
        @Body request: GroupCreateRequest
    ): ApiResponse<StudentGroupResponse>

    @DELETE("api/groups/{id}")
    suspend fun deleteGroup(
        @Header("Authorization") authorization: String,
        @Path("id") id: Long
    ): ApiResponse<String>

    @GET("api/groups/{id}/members")
    suspend fun getGroupMembers(
        @Header("Authorization") authorization: String,
        @Path("id") id: Long
    ): ApiResponse<List<StudentGroupMemberResponse>>

    @POST("api/groups/{id}/members")
    suspend fun addGroupMember(
        @Header("Authorization") authorization: String,
        @Path("id") id: Long,
        @Body request: AddGroupMemberRequest
    ): ApiResponse<List<StudentGroupMemberResponse>>

    @DELETE("api/groups/{id}/members/{userId}")
    suspend fun removeGroupMember(
        @Header("Authorization") authorization: String,
        @Path("id") id: Long,
        @Path("userId") userId: Long
    ): ApiResponse<String>

    @GET("api/audit-logs")
    suspend fun getAuditLogs(
        @Header("Authorization") authorization: String,
        @Query("action") action: String? = null,
        @Query("resourceType") resourceType: String? = null
    ): ApiResponse<List<AuditLogResponse>>

    @Streaming
    @GET("api/audit-logs/export/excel")
    suspend fun exportAuditLogsExcel(
        @Header("Authorization") authorization: String,
        @Query("action") action: String? = null,
        @Query("resourceType") resourceType: String? = null
    ): ResponseBody

    @Streaming
    @GET("api/audit-logs/export/pdf")
    suspend fun exportAuditLogsPdf(
        @Header("Authorization") authorization: String,
        @Query("action") action: String? = null,
        @Query("resourceType") resourceType: String? = null
    ): ResponseBody

    @POST("api/audit-logs")
    suspend fun createAuditLog(
        @Header("Authorization") authorization: String,
        @Body request: AuditLogCreateRequest
    ): ApiResponse<AuditLogResponse>

    @POST("api/exams/{examId}/proctoring-events")
    suspend fun createProctoringEvent(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long,
        @Body request: ProctoringEventRequest
    ): ApiResponse<ProctoringEventResponse>

    @GET("api/exams/{examId}/proctoring-events")
    suspend fun getProctoringEvents(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<List<ProctoringEventResponse>>

    @GET("api/exams/{examId}/proctoring-events/summary")
    suspend fun getProctoringSummary(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<ProctoringSummaryResponse>

    @POST("api/exams/{examId}/proctoring-events/students/{studentId}/alert")
    suspend fun sendProctorAlert(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long,
        @Path("studentId") studentId: Long,
        @Body request: ProctorAlertRequest
    ): ApiResponse<ProctorAlertResponse>

    @GET("api/exams/{examId}/proctoring-events/my-alerts")
    suspend fun getMyProctorAlerts(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<List<ProctorAlertResponse>>

    @POST("api/ai/explain")
    suspend fun explainAnswer(
        @Header("Authorization") authorization: String,
        @Body request: AiExplainRequest
    ): ApiResponse<AiExplainResponse>

    @POST("api/exams/{examId}/submit-review")
    suspend fun submitExamForReview(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<ExamResponse>

    @GET("api/exams/{examId}/versions")
    suspend fun getExamVersions(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<List<ExamVersionResponse>>

    @GET("api/approvals/pending")
    suspend fun getPendingApprovals(
        @Header("Authorization") authorization: String
    ): ApiResponse<List<ExamResponse>>

    @GET("api/approvals/exams/{examId}")
    suspend fun getExamReviewDetail(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<ExamReviewDetailResponse>

    @GET("api/approvals/exams/{examId}/history")
    suspend fun getApprovalHistory(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<List<ExamApprovalResponse>>

    @POST("api/approvals/exams/{examId}/start-review")
    suspend fun startExamReview(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long,
        @Body request: ExamApprovalRequest = ExamApprovalRequest()
    ): ApiResponse<ExamApprovalResponse>

    @POST("api/approvals/exams/{examId}/approve")
    suspend fun approveExam(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long,
        @Body request: ExamApprovalRequest = ExamApprovalRequest()
    ): ApiResponse<ExamApprovalResponse>

    @POST("api/approvals/exams/{examId}/reject")
    suspend fun rejectExam(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long,
        @Body request: ExamApprovalRequest
    ): ApiResponse<ExamApprovalResponse>

    @POST("api/approvals/exams/{examId}/request-changes")
    suspend fun requestExamChanges(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long,
        @Body request: ExamApprovalRequest
    ): ApiResponse<ExamApprovalResponse>

    @POST("api/approvals/exams/{examId}/verify-integrity")
    suspend fun verifyExamIntegrity(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<ExamIntegrityVerifyResponse>

    @POST("api/releases/exams/{examId}")
    suspend fun releaseExam(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long,
        @Body request: ExamReleaseRequest
    ): ApiResponse<List<ExamReleaseResponse>>

    @GET("api/releases/exams/{examId}")
    suspend fun getExamReleases(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long
    ): ApiResponse<List<ExamReleaseResponse>>

    @POST("api/releases/{releaseId}/revoke")
    suspend fun revokeRelease(
        @Header("Authorization") authorization: String,
        @Path("releaseId") releaseId: Long,
        @Body request: ExamRevokeRequest
    ): ApiResponse<ExamReleaseResponse>

    @POST("api/releases/exams/{examId}/revoke")
    suspend fun revokeExamReleases(
        @Header("Authorization") authorization: String,
        @Path("examId") examId: Long,
        @Body request: ExamRevokeRequest
    ): ApiResponse<List<ExamReleaseResponse>>

}
