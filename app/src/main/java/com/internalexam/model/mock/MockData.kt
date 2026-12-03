package com.internalexam.model.mock

import com.internalexam.data.network.AnswerOptionResponse
import com.internalexam.data.network.ExamApprovalResponse
import com.internalexam.data.network.ExamQuestionResponse
import com.internalexam.data.network.ExamReleaseResponse
import com.internalexam.data.network.ExamResponse
import com.internalexam.data.network.ExamReviewDetailResponse
import com.internalexam.data.network.ExamVersionResponse
import com.internalexam.data.network.StudentGroupResponse
import com.internalexam.data.network.SubjectResponse

enum class Role { ADMIN, TEACHER, STUDENT, APPROVER }
enum class NetworkState { ONLINE, OFFLINE, SYNCING, SYNCED }
enum class QuestionType { SINGLE, MULTI, TRUE_FALSE, FILL_BLANK }
enum class Difficulty { EASY, MEDIUM, HARD }
enum class UserStatus { ACTIVE, LOCKED, PENDING }
enum class CandidateStatus { DOING, LOST_CONNECTION, SUBMITTED, FLAGGED }

data class User(val id: String, val name: String, val role: Role, val status: UserStatus, val code: String)
data class Exam(val id: String, val title: String, val subject: String, val duration: Int, val questions: Int, val opens: String, val closes: String, val downloaded: Boolean)
data class Answer(val id: String, val text: String, val correct: Boolean = false)
data class Question(val id: Int, val content: String, val subject: String, val topic: String, val difficulty: Difficulty, val type: QuestionType, val answers: List<Answer>, val explanation: String)
data class Result(val exam: String, val score: Double, val status: String, val correct: Int, val wrong: Int, val blank: Int)
data class Candidate(val name: String, val status: CandidateStatus, val progress: Int, val device: String)
data class AuditLog(val time: String, val actor: String, val action: String)

object MockData {
    val currentStudent = User("u1", "Nguyen Minh Anh", Role.STUDENT, UserStatus.ACTIVE, "SV2026001")
    val exams = listOf(
        Exam("e1", "Kotlin Fundamentals Test", "Android Programming", 45, 30, "19/05 08:00", "19/05 10:00", true),
        Exam("e2", "Internal Security Assessment", "Security", 60, 40, "20/05 13:30", "20/05 15:00", false)
    )
    val questions = listOf(
        Question(1, "In Kotlin, which keyword declares a read-only variable?", "Android", "Kotlin", Difficulty.EASY, QuestionType.SINGLE, listOf(
            Answer("A", "var"), Answer("B", "val", true), Answer("C", "let"), Answer("D", "const")
        ), "val creates a reference that can only be assigned once."),
        Question(2, "Which concepts are used to manage UI from state in Jetpack Compose?", "Android", "Compose", Difficulty.MEDIUM, QuestionType.MULTI, listOf(
            Answer("A", "Composable functions", true), Answer("B", "State hoisting", true), Answer("C", "XML inflater"), Answer("D", "RecyclerView adapter")
        ), "Compose renders UI from composable functions and observable state."),
        Question(3, "Material 3 supports dynamic color on Android 12 and later.", "Android", "UI", Difficulty.EASY, QuestionType.TRUE_FALSE, listOf(
            Answer("A", "True", true), Answer("B", "False")
        ), "Material You introduced dynamic color for supported Android versions.")
    )
    val results = listOf(
        Result("Git Assessment", 8.5, "Graded", 17, 2, 1),
        Result("Android Basics", 7.0, "Graded", 14, 4, 2),
        Result("Application Security", 0.0, "Pending review", 0, 0, 30)
    )
    val users = listOf(
        User("a1", "System Administrator", Role.ADMIN, UserStatus.ACTIVE, "AD001"),
        User("t1", "Teacher One", Role.TEACHER, UserStatus.ACTIVE, "GV010"),
        User("s1", "Pham Bao Long", Role.STUDENT, UserStatus.LOCKED, "SV021"),
        User("s2", "Do Gia Han", Role.STUDENT, UserStatus.PENDING, "SV022")
    )
    val candidates = listOf(
        Candidate("Nguyen Minh Anh", CandidateStatus.DOING, 68, "Pixel 7"),
        Candidate("Do Gia Han", CandidateStatus.LOST_CONNECTION, 42, "Samsung A52"),
        Candidate("Pham Bao Long", CandidateStatus.FLAGGED, 55, "Oppo Reno"),
        Candidate("Tran Duc", CandidateStatus.SUBMITTED, 100, "Xiaomi 13")
    )
    val auditLogs = listOf(
        AuditLog("10:31", "SV2026001", "APP_EXIT"),
        AuditLog("10:32", "SV2026002", "LOST_CONNECTION"),
        AuditLog("10:33", "SV2026003", "SCREENSHOT"),
        AuditLog("10:35", "SV2026001", "FOCUS_LOST")
    )

    val pendingApprovalExams = listOf(
        ExamResponse(
            id = 101L,
            code = "SEC-MID-2026",
            title = "Kiểm tra An toàn thông tin nội bộ",
            durationMinutes = 45,
            scorePerQuestion = "1.0",
            startTime = "2026-12-10T08:00:00",
            endTime = "2026-12-10T10:00:00",
            shuffleQuestions = true,
            shuffleAnswers = true,
            status = "SUBMITTED",
            versionNo = 1,
            totalQuestions = 2
        ),
        ExamResponse(
            id = 102L,
            code = "KOTLIN-FIN-2026",
            title = "Đánh giá năng lực Kotlin & Compose",
            durationMinutes = 60,
            scorePerQuestion = "0.5",
            startTime = "2026-12-12T13:30:00",
            endTime = "2026-12-12T15:30:00",
            shuffleQuestions = true,
            shuffleAnswers = false,
            status = "IN_REVIEW",
            versionNo = 2,
            totalQuestions = 2
        )
    )

    fun mockReviewDetail(examId: Long): ExamReviewDetailResponse {
        val exam = pendingApprovalExams.firstOrNull { it.id == examId } ?: pendingApprovalExams.first()
        return ExamReviewDetailResponse(
            exam = exam,
            questions = listOf(
                ExamQuestionResponse(
                    examQuestionId = 1L,
                    questionId = 1001L,
                    orderIndex = 1,
                    score = "1.0",
                    subjectId = 1L,
                    topicId = 1L,
                    content = "Thuật toán nào được sử dụng để mã hóa bộ đệm ngoại tuyến trong ứng dụng thi?",
                    imageUrl = null,
                    type = "SINGLE_CHOICE",
                    difficulty = "MEDIUM",
                    answers = listOf(
                        AnswerOptionResponse(1L, "AES-256-GCM với Android Keystore", true, "AES-256-GCM đảm bảo bảo mật và toàn vẹn dữ liệu."),
                        AnswerOptionResponse(2L, "Base64 thuần", false, null),
                        AnswerOptionResponse(3L, "MD5", false, null)
                    )
                ),
                ExamQuestionResponse(
                    examQuestionId = 2L,
                    questionId = 1002L,
                    orderIndex = 2,
                    score = "1.0",
                    subjectId = 1L,
                    topicId = 2L,
                    content = "Trạng thái nào cho phép giáo viên phát hành đề thi cho lớp?",
                    imageUrl = null,
                    type = "SINGLE_CHOICE",
                    difficulty = "EASY",
                    answers = listOf(
                        AnswerOptionResponse(4L, "APPROVED", true, "Chỉ đề thi đã được Approver phê duyệt mới được phát hành."),
                        AnswerOptionResponse(5L, "DRAFT", false, null),
                        AnswerOptionResponse(6L, "REJECTED", false, null)
                    )
                )
            ),
            versions = listOf(
                ExamVersionResponse(
                    id = 1L,
                    examId = exam.id,
                    versionNo = exam.versionNo ?: 1,
                    status = exam.status ?: "SUBMITTED",
                    notes = "Bản nháp đã gửi duyệt",
                    integrityTag = "HMAC-SHA256-OFFLINE-PREVIEW",
                    createdAt = "2026-12-03T09:00:00"
                )
            ),
            approvals = listOf(
                ExamApprovalResponse(
                    id = 1L,
                    examId = exam.id,
                    examVersionId = 1L,
                    versionNo = exam.versionNo ?: 1,
                    approverUsername = "approver01",
                    approverFullName = "Cán bộ kiểm duyệt đề",
                    decision = "IN_REVIEW",
                    comment = "Đang rà soát nội dung và tính toàn vẹn đề thi",
                    decidedAt = "2026-12-03T09:15:00",
                    examStatus = exam.status
                )
            ),
            integritySigned = true
        )
    }

    val mockSubjects = listOf(
        SubjectResponse(1L, "An toàn thông tin", "Học phần bảo mật và ATTT"),
        SubjectResponse(2L, "Lập trình Kotlin & Android", "Học phần phát triển ứng dụng di động")
    )

    val mockGroups = listOf(
        StudentGroupResponse(1L, "Lớp ATTT-K66", "Nhóm sinh viên ATTT K66", 35),
        StudentGroupResponse(2L, "Lớp CNTT-K66", "Nhóm sinh viên CNTT K66", 40)
    )

    val mockTeacherExams = listOf(
        ExamResponse(
            id = 201L,
            code = "ATTT-DRAFT-2026",
            title = "Đề thi mẫu An toàn mạng (Nháp)",
            durationMinutes = 45,
            scorePerQuestion = "1.0",
            startTime = "2026-12-20T08:00:00",
            endTime = "2026-12-20T10:00:00",
            shuffleQuestions = true,
            shuffleAnswers = true,
            status = "DRAFT",
            versionNo = 1,
            totalQuestions = 10,
            groupIds = listOf(1L)
        ),
        ExamResponse(
            id = 202L,
            code = "SEC-APP-2026",
            title = "Kiểm tra An toàn ứng dụng (Đã duyệt)",
            durationMinutes = 60,
            scorePerQuestion = "1.0",
            startTime = "2026-12-21T08:00:00",
            endTime = "2026-12-21T10:00:00",
            shuffleQuestions = true,
            shuffleAnswers = true,
            status = "APPROVED",
            versionNo = 1,
            totalQuestions = 20,
            groupIds = listOf(1L, 2L)
        ),
        ExamResponse(
            id = 203L,
            code = "SEC-MID-2026",
            title = "Đề thi mẫu chế độ Offline (Đang phát hành)",
            durationMinutes = 45,
            scorePerQuestion = "1.0",
            startTime = "2026-12-22T08:00:00",
            endTime = "2026-12-22T10:00:00",
            shuffleQuestions = true,
            shuffleAnswers = false,
            status = "RELEASED",
            versionNo = 1,
            totalQuestions = 15,
            groupIds = listOf(1L)
        )
    )

    fun mockExamReleases(examId: Long): List<ExamReleaseResponse> = listOf(
        ExamReleaseResponse(
            id = 501L,
            examId = examId,
            examCode = "SEC-MID-2026",
            examTitle = "Đề thi mẫu chế độ Offline",
            examVersionId = 1L,
            versionNo = 1,
            groupId = 1L,
            groupName = "Lớp ATTT-K66",
            startTime = "2026-12-10T08:00:00",
            endTime = "2026-12-10T10:00:00",
            status = "RELEASED",
            releasedByUsername = "teacher01",
            releasedByFullName = "Giáo viên bộ môn",
            releasedAt = "2026-12-03T10:00:00"
        )
    )
}
