# NHẬT KÝ TÍNH NĂNG & THAY ĐỔI MÃ NGUỒN (FEATURE & CODE CHANGELOG)

> **Dự án**: Hệ thống Phê duyệt & Phát hành Đề thi An toàn (Exam Application & Backend)  
> **Quy tắc bắt buộc**: Mọi tính năng thêm mới, cải tiến, tái cấu trúc (refactoring) hoặc sửa đổi logic nghiệp vụ **BẮT BUỘC** phải được ghi lại vào tài liệu này.

---

## 1. QUY CHUẨN GHI NHẬT KÝ THAY ĐỔI
Mỗi bản ghi thay đổi cần bao gồm các thông tin:
1. **Mã Task & Tên Tính Năng**: (Ví dụ `TASK-S6-B: Refresh Token Rotation`).
2. **Ngày thực hiện & Người thực hiện**: `YYYY-MM-DD` | `Author`.
3. **Mục đích & Lý do**: Tại sao thêm mới hoặc sửa đổi.
4. **Mô tả chi tiết chức năng (What was changed/added)**:
   - Nghiệp vụ hoạt động như thế nào.
   - Luồng dữ liệu mới.
5. **Danh sách Files thay đổi**:
   - Backend files (Controller, Service, Entity, DTO, Config).
   - Android files (Screens, ViewModels, Components, Network, Monitors).
6. **Thay đổi Hợp đồng API (API Contracts)**:
   - Endpoint mới / sửa đổi (Method, Path, Request, Response, Status Codes).
7. **Quy tắc Bảo mật & Kiểm thử**:
   - Các kịch bản test đã chạy để nghiệm thu tính năng.

---

## 2. BẢNG TỔNG HỢP CÁC TÍNH NĂNG & SỬA ĐỔI

| Mã Task | Tên tính năng / Sửa đổi | Phạm vi | Ngày | Trạng thái |
| :--- | :--- | :---: | :---: | :---: |
| `TASK-S1` | Cách ly Secret, đưa DB credentials & JWT secret vào `.env` | Backend | 2026-11-23 | **Hoàn thành** |
| `TASK-S2` | Network Security Config & Chặn cleartext HTTP | Android | 2026-11-23 | **Hoàn thành** |
| `TASK-S3` | Lưu trữ Token an toàn bằng Android Keystore (AES-256-GCM) | Android | 2026-11-23 | **Hoàn thành** |
| `TASK-S4` | Kiểm tra quyền sở hữu đề thi (Anti-IDOR) | Backend | 2026-11-23 | **Hoàn thành** |
| `TASK-S5` | Bảo vệ endpoint `/uploads/**` & Kiểm tra Magic Bytes file ảnh | Backend | 2026-11-23 | **Hoàn thành** |
| `TASK-S6-A` | Giới hạn tần suất gọi API (Rate Limit) & Khóa Brute-Force | Backend | 2026-11-24 | **Hoàn thành** |
| `TASK-S6-B` | Cặp Access Token (15p) & Refresh Token Rotation (7 ngày) | Backend & Android | 2026-11-24 | **Hoàn thành** |
| `TASK-S7` | Chuẩn hóa Enum sự kiện giám sát phòng thi | Backend & Android | 2026-11-24 | **Hoàn thành** |
| `TASK-S8, S9` | Mã hóa AES-256-GCM bộ đệm offline & Xóa trắng sau nộp bài | Android | 2026-12-03 | **Hoàn thành** |
| `TASK-T2` | Quản lý phiên bản đề (`ExamVersion`) & Khóa sửa khi gửi duyệt | Backend & Android | 2026-12-03 | **Hoàn thành** |
| `TASK-T6` | Mã hóa nội dung câu hỏi CSDL bằng AES-256-GCM | Backend | 2026-12-03 | **Hoàn thành** |
| `TASK-T1, T3`| Phê duyệt đề thi Maker-Checker (Role Approver) | Backend & Android | 2026-12-03 | **Hoàn thành** |
| `TASK-T4` | Kiểm tra tính toàn vẹn đề thi bằng HMAC-SHA256 | Backend & Android | 2026-12-03 | **Hoàn thành** |
| `TASK-T5` | Quản lý phát hành theo lớp & Thu hồi đề thi khẩn cấp | Backend & Android | 2026-12-03 | **Hoàn thành** |
| `TASK-T8` | Giao diện Approver kiểm duyệt & Teacher phát hành/thu hồi đề | Android | 2026-12-03 | **Hoàn thành** |
| `TASK-T9` | Chống gian lận Client: ScreenCaptureCallback, xóa Clipboard, Split-Screen | Android | 2026-12-03 | **Hoàn thành** |
| `TASK-T10`| Giám sát Live Proctoring qua WebSocket STOMP & Cảnh báo tức thì | Backend & Android | 2026-12-03 | **Hoàn thành** |
| `TASK-T11, T12, T13` | Security Suite, Tài liệu kỹ thuật & Rà soát Secrets | Backend & Android | 2026-12-03 | **Hoàn thành** |
| `TASK-T16` | Device Binding (`X-Device-Id`) & Android Lock Task / Kiosk Mode | Backend & Android | 2026-12-07 | **Hoàn thành** |
| `TASK-T14` | Xác thực đa yếu tố MFA / TOTP 2FA cho `ADMIN` & `APPROVER` | Backend & Android | 2026-12-07 | **Hoàn thành** |
| `TASK-T18` | Xuất báo cáo Kết quả thi & Nhật ký Audit ra file Excel (`.xlsx`) và PDF | Backend & Android | 2026-12-07 | **Hoàn thành** |

---

## 3. CHI TIẾT TỪNG TÍNH NĂNG VÀ SỬA ĐỔI

*(Khi bạn hoặc AI hoàn thành một task, hãy bổ sung mục chi tiết vào đây theo template chuẩn dưới đây)*

```markdown
### [TASK-XXX] Tên Chức Năng Cụ Thể
* **Ngày thực hiện**: YYYY-MM-DD
* **Người thực hiện**: ...
* **Phạm vi tác động**: Backend / Android / Cả hai

#### 1. Mô tả chi tiết chức năng:
- Mô tả chức năng làm gì, giải quyết vấn đề gì...
- Chi tiết logic nghiệp vụ hoặc thuật toán mới...

#### 2. Danh sách file thay đổi:
- **Tạo mới**:
  - `path/to/NewFile.java`
- **Chỉnh sửa**:
  - `path/to/ModifiedFile.kt`

#### 3. Thay đổi API Contract (nếu có):
- **POST `/api/example`**:
  - Request: `{ "field": "value" }`
  - Response: `{ "success": true, "data": ... }`

#### 4. Kiểm thử & Đảm bảo chất lượng:
- Unit test / Integration test đã viết: ...
- Kết quả test: PASS 100%.
```

---

### [2026-12-03] Phase 5 Android: Client Security Hardening, Encrypted Offline Buffers & Approver/Release Workflow UI
* **Ngày thực hiện**: 2026-12-03
* **Phạm vi tác động**: Android

#### 1. Mô tả chi tiết chức năng:
- **Mã hóa bộ đệm ngoại tuyến AES-256-GCM & Tự xóa sau nộp bài**:
  - `ExamAttemptStore` và `ProctoringEventBuffer` mã hóa toàn bộ payload JSON bằng `KeystoreCryptoManager` với tiền tố `ENC_V1:` trước khi ghi `SharedPreferences`, đồng thời xóa sạch sau khi nộp bài thành công (`flushAndClear` / `reset`).
  - `NetworkMonitor` ghi nhận trực tiếp sự kiện `CONNECTION_LOST` / `CONNECTION_RESTORED` và tự động flush khi kết nối khôi phục trong lúc đang thi.
- **Bảo vệ chống gian lận phía Client (`ScreenCaptureManager`, `ExamTakingScreen`)**:
  - Bật `FLAG_SECURE`, đăng ký `Activity.ScreenCaptureCallback` (Android 14+ với quyền `DETECT_SCREEN_CAPTURE`), vô hiệu hóa bôi đen/sao chép câu hỏi (`DisableSelection`), xóa sạch Clipboard khi vào/rời màn hình thi, phát hiện chế độ chia đôi màn hình (`SPLIT_SCREEN_DETECTED`), và chuẩn hóa URL ảnh qua `ApiClient.resolveMediaUrl`.
  - Xử lý HTTP `409`/`403` cho các ca thi bị thu hồi (`REVOKED` / `CANCELLED`) ở màn hình phòng chờ, đang thi và nộp bài.
- **Giao diện Phê duyệt (Approver) & Quản lý Phát hành/Thu hồi (Teacher)**:
  - Bổ sung `Role.APPROVER`, điều hướng và màn hình `ApproverDashboardScreen` + `ApproverExamReviewScreen` (xem câu hỏi, xác minh chữ ký toàn vẹn HMAC-SHA256, lịch sử duyệt, bắt buộc lý do ≥ 10 ký tự khi từ chối hoặc yêu cầu chỉnh sửa).
  - Bổ sung `ReleaseExamScreen` với Material 3 `DatePickerDialog` / `TimePicker`, chọn nhiều nhóm sinh viên, danh sách ca phát hành và thu hồi ca đơn lẻ / toàn bộ khẩn cấp (bắt buộc lý do ≥ 5 ký tự).
  - Cập nhật `TeacherExamListScreen` hiển thị trạng thái workflow + version `v{n}`, nút `Gửi duyệt`, khóa sửa khi không ở trạng thái chỉnh sửa được, và nút `Phát hành / Thu hồi`.
  - Cập nhật `AuthViewModel` lưu đầy đủ `refreshToken` khi đăng nhập để kích hoạt Refresh Token Rotation.

#### 2. Danh sách file thay đổi:
- **Tạo mới**:
  - `app/src/main/java/com/internalexam/data/AppConstants.kt`
  - `app/src/main/java/com/internalexam/monitor/ScreenCaptureManager.kt`
  - `app/src/main/java/com/internalexam/ui/approver/ApproverViewModel.kt`
  - `app/src/main/java/com/internalexam/ui/approver/ApproverScreens.kt`
  - `app/src/main/java/com/internalexam/ui/teacher/ReleaseExamScreen.kt`
  - `app/src/test/java/com/internalexam/ClientSecurityBufferAndRoleTest.kt`
- **Chỉnh sửa**:
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/java/com/internalexam/data/ExamAttemptStore.kt`
  - `app/src/main/java/com/internalexam/data/auth/AuthRoleMappers.kt`
  - `app/src/main/java/com/internalexam/data/network/ApiClient.kt`
  - `app/src/main/java/com/internalexam/data/network/AuthApi.kt`
  - `app/src/main/java/com/internalexam/data/network/AuthModels.kt`
  - `app/src/main/java/com/internalexam/model/mock/MockData.kt`
  - `app/src/main/java/com/internalexam/monitor/AppLifecycleMonitor.kt`
  - `app/src/main/java/com/internalexam/monitor/NetworkMonitor.kt`
  - `app/src/main/java/com/internalexam/monitor/ProctoringEventBuffer.kt`
  - `app/src/main/java/com/internalexam/navigation/InternalExamApp.kt`
  - `app/src/main/java/com/internalexam/ui/admin/AdminComponents.kt`
  - `app/src/main/java/com/internalexam/ui/admin/AdminScreens.kt`
  - `app/src/main/java/com/internalexam/ui/admin/AdminUtils.kt`
  - `app/src/main/java/com/internalexam/ui/auth/AuthViewModel.kt`
  - `app/src/main/java/com/internalexam/ui/profile/ProfileScreen.kt`
  - `app/src/main/java/com/internalexam/ui/student/StudentScreens.kt`
  - `app/src/main/java/com/internalexam/ui/teacher/TeacherScreens.kt`
  - `app/src/main/java/com/internalexam/ui/teacher/TeacherViewModels.kt`

#### 3. Kiểm thử & Đảm bảo chất lượng:
- Unit test (`ClientSecurityBufferAndRoleTest`, `KeystoreCryptoManagerTest`, `SessionManagerAndAuthenticatorTest`): 10/10 PASS.
- Android build (`./gradlew.bat test assembleDebug`): BUILD SUCCESSFUL.

---

### [2026-12-03] Phase 6 Android: Realtime WebSocket/STOMP Proctoring Monitor, Direct Student Alerts & URL Audit
* **Ngày thực hiện**: 2026-12-03
* **Phạm vi tác động**: Android

#### 1. Mô tả chi tiết chức năng:
- **STOMP WebSocket Live Proctoring (`ProctoringStompClient`)**:
  - Kết nối `ws(s)://<host>/ws-proctoring` kèm JWT Bearer trên cả HTTP Upgrade lẫn frame `CONNECT`.
  - Màn hình `LiveMonitoringScreen` lắng nghe luồng realtime `/topic/exam/{examId}/monitor` (có đồng bộ REST dự phòng và chế độ Demo Offline), hiển thị `cheatRiskScore`, `riskLevel` (`LOW`/`MEDIUM`/`HIGH`/`CRITICAL`), thanh Giả lập Sự kiện vi phạm nhanh và nút `Gửi cảnh báo` trực tiếp tới thí sinh.
  - Màn hình `ExamTakingScreen` lắng nghe kênh `/queue/student/{studentId}/alerts` (kèm fallback `/my-alerts`) và bật hộp thoại cảnh báo ngay trên màn hình làm bài khi giáo viên gửi nhắc nhở.
- **Rà soát Secret & IP hardcode**: Loại bỏ URL IP nội bộ hardcode cuối cùng tại `TeacherScreens.kt` (chuyển sang `ApiClient.resolveMediaUrl`), cập nhật `.gitignore` chặn `.env`, keystore và file backup `.sql`.

#### 2. Danh sách file thay đổi:
- **Tạo mới**: `app/src/main/java/com/internalexam/monitor/ProctoringStompClient.kt`
- **Chỉnh sửa**: `ApiClient.kt`, `AuthApi.kt`, `AuthModels.kt`, `TeacherViewModels.kt`, `TeacherScreens.kt`, `StudentScreens.kt`, `.gitignore`, `ke_hoach_phat_trien.md`, `FEATURE_CHANGELOG.md`

---

### [TASK-T16] Phase 7: Device Binding (`X-Device-Id`) & Android Lock Task / Kiosk Mode
* **Ngày thực hiện**: 2026-12-07
* **Phạm vi tác động**: Android & Backend
* **Tóm tắt**:
  - Tạo `DeviceIdentityProvider.kt` (lưu mã hóa AES-256-GCM + AAD, tách biệt session logout) và gắn OkHttp Interceptor tự động gửi `X-Device-Id` trong `ApiClient.kt`.
  - Tạo `KioskModeManager.kt` bật `startLockTask()` khi vào `ExamTakingScreen`, phát hiện thoát khóa màn hình (`KIOSK_EXITED`) và nhả khóa khi nộp bài/rời thi.
  - Đồng bộ `SecurityEventType` (`DEVICE_MISMATCH_DETECTED`, `KIOSK_EXITED`) và hiển thị thông báo rõ ràng khi bị chặn `403` do sai thiết bị.
  - Bổ sung unit test trong `ClientSecurityBufferAndRoleTest.kt` (**18/18 tests PASS**, `assembleDebug` thành công).

---

### [TASK-T14] Phase 7: Xác thực Đa yếu tố MFA / TOTP 2FA cho `ADMIN` & `APPROVER`
* **Ngày thực hiện**: 2026-12-07
* **Phạm vi tác động**: Android & Backend
* **Tóm tắt**:
  - Cập nhật `AuthModels.kt`, `AuthApi.kt`, `ApiClient.kt` hỗ trợ `mfaRequired`, `mfaChallengeToken`, `setupMfa`, `confirmMfa`, `disableMfa`, `verifyMfaLogin`, và `otpCode` khi phê duyệt đề thi.
  - Nâng cấp `LoginScreen`/`AuthViewModel` xử lý bước xác thực OTP 6 số, `ProfileScreen`/`ProfileViewModel` quản lý bật/tắt 2FA cho `ADMIN`/`APPROVER`, và `ApproverExamReviewScreen` nhập OTP khi ký duyệt đề.
  - Xác minh `.\gradlew.bat testDebugUnitTest assembleDebug` (**18/18 tests PASS**, `BUILD SUCCESSFUL`).

---

### [TASK-T17] Cải tiến Audit Log: Mô tả tiếng Việt (`description`), `meta` JSON và Bộ lọc Admin UI
* **Ngày thực hiện**: 2026-12-07
* **Phạm vi tác động**: Android & Backend
* **Tóm tắt**:
  - Cập nhật `AuthModels.kt` (thêm `description`, `meta` vào `AuditLogResponse`), `AuthApi.kt` và `ApiClient.kt` (thêm query tùy chọn `action`, `resourceType` cho `getAuditLogs`).
  - Tạo `AuditLogFormatter.kt` xử lý hiển thị tiếng Việt, fallback cho bản ghi audit cũ (`description == null`), định dạng đối tượng và trạng thái kết quả.
  - Nâng cấp `AuditLogCard` trong `AdminComponents.kt` (badge `Cho phép`/`Từ chối`/`Lỗi`, mô tả rõ ràng, người thực hiện · đối tượng, lý do/chi tiết) và bổ sung bộ lọc `FilterChip` trong `AdminAuditLogScreen` (`AdminScreens.kt`) + `AdminAuditLogViewModel` (`AdminViewModels.kt`).
  - Bổ sung unit test trong `AuditLogFormatterTest.kt` và xác minh `.\gradlew.bat testDebugUnitTest assembleDebug` (**BUILD SUCCESSFUL**).

---

### [TASK-T18] Xuất báo cáo Kết quả thi & Nhật ký Audit ra file Excel (`.xlsx`) và PDF
* **Ngày thực hiện**: 2026-12-07
* **Phạm vi tác động**: Android & Backend
* **Tóm tắt**:
  - Thêm `@Streaming ResponseBody` endpoints và `downloadBytes` (`Dispatchers.IO`) trong `AuthApi.kt` & `ApiClient.kt` cho 4 API xuất Excel/PDF.
  - Tạo `LocalReportExporter.kt` sinh `.xlsx` (OOXML `ZipOutputStream`, kèm lọc công thức `=`, `+`, `-`, `@`) và `.pdf` (`PdfDocument`) làm fallback ngoại tuyến khi gặp `IOException`.
  - Tạo component dùng chung `ReportExportBar.kt` (`ReportExportActionRow` với nút **Xuất Excel** / **Xuất PDF** và `rememberReportExportLauncher` dùng `ActivityResultContracts.CreateDocument` ghi stream trên `Dispatchers.IO`).
  - Nâng cấp `ReportDashboardScreen` / `TeacherReportViewModel` (thêm thanh `FilterChip` chọn đề thi + 2 nút xuất báo cáo) và `AdminAuditLogScreen` / `AdminAuditLogViewModel` (thêm 2 nút xuất báo cáo giữ bộ lọc `action`/`resourceType`), đồng thời cập nhật `AuditLogFormatter.kt`.
  - Bổ sung unit test trong `ClientSecurityBufferAndRoleTest.kt` và xác minh `.\gradlew.bat testDebugUnitTest assembleDebug` (**24/24 unit tests PASS**, `BUILD SUCCESSFUL`).

---

### [UI-RBAC] Hoàn thiện Ma trận Phân quyền RBAC trên màn hình Admin Android
* **Ngày thực hiện**: 2026-12-13
* **Phạm vi tác động**: Android
* **Tóm tắt**:
  - Thêm `AdminRbacViewModel` (`RbacMatrixData`) trong `AdminViewModels.kt` tải song song `GET /api/rbac/roles` và `GET /api/rbac/permissions`, quản lý bản nháp quyền theo từng vai trò, hỗ trợ bật/tắt nhanh từng nhóm quyền và lưu qua `PUT /api/rbac/roles/{roleId}/permissions`.
  - Tạo `RbacRoleSummaryCard` và `RbacPermissionGroupCard` trong `AdminComponents.kt` (gom nhóm quyền theo tài nguyên `exam`, `question`, `user`, `audit`, `rbac` với màu nhấn riêng, `Switch` trực quan, mã quyền monospace và nút `Chọn hết` / `Bỏ hết`).
  - Nâng cấp `RolePermissionScreen` trong `AdminScreens.kt` (thanh `FilterChip` chọn vai trò kèm bộ đếm quyền, ô tìm kiếm quyền, bộ lọc `Tất cả` / `Đang bật` / `Chưa cấp`, cảnh báo thay đổi chưa lưu + nút `Khôi phục`, và nút Lưu đồng bộ).
  - Xác minh `.\gradlew.bat testDebugUnitTest assembleDebug` (**24/24 unit tests PASS**, `BUILD SUCCESSFUL`).
