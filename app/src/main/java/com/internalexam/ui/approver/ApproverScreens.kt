package com.internalexam.ui.approver

import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.internalexam.data.AppConstants
import com.internalexam.data.ExamWorkflowStatus
import com.internalexam.data.network.ExamApprovalResponse
import com.internalexam.data.network.ExamQuestionResponse
import com.internalexam.data.network.ExamResponse
import com.internalexam.ui.components.AppBackground
import com.internalexam.ui.components.AvatarCircle
import com.internalexam.ui.components.ChipText
import com.internalexam.ui.components.ExamTopBar
import com.internalexam.ui.components.GradientHero
import com.internalexam.ui.components.InfoBanner
import com.internalexam.ui.components.LoadingStateCard
import com.internalexam.ui.components.PrimaryAction
import com.internalexam.ui.components.ScreenBottomPadding
import com.internalexam.ui.components.SectionTitle
import com.internalexam.ui.exam.UiState
import com.internalexam.ui.student.formatExamTimeRange
import com.internalexam.ui.theme.AppAmber
import com.internalexam.ui.theme.AppCardBorder
import com.internalexam.ui.theme.AppCoral
import com.internalexam.ui.theme.AppIndigo
import com.internalexam.ui.theme.AppMint
import com.internalexam.ui.theme.AppMuted
import com.internalexam.ui.theme.AppRed
import com.internalexam.ui.theme.AppSurface

private enum class CommentActionType {
    REQUEST_CHANGES,
    REJECT
}

@Composable
fun ApproverDashboardScreen(
    onReviewExam: (ExamResponse) -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: ApproverViewModel = viewModel()
) {
    val state by viewModel.pendingExamsState.collectAsState()
    val isOfflineFallback by viewModel.offlineFallback.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadPendingExams()
    }

    AppBackground {
        if (onBack != null) {
            ExamTopBar("Hàng chờ phê duyệt", onBack)
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarCircle("Duyệt đề", 48, AppIndigo)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Kiểm duyệt đề thi", style = MaterialTheme.typography.titleLarge)
                        Text("Bảng điều khiển Approver", color = AppMuted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                IconButton(onClick = { viewModel.loadPendingExams() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Làm mới", tint = AppIndigo)
                }
            }
        }

        GradientHero(
            "Quy trình 4 mắt (Four-Eyes)",
            "Kiểm tra nội dung câu hỏi, xác minh chữ ký toàn vẹn HMAC-SHA256 và phê duyệt đề trước khi phát hành."
        )

        if (isOfflineFallback) {
            InfoBanner("Đang hiển thị dữ liệu kiểm duyệt mẫu ở chế độ ngoại tuyến.", AppAmber, Icons.Default.Warning)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Đề thi chờ kiểm duyệt")
            TextButton(onClick = { viewModel.loadPendingExams() }) {
                Text("Tải lại", color = AppIndigo, fontWeight = FontWeight.SemiBold)
            }
        }

        when (val uiState = state) {
            is UiState.Loading -> LoadingStateCard("Đang tải danh sách đề thi chờ duyệt...")
            is UiState.Error -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoBanner(uiState.message, AppRed, Icons.Default.Warning)
                PrimaryAction("Thử lại") { viewModel.loadPendingExams() }
            }
            is UiState.Success -> {
                val exams = uiState.data
                if (exams.isEmpty()) {
                    InfoBanner("Hiện chưa có đề thi nào chờ phê duyệt.", AppMint, Icons.Default.CheckCircle)
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(exams, key = { it.id }) { exam ->
                            PendingApprovalExamCard(exam = exam, onClick = { onReviewExam(exam) })
                        }
                        item { Spacer(Modifier.height(ScreenBottomPadding)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingApprovalExamCard(
    exam: ExamResponse,
    onClick: () -> Unit
) {
    val (statusLabel, statusColor) = workflowStatusMeta(exam.status)
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppCardBorder, MaterialTheme.shapes.large)
            .clickable { onClick() }
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    exam.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                ChipText(statusLabel, statusColor)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Mã: ${exam.code} • ${exam.durationMinutes ?: 45} phút • ${exam.totalQuestions ?: exam.questionCount ?: 0} câu",
                    color = AppMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                exam.versionNo?.let { version ->
                    ChipText("v$version", AppIndigo)
                }
            }

            if (!exam.startTime.isNullOrBlank()) {
                Text(
                    "Khung giờ dự kiến: ${formatExamTimeRange(exam.startTime, exam.endTime, exam.durationMinutes)}",
                    color = AppMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    "Mở xem xét chi tiết →",
                    color = AppIndigo,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ApproverExamReviewScreen(
    examId: Long,
    onBack: () -> Unit,
    viewModel: ApproverViewModel = viewModel()
) {
    val detailState by viewModel.reviewDetailState.collectAsState()
    val integrityResult by viewModel.integrityResult.collectAsState()
    val isOfflineFallback by viewModel.offlineFallback.collectAsState()
    val actionInProgress by viewModel.actionInProgress.collectAsState()
    val context = LocalContext.current

    var commentDialogType by remember { mutableStateOf<CommentActionType?>(null) }
    var approveDialogOpen by remember { mutableStateOf(false) }

    LaunchedEffect(examId) {
        viewModel.loadReviewDetail(examId)
    }

    AppBackground {
        ExamTopBar("Thẩm định & Phê duyệt đề", onBack)

        if (isOfflineFallback) {
            InfoBanner("Đang xem trước dữ liệu mẫu Offline. Cần kết nối máy chủ để ghi nhận quyết định duyệt.", AppAmber, Icons.Default.Warning)
        }

        when (val uiState = detailState) {
            is UiState.Loading -> LoadingStateCard("Đang tải hồ sơ đề thi và chữ ký toàn vẹn...")
            is UiState.Error -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoBanner(uiState.message, AppRed, Icons.Default.Warning)
                PrimaryAction("Tải lại") { viewModel.loadReviewDetail(examId) }
            }
            is UiState.Success -> {
                val detail = uiState.data
                val exam = detail.exam
                val (statusLabel, statusColor) = workflowStatusMeta(exam.status)

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = AppSurface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, AppCardBorder, MaterialTheme.shapes.large)
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        exam.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ChipText(statusLabel, statusColor)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ChipText("Mã: ${exam.code}", AppIndigo)
                                    ChipText("v${exam.versionNo ?: 1}", AppIndigo)
                                    ChipText("${detail.questions.size} câu hỏi", AppMint)
                                }
                                Text(
                                    "Thời lượng: ${exam.durationMinutes ?: 45} phút • Điểm/câu: ${exam.scorePerQuestion ?: "1.0"}",
                                    color = AppMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    item {
                        IntegrityVerificationCard(
                            integritySigned = detail.integritySigned == true,
                            verifyResponse = integrityResult,
                            isBusy = actionInProgress,
                            onVerify = {
                                viewModel.verifyIntegrity(exam.id) { _, msg ->
                                    if (!msg.isNullOrBlank()) {
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        )
                    }

                    item {
                        SectionTitle("Nội dung câu hỏi (${detail.questions.size})")
                    }

                    if (detail.questions.isEmpty()) {
                        item {
                            InfoBanner("Đề thi chưa có câu hỏi nào.", AppAmber, Icons.Default.Warning)
                        }
                    } else {
                        items(detail.questions, key = { it.examQuestionId }) { question ->
                            ReviewQuestionCard(question)
                        }
                    }

                    if (detail.approvals.isNotEmpty()) {
                        item { SectionTitle("Lịch sử thẩm định (${detail.approvals.size})") }
                        items(detail.approvals, key = { it.id }) { approval ->
                            ApprovalHistoryCard(approval)
                        }
                    }

                    item {
                        SectionTitle("Quyết định kiểm duyệt")
                        ApprovalActionPanel(
                            examStatus = exam.status,
                            isBusy = actionInProgress,
                            onStartReview = {
                                viewModel.startReview(exam.id) { ok, msg ->
                                    Toast.makeText(
                                        context,
                                        msg ?: if (ok) "Đã chuyển sang trạng thái Đang duyệt." else "Thao tác thất bại.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    if (ok) viewModel.loadReviewDetail(exam.id)
                                }
                            },
                            onApprove = { approveDialogOpen = true },
                            onRequestChanges = { commentDialogType = CommentActionType.REQUEST_CHANGES },
                            onReject = { commentDialogType = CommentActionType.REJECT }
                        )
                    }

                    item { Spacer(Modifier.height(ScreenBottomPadding)) }
                }
            }
        }
    }

    if (approveDialogOpen) {
        var optionalComment by remember { mutableStateOf("") }
        var otpCode by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!actionInProgress) approveDialogOpen = false },
            title = { Text("Xác nhận phê duyệt đề thi", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sau khi phê duyệt, đề thi sẽ được ký HMAC-SHA256 và sẵn sàng cho giáo viên phát hành.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = optionalComment,
                        onValueChange = { optionalComment = it },
                        label = { Text("Ghi chú phê duyệt (không bắt buộc)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) otpCode = it },
                        label = { Text("Mã OTP 2FA (nếu tài khoản đã bật 2FA)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !actionInProgress,
                    onClick = {
                        viewModel.approveExam(
                            examId,
                            optionalComment.ifBlank { null },
                            otpCode.ifBlank { null }
                        ) { ok, msg ->
                            approveDialogOpen = false
                            Toast.makeText(
                                context,
                                msg ?: if (ok) "Đã phê duyệt đề thi!" else "Phê duyệt thất bại.",
                                Toast.LENGTH_SHORT
                            ).show()
                            if (ok) onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppMint)
                ) { Text("Phê duyệt", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(enabled = !actionInProgress, onClick = { approveDialogOpen = false }) { Text("Hủy") }
            }
        )
    }

    commentDialogType?.let { actionType ->
        MandatoryCommentDialog(
            title = if (actionType == CommentActionType.REJECT) "Từ chối đề thi" else "Yêu cầu chỉnh sửa đề thi",
            hint = if (actionType == CommentActionType.REJECT) {
                "Nhập lý do từ chối (tối thiểu ${AppConstants.MIN_REJECTION_COMMENT_LENGTH} ký tự)"
            } else {
                "Nhập yêu cầu sửa đổi cụ thể cho giáo viên (tối thiểu ${AppConstants.MIN_REJECTION_COMMENT_LENGTH} ký tự)"
            },
            confirmText = if (actionType == CommentActionType.REJECT) "Xác nhận từ chối" else "Gửi yêu cầu sửa",
            confirmColor = if (actionType == CommentActionType.REJECT) AppRed else AppAmber,
            minLength = AppConstants.MIN_REJECTION_COMMENT_LENGTH,
            isBusy = actionInProgress,
            onDismiss = { commentDialogType = null },
            onConfirm = { comment ->
                val callback: (Boolean, String?) -> Unit = { ok, msg ->
                    commentDialogType = null
                    Toast.makeText(
                        context,
                        msg ?: if (ok) "Đã gửi phản hồi kiểm duyệt." else "Thao tác thất bại.",
                        Toast.LENGTH_SHORT
                    ).show()
                    if (ok) onBack()
                }
                if (actionType == CommentActionType.REJECT) {
                    viewModel.rejectExam(examId, comment, callback)
                } else {
                    viewModel.requestChanges(examId, comment, callback)
                }
            }
        )
    }
}

@Composable
private fun IntegrityVerificationCard(
    integritySigned: Boolean,
    verifyResponse: com.internalexam.data.network.ExamIntegrityVerifyResponse?,
    isBusy: Boolean,
    onVerify: () -> Unit
) {
    val bannerColor = when {
        verifyResponse != null && verifyResponse.valid -> AppMint
        verifyResponse != null && !verifyResponse.valid -> AppRed
        integritySigned -> AppIndigo
        else -> AppAmber
    }
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, bannerColor.copy(alpha = 0.4f), MaterialTheme.shapes.large)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, null, tint = bannerColor, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tính toàn vẹn phiên bản đề", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                ChipText(
                    when {
                        verifyResponse?.valid == true -> "HMAC Hợp lệ"
                        verifyResponse?.valid == false -> "Sai chữ ký!"
                        integritySigned -> "Đã ký HMAC"
                        else -> "Chờ ký"
                    },
                    bannerColor
                )
            }
            verifyResponse?.let { res ->
                Text(
                    "Tag: ${res.integrityTag?.take(24) ?: "--"}... • Thời điểm: ${res.verifiedAt ?: "--"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppMuted
                )
            }
            OutlinedButton(
                onClick = onVerify,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Default.VerifiedUser, null, modifier = Modifier.size(16.dp), tint = AppIndigo)
                Spacer(Modifier.width(6.dp))
                Text("Xác minh chữ ký HMAC-SHA256")
            }
        }
    }
}

@Composable
private fun ReviewQuestionCard(question: ExamQuestionResponse) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppCardBorder, MaterialTheme.shapes.medium)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Câu ${question.orderIndex ?: question.questionId}",
                    fontWeight = FontWeight.Bold,
                    color = AppIndigo
                )
                Text(
                    "${question.score ?: "1.0"} điểm • ${question.difficulty ?: "MEDIUM"}",
                    color = AppMuted,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Text(question.content, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            question.answers.orEmpty().forEachIndexed { idx, ans ->
                val prefix = ('A'.code + idx).toChar()
                val isCorrect = ans.correct == true
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "$prefix. ${ans.content}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCorrect) AppMint else AppMuted,
                        modifier = Modifier.weight(1f)
                    )
                    if (isCorrect) {
                        ChipText("Đáp án đúng", AppMint)
                    }
                }
            }
        }
    }
}

@Composable
private fun ApprovalHistoryCard(approval: ExamApprovalResponse) {
    val (_, color) = workflowStatusMeta(approval.decision)
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppCardBorder, MaterialTheme.shapes.medium)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Default.History, null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        approval.approverFullName ?: approval.approverUsername ?: "Kiểm duyệt viên",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    ChipText(approval.decision, color)
                }
                if (!approval.comment.isNullOrBlank()) {
                    Text(approval.comment, style = MaterialTheme.typography.bodySmall)
                }
                approval.decidedAt?.let {
                    Text(it.replace("T", " ").take(16), color = AppMuted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun ApprovalActionPanel(
    examStatus: String?,
    isBusy: Boolean,
    onStartReview: () -> Unit,
    onApprove: () -> Unit,
    onRequestChanges: () -> Unit,
    onReject: () -> Unit
) {
    val normalized = examStatus?.trim()?.uppercase().orEmpty()
    val canStartReview = normalized == ExamWorkflowStatus.SUBMITTED
    val canReviewDecision = normalized == ExamWorkflowStatus.SUBMITTED || normalized == ExamWorkflowStatus.IN_REVIEW
    val (statusLabel, _) = workflowStatusMeta(examStatus)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!canReviewDecision) {
            InfoBanner(
                "Đề thi đang ở trạng thái \"$statusLabel\", không thể thực hiện thao tác kiểm duyệt.",
                AppMuted,
                Icons.Default.Warning
            )
            return
        }
        if (canStartReview) {
            OutlinedButton(
                onClick = onStartReview,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Nhận thẩm định (Start Review)", fontWeight = FontWeight.SemiBold)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onApprove,
                enabled = canReviewDecision && !isBusy,
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = AppMint)
            ) {
                Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Phê duyệt", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onRequestChanges,
                enabled = canReviewDecision && !isBusy,
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AppAmber)
            ) {
                Icon(Icons.Default.EditNote, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Yêu cầu sửa")
            }
        }
        OutlinedButton(
            onClick = onReject,
            enabled = canReviewDecision && !isBusy,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AppRed)
        ) {
            Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Từ chối đề thi", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun MandatoryCommentDialog(
    title: String,
    hint: String,
    confirmText: String,
    confirmColor: Color,
    minLength: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var comment by remember { mutableStateOf("") }
    val trimmedLength = comment.trim().length
    val isValid = trimmedLength >= minLength

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(hint, style = MaterialTheme.typography.bodySmall, color = AppMuted)
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Lý do / Ghi chú *") },
                    isError = comment.isNotEmpty() && !isValid,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
                Text(
                    "$trimmedLength/$minLength ký tự tối thiểu",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isValid) AppMint else AppRed
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(comment.trim()) },
                enabled = isValid && !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = confirmColor)
            ) { Text(confirmText, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) { Text("Hủy") }
        }
    )
}

fun workflowStatusMeta(status: String?): Pair<String, Color> {
    return when (status?.trim()?.uppercase()) {
        ExamWorkflowStatus.DRAFT -> "Bản nháp" to AppMuted
        ExamWorkflowStatus.SUBMITTED, "PENDING_REVIEW" -> "Chờ duyệt" to AppAmber
        ExamWorkflowStatus.IN_REVIEW, "STARTED_REVIEW" -> "Đang duyệt" to AppIndigo
        ExamWorkflowStatus.CHANGES_REQUESTED -> "Cần chỉnh sửa" to AppCoral
        ExamWorkflowStatus.APPROVED -> "Đã duyệt" to AppMint
        ExamWorkflowStatus.SCHEDULED -> "Đã lên lịch" to AppIndigo
        ExamWorkflowStatus.RELEASED, "ACTIVE" -> "Đang phát hành" to AppMint
        ExamWorkflowStatus.REJECTED -> "Bị từ chối" to AppRed
        ExamWorkflowStatus.REVOKED -> "Đã thu hồi" to AppRed
        ExamWorkflowStatus.CLOSED -> "Đã đóng" to AppMuted
        else -> (status?.takeIf { it.isNotBlank() } ?: "Bản nháp") to AppMuted
    }
}
