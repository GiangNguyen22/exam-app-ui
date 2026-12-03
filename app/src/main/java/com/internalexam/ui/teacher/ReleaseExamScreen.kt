package com.internalexam.ui.teacher

import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.internalexam.data.AppConstants
import com.internalexam.data.ExamAttemptStore
import com.internalexam.data.ExamWorkflowStatus
import com.internalexam.data.network.ExamReleaseResponse
import com.internalexam.ui.approver.workflowStatusMeta
import com.internalexam.ui.components.AppBackground
import com.internalexam.ui.components.ChipText
import com.internalexam.ui.components.ExamTopBar
import com.internalexam.ui.components.InfoBanner
import com.internalexam.ui.components.LoadingStateCard
import com.internalexam.ui.components.PrimaryAction
import com.internalexam.ui.components.ScreenBottomPadding
import com.internalexam.ui.components.SectionTitle
import com.internalexam.ui.exam.UiState
import com.internalexam.ui.theme.AppAmber
import com.internalexam.ui.theme.AppCardBorder
import com.internalexam.ui.theme.AppIndigo
import com.internalexam.ui.theme.AppMint
import com.internalexam.ui.theme.AppMuted
import com.internalexam.ui.theme.AppRed
import com.internalexam.ui.theme.AppSurface
import java.util.Calendar
import java.util.TimeZone

private enum class ReleaseRevokeTarget {
    SINGLE_RELEASE,
    ALL_RELEASES
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReleaseExamScreen(
    viewModel: TeacherExamViewModel = viewModel(),
    onBack: () -> Unit
) {
    val exam = ExamAttemptStore.selectedExam.value
    val groups by viewModel.groupsState.collectAsState()
    val releasesState by viewModel.releasesState.collectAsState()
    val isOfflineReleases by viewModel.releasesOfflineFallback.collectAsState()
    val context = LocalContext.current

    if (exam == null) {
        AppBackground {
            ExamTopBar("Phát hành đề thi", onBack)
            InfoBanner("Không tìm thấy thông tin đề thi được chọn.", AppRed, Icons.Default.Warning)
        }
        return
    }

    val startDt = remember(exam.id) { exam.startTime.parseExamDateTime() }
    var startDateMillis by remember(exam.id) { mutableStateOf(startDt?.dateMillis ?: System.currentTimeMillis()) }
    var startHour by remember(exam.id) { mutableIntStateOf(startDt?.hour ?: 8) }
    var startMinute by remember(exam.id) { mutableIntStateOf(startDt?.minute ?: 0) }

    val endDt = remember(exam.id) { exam.endTime.parseExamDateTime() }
    var endDateMillis by remember(exam.id) { mutableStateOf(endDt?.dateMillis ?: System.currentTimeMillis() + 7_200_000L) }
    var endHour by remember(exam.id) { mutableIntStateOf(endDt?.hour ?: 17) }
    var endMinute by remember(exam.id) { mutableIntStateOf(endDt?.minute ?: 0) }

    var selectedGroupIds by remember(exam.id) { mutableStateOf(exam.groupIds.orEmpty().toSet()) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    var revokeTarget by remember { mutableStateOf<Pair<ReleaseRevokeTarget, Long?>?>(null) }

    LaunchedEffect(exam.id) {
        viewModel.loadCatalogs()
        viewModel.loadReleases(exam.id)
    }

    val (workflowLabel, workflowColor) = workflowStatusMeta(exam.status)
    val canRelease = ExamWorkflowStatus.isReleasable(exam.status)

    AppBackground {
        ExamTopBar("Quản lý phát hành & Thu hồi", onBack)

        if (isOfflineReleases) {
            InfoBanner(AppConstants.MSG_OFFLINE_DEMO_RELEASE, AppAmber, Icons.Default.Warning)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = AppSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AppCardBorder, MaterialTheme.shapes.large)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(exam.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        ChipText(workflowLabel, workflowColor)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChipText("Mã: ${exam.code}", AppIndigo)
                        ChipText("v${exam.versionNo ?: 1}", AppIndigo)
                    }
                }
            }

            if (!canRelease) {
                InfoBanner(
                    "Đề thi đang ở trạng thái \"$workflowLabel\". Cần được Approver phê duyệt (APPROVED) trước khi phát hành cho lớp.",
                    AppAmber,
                    Icons.Default.Warning
                )
            }

            if (errorMessage != null) {
                InfoBanner(errorMessage.orEmpty(), AppRed, Icons.Default.Warning)
            }

            SectionTitle("Phát hành ca thi mới")
            GroupSelector(
                groups = groups,
                loading = false,
                selectedGroupIds = selectedGroupIds,
                onSelectionChanged = {
                    selectedGroupIds = it
                    errorMessage = null
                }
            )

            DateTimeField(
                dateMillis = startDateMillis,
                hour = startHour,
                minute = startMinute,
                label = "Thời gian bắt đầu mở ca thi",
                onPickDate = { showStartDatePicker = true },
                onPickTime = { showStartTimePicker = true }
            )

            DateTimeField(
                dateMillis = endDateMillis,
                hour = endHour,
                minute = endMinute,
                label = "Thời gian đóng ca thi",
                onPickDate = { showEndDatePicker = true },
                onPickTime = { showEndTimePicker = true }
            )

            PrimaryAction(
                text = if (isSubmitting) "Đang phát hành..." else "Phát hành cho nhóm đã chọn",
                enabled = canRelease && !isSubmitting && selectedGroupIds.isNotEmpty()
            ) {
                isSubmitting = true
                errorMessage = null
                val startFormatted = formatDateTime(startDateMillis, startHour, startMinute)
                val endFormatted = formatDateTime(endDateMillis, endHour, endMinute)
                viewModel.releaseExam(
                    examId = exam.id,
                    groupIds = selectedGroupIds.toList(),
                    startTime = startFormatted,
                    endTime = endFormatted
                ) { ok, msg ->
                    isSubmitting = false
                    if (ok) {
                        Toast.makeText(context, msg ?: "Phát hành đề thi thành công!", Toast.LENGTH_SHORT).show()
                    } else {
                        errorMessage = msg ?: "Phát hành thất bại."
                    }
                }
            }

            SectionTitle("Danh sách ca phát hành")
            when (val relState = releasesState) {
                is UiState.Loading -> LoadingStateCard("Đang tải danh sách ca phát hành...")
                is UiState.Error -> InfoBanner(relState.message, AppRed, Icons.Default.Warning)
                is UiState.Success -> {
                    val releases = relState.data
                    if (releases.isEmpty()) {
                        InfoBanner("Chưa có ca phát hành nào cho đề thi này.", AppIndigo, Icons.Default.Schedule)
                    } else {
                        releases.forEach { release ->
                            ReleaseItemCard(
                                release = release,
                                onRevoke = { revokeTarget = ReleaseRevokeTarget.SINGLE_RELEASE to release.id }
                            )
                        }
                    }

                    val hasActiveReleases = releases.any {
                        it.status.equals(ExamWorkflowStatus.RELEASED, ignoreCase = true) ||
                            it.status.equals(ExamWorkflowStatus.SCHEDULED, ignoreCase = true)
                    }
                    if (hasActiveReleases || exam.status.equals(ExamWorkflowStatus.APPROVED, ignoreCase = true)) {
                        OutlinedButton(
                            onClick = { revokeTarget = ReleaseRevokeTarget.ALL_RELEASES to null },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AppRed)
                        ) {
                            Icon(Icons.Default.Block, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Thu hồi khẩn cấp toàn bộ đề thi", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(ScreenBottomPadding))
        }
    }

    if (showStartDatePicker) {
        Material3DatePickerModal(
            initialDateMillis = startDateMillis,
            onDismiss = { showStartDatePicker = false },
            onConfirm = { pickedMillis ->
                startDateMillis = pickedMillis
                showStartDatePicker = false
            }
        )
    }

    if (showEndDatePicker) {
        Material3DatePickerModal(
            initialDateMillis = endDateMillis,
            onDismiss = { showEndDatePicker = false },
            onConfirm = { pickedMillis ->
                endDateMillis = pickedMillis
                showEndDatePicker = false
            }
        )
    }

    if (showStartTimePicker) {
        Material3TimePickerModal(
            initialHour = startHour,
            initialMinute = startMinute,
            onDismiss = { showStartTimePicker = false },
            onConfirm = { h, m ->
                startHour = h
                startMinute = m
                showStartTimePicker = false
            }
        )
    }

    if (showEndTimePicker) {
        Material3TimePickerModal(
            initialHour = endHour,
            initialMinute = endMinute,
            onDismiss = { showEndTimePicker = false },
            onConfirm = { h, m ->
                endHour = h
                endMinute = m
                showEndTimePicker = false
            }
        )
    }

    revokeTarget?.let { (targetType, releaseId) ->
        RevokeReasonDialog(
            title = if (targetType == ReleaseRevokeTarget.SINGLE_RELEASE) {
                "Thu hồi ca phát hành"
            } else {
                "Thu hồi khẩn cấp toàn đề thi"
            },
            message = if (targetType == ReleaseRevokeTarget.SINGLE_RELEASE) {
                "Học sinh trong nhóm này sẽ không thể vào làm bài và các phiên đang thi (DOING) sẽ bị hủy."
            } else {
                "Toàn bộ ca phát hành đang mở và phiên đề đã duyệt sẽ bị thu hồi ngay lập tức."
            },
            onDismiss = { revokeTarget = null },
            onConfirm = { reason ->
                revokeTarget = null
                if (targetType == ReleaseRevokeTarget.SINGLE_RELEASE && releaseId != null) {
                    viewModel.revokeRelease(exam.id, releaseId, reason) { ok, msg ->
                        Toast.makeText(context, msg ?: if (ok) "Đã thu hồi ca phát hành." else "Thu hồi thất bại.", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    viewModel.revokeExamReleases(exam.id, reason) { ok, msg ->
                        Toast.makeText(context, msg ?: if (ok) "Đã thu hồi toàn bộ đề thi." else "Thu hồi thất bại.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}

@Composable
private fun ReleaseItemCard(
    release: ExamReleaseResponse,
    onRevoke: () -> Unit
) {
    val (statusLabel, statusColor) = workflowStatusMeta(release.status)
    val canRevoke = release.status.equals(ExamWorkflowStatus.RELEASED, ignoreCase = true) ||
        release.status.equals(ExamWorkflowStatus.SCHEDULED, ignoreCase = true)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppCardBorder, MaterialTheme.shapes.large)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    release.groupName ?: "Nhóm #${release.groupId ?: "--"}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    release.versionNo?.let { ChipText("v$it", AppIndigo) }
                    ChipText(statusLabel, statusColor)
                }
            }
            Text(
                "Mở: ${reportDate(release.startTime)} • Đóng: ${reportDate(release.endTime)}",
                color = AppMuted,
                style = MaterialTheme.typography.bodySmall
            )
            if (!release.revokeReason.isNullOrBlank()) {
                Text(
                    "Lý do thu hồi: ${release.revokeReason}",
                    color = AppRed,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }
            if (canRevoke) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(
                        onClick = onRevoke,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppRed),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Default.Block, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Thu hồi ca này")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Material3DatePickerModal(
    initialDateMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialDateMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val utcMillis = state.selectedDateMillis ?: initialDateMillis
                val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
                val localCal = Calendar.getInstance().apply {
                    set(utcCal.get(Calendar.YEAR), utcCal.get(Calendar.MONTH), utcCal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onConfirm(localCal.timeInMillis)
            }) { Text("Chọn", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Material3TimePickerModal(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chọn giờ", fontWeight = FontWeight.Bold) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text("Xác nhận", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

@Composable
private fun RevokeReasonDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    val trimmedLength = reason.trim().length
    val isValid = trimmedLength >= AppConstants.MIN_REVOKE_REASON_LENGTH

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(message, style = MaterialTheme.typography.bodySmall, color = AppMuted)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Lý do thu hồi *") },
                    isError = reason.isNotEmpty() && !isValid,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Text(
                    "$trimmedLength/${AppConstants.MIN_REVOKE_REASON_LENGTH} ký tự tối thiểu",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isValid) AppMint else AppRed
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim()) },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = AppRed)
            ) { Text("Xác nhận thu hồi", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}
