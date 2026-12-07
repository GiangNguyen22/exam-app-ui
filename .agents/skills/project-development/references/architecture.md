# ExamApplication — Verified Architecture Reference

All details below are verified directly from `d:\ExamApplication`.

## 1. Technology Stack & Build Configuration
- **Root Build (`build.gradle.kts`)**: AGP `8.7.3` (`com.android.application`), Kotlin `2.0.21` (`org.jetbrains.kotlin.android`, `org.jetbrains.kotlin.plugin.compose`).
- **Gradle Wrapper (`gradle/wrapper/gradle-wrapper.properties`)**: `gradle-9.0.0-bin.zip`.
- **Settings (`settings.gradle.kts`)**: Single-module project (`:app`); repositories `google()`, `mavenCentral()`, `gradlePluginPortal()`.
- **App Module (`app/build.gradle.kts`)**:
  - `namespace = "com.internalexam"`, `applicationId = "com.internalexam"`
  - `compileSdk = 35`, `targetSdk = 35`, `minSdk = 24`, `versionCode = 1`, `versionName = "1.0"`
  - `JavaVersion.VERSION_17` / `jvmTarget = "17"`
  - `buildFeatures`: `compose = true`, `viewBinding = true`, `buildConfig = true`
  - `buildTypes`:
    - `debug`: `BuildConfig.API_BASE_URL = "http://10.0.2.2:8080/"`
    - `release`: `isMinifyEnabled = false`, references `"proguard-rules.pro"`, `BuildConfig.API_BASE_URL = "https://api.internalexam.com/"`
- **Dependencies (`app/build.gradle.kts`)**:
  - Compose BOM `2024.12.01` (`ui`, `ui-tooling-preview`, `material3`, `material-icons-extended`, debug `ui-tooling`), `activity-compose:1.9.3`, `navigation-compose:2.8.5`, `lifecycle-runtime-compose:2.8.7`, `lifecycle-viewmodel-ktx:2.8.7`, `lifecycle-process:2.8.7`, `coil-compose:2.7.0`.
  - Networking: `retrofit:2.11.0`, `converter-gson:2.11.0`, `okhttp:4.12.0`.
  - Concurrency: `kotlinx-coroutines-android:1.9.0`.
  - Testing: `junit:junit:4.13.2` (JVM unit tests only).
  - Legacy View/XML dependencies (used only by disconnected XML code): `appcompat:1.7.0`, `material:1.12.0`, `recyclerview:1.3.2`, `swiperefreshlayout:1.1.0`, `fragment-ktx:1.8.5`, `navigation-fragment-ktx:2.8.5`, `navigation-ui-ktx:2.8.5`, `shimmer:0.5.0`.
- **Note on `requirements.txt`**: Contains Vietnamese functional requirements text (114 lines), not Python packages.

## 2. Project Modules & Package Responsibilities
```text
app/src/main/java/com/internalexam/
├── MainActivity.kt                  # Single Activity entry point, FLAG_SECURE, singleton init
├── data/
│   ├── AppConstants.kt              # ExamWorkflowStatus, validation thresholds, UI/security constants
│   ├── ExamAttemptStore.kt          # Active exam state, answers, deadline, encrypted offline persistence
│   ├── SessionManager.kt            # Encrypted access/refresh token & role storage
│   ├── auth/AuthRoleMappers.kt      # Maps backend ROLE_* strings to Role enum
│   ├── examimport/                  # Custom .xlsx ZipInputStream+XmlPullParser exam importer/template
│   ├── network/
│   │   ├── ApiClient.kt             # Singleton wrapper over AuthApi (~64 endpoints) + URL fallback
│   │   ├── AuthApi.kt               # Monolithic Retrofit interface
│   │   ├── AuthModels.kt            # Request/Response DTOs (514 lines)
│   │   └── TokenAuthenticator.kt    # OkHttp Authenticator for refresh token rotation
│   ├── questionimport/              # Custom .xlsx question bank parser/template/service
│   ├── repository/                  # LEGACY/UNUSED mock repositories
│   └── security/
│       └── KeystoreCryptoManager.kt # AndroidKeyStore AES-256-GCM + AAD (with JVM test fallback)
├── model/
│   ├── Exam.kt, Submission.kt, SubmissionDetailModels.kt  # LEGACY/UNUSED XML models
│   └── mock/MockData.kt             # Role, QuestionType, Difficulty enums + offline demo data
├── monitor/
│   ├── AppLifecycleMonitor.kt       # ProcessLifecycleOwner observer (APP_BACKGROUND/FOREGROUND)
│   ├── NetworkMonitor.kt            # ConnectivityManager callback (CONNECTION_LOST/RESTORED + flush)
│   ├── ProctoringEventBuffer.kt     # Encrypted offline queue + Mutex batch uploader (10s / batch 20)
│   ├── ProctoringStompClient.kt     # Custom STOMP 1.2 client over OkHttp WebSocket (/ws-proctoring)
│   ├── ScreenCaptureManager.kt      # FLAG_SECURE, API 34+ ScreenCaptureCallback, clipboard, split-screen
│   └── SecurityEventType.kt         # Canonical security event enum + legacy alias normalization
├── navigation/
│   └── InternalExamApp.kt           # Routes, Compose NavHost, RoleBottomBar
└── ui/
    ├── admin/                       # AdminDashboard, Users, RolePermissions, AuditLogs, Groups, GroupDetail
    ├── approver/                    # ApproverDashboard, ApproverExamReview (ApproverViewModel)
    ├── auth/                        # SplashScreen, LoginScreen (AuthViewModel)
    ├── components/Common.kt         # Shared Compose components (AppBackground, ExamTopBar, cards, badges)
    ├── exam/                        # UiState.kt (ACTIVE) + LEGACY/UNUSED ExamListFragment/Adapter/VM
    ├── profile/                     # ProfileScreen, ProfileViewModel
    ├── student/                     # Home, Exams, Schedule, Lobby, Taking, Submit, Result, Results
    ├── submissions/                 # LEGACY/UNUSED Fragment/Adapter/VM classes
    └── theme/                       # Theme.kt, Type.kt, Shape.kt
```

## 3. Application Entry Point & Manifest Configuration
- **`AndroidManifest.xml`**: Declares `INTERNET`, `ACCESS_NETWORK_STATE`, and `DETECT_SCREEN_CAPTURE`. Sets `android:allowBackup="false"` and `android:networkSecurityConfig="@xml/network_security_config"` (blocks cleartext globally, permitting HTTP only for `10.0.2.2`, `127.0.0.1`, `localhost`). No custom `Application` subclass is used.
- **`MainActivity.kt`**: Calls `enableEdgeToEdge()`, initializes `SessionManager`, `ExamAttemptStore`, `NetworkMonitor`, and `ProctoringEventBuffer`, restores persisted exam attempt state, enforces `WindowManager.LayoutParams.FLAG_SECURE`, persists attempt state on `Lifecycle.Event.ON_STOP`, and mounts `InternalExamTheme { InternalExamApp() }`.

## 4. Key Request & Business Workflows
1. **Authentication & Role Routing**:
   - `SplashScreen` calls `AuthViewModel.checkActiveSession()` (`GET /api/users/me`; clears session on 401/403).
   - `LoginScreen` calls `POST /api/auth/login`, maps roles via `AuthRoleMappers`, persists encrypted tokens via `SessionManager.saveSession()`, and routes to the role's start destination in `InternalExamApp.kt`.
2. **Student Exam Taking & Anti-Cheat (`ui/student/StudentScreens.kt`)**:
   - Flow: `StudentHomeScreen` / `StudentExamsScreen` / `StudentScheduleScreen` -> `ExamLobbyScreen` -> `ExamTakingScreen` -> `SubmitConfirmationScreen` -> `ResultScreen`.
   - `ExamTakingScreen` enables `AppLifecycleMonitor.start(examId)`, `ScreenCaptureManager.enforceFlagSecure`, API 34+ `registerScreenCaptureDetection`, `clearClipboard` (enter/pause/resume/dispose), split-screen checks, `DisableSelection` around question content, and `ProctoringStompClient` on `/queue/student/{studentId}/alerts` with 4-second REST polling fallback (`/api/exams/{examId}/proctoring-events/my-alerts`).
   - A `navigatingToSubmit` flag keeps monitoring active across `Routes.Taking` -> `Routes.Submit` and stops/flushes on submit or exit.
3. **Maker-Checker Approval & Release**:
   - Teacher creates/edits exams in `DRAFT` or `CHANGES_REQUESTED` (`ExamWorkflowStatus.isEditable`), then calls `submitExamForReview` (`SUBMITTED`).
   - Approver (`ApproverDashboardScreen`, `ApproverExamReviewScreen`) executes `startReview`, `verifyIntegrity` (HMAC-SHA256), `approveExam`, `requestChanges`, or `rejectExam` (enforcing >= 10 chars via `AppConstants.MIN_REJECTION_COMMENT_LENGTH`).
   - Teacher (`ReleaseExamScreen`) releases approved exams to student groups (`POST /api/releases/exams/{examId}`) or revokes releases (>= 5 chars via `AppConstants.MIN_REVOKE_REASON_LENGTH`).
4. **Live Proctoring (`LiveMonitoringViewModel`)**:
   - Connects `ProctoringStompClient` to `/ws-proctoring`, subscribes to `/topic/exam/{examId}/monitor`, runs 4-second REST sync fallback (`/proctoring-events` & `/proctoring-events/summary`), supports a demo simulator, and sends proctor alerts (`POST .../students/{studentId}/alert`).
5. **Admin Management (`ui/admin/`)**:
   - User CRUD/lock/unlock/role assignment, dynamic RBAC permission matrix, student groups & membership, audit logs, and direct navigation to `ApproverDashboard`.

## 5. Cross-Cutting Concerns
- **Dependency Injection**: Manual Kotlin `object` singletons + Jetpack Compose `viewModel()`. No DI container.
- **Networking & Auth Refresh**:
  - `ApiClient` resolves base URLs (`BuildConfig.API_BASE_URL` + debug fallbacks `10.0.2.2:8080`, `127.0.0.1:8080`, `localhost:8080`) and updates `activeBaseUrl` on the first non-`IOException` response. `httpClient` uses 2s connect / 30s read-write timeouts; `aiHttpClient` uses 90s read-write timeouts for `/api/ai/explain`.
  - `Authorization: Bearer <token>` is passed per endpoint via `@Header("Authorization")`.
  - `TokenAuthenticator` handles HTTP 401 with `synchronized(this)`, max 3 attempts, concurrent-refresh detection, and `refreshHttpClient` calling `POST /api/auth/refresh`. On failure, `SessionManager.clearSession()` wipes `internal_exam_session`, `exam_attempt_v2`, and `proctoring_buffer` prefs and resets in-memory stores.
- **Offline Encryption & Caching**:
  - `KeystoreCryptoManager` uses Android Keystore `AES/GCM/NoPadding` (256-bit key alias `exam_app_session_token_key`, 12-byte IV, 128-bit tag) with domain-separated AAD (`session:access_token`, `session:refresh_token`, `exam_attempt:saved_state`, `exam_attempt:pending_submit`, `proctoring_buffer:pending_events`) and a JVM in-memory fallback for unit tests.
  - `ProctoringEventBuffer` flushes batches of 20 every 10s under a Coroutines `Mutex`, retains failed events, and immediately flushes on `SCREENSHOT_ATTEMPT` or `SPLIT_SCREEN_DETECTED`.
- **Error Handling, Logging & Concurrency**:
  - ViewModels expose `StateFlow<UiState<T>>` (`Loading`, `Success`, `Error`). `ApproverViewModel`, `TeacherExamViewModel`, and `LiveMonitoringViewModel` fall back to `MockData` on `IOException`.
  - No logging framework (Timber/SLF4J) is configured; active Compose code has minimal `android.util.Log` usage and several `catch (_: Exception)` blocks.
  - Concurrency relies on Coroutines (`viewModelScope`, `SupervisorJob() + Dispatchers.IO`, `async`/`awaitAll`) and Compose state/effects.

## 6. Undocumented / Uncertain Areas & Known Discrepancies
These verified observations should be confirmed with the maintainer before modifying related areas:
1. **Server-Side Logout Unused**: `ApiClient.logout()` / `AuthApi.logout()` exist, but `InternalExamApp.kt` only clears local session state without calling the backend logout endpoint.
2. **Disconnected Legacy XML Layer**: `ui/exam/ExamList*`, `ui/submissions/*`, `data/repository/*`, `model/{Exam,Submission,SubmissionDetailModels}.kt`, XML layouts/menus, and several Gradle XML libraries are unused by `MainActivity` (only `ui/exam/UiState.kt` is active).
3. **Orphaned Root `res/` Folder**: `d:\ExamApplication\res\` sits outside `app/src/main/res` and is ignored by Gradle.
4. **Release ProGuard / Minification**: `app/build.gradle.kts` sets `isMinifyEnabled = false` and references `proguard-rules.pro`, which does not exist in `app/`.
5. **Gradle 9.0 vs AGP 8.7.3**: `gradle-wrapper.properties` specifies `gradle-9.0.0-bin.zip` with AGP `8.7.3`; verify clean builds if upgrading or changing build tooling.
6. **Networking Implementation Quirks**: `BuildConfig.API_BASE_URL` for `release` is placeholder `"https://api.internalexam.com/"`; `ApiClient.createAuthApi()` creates a new `Retrofit` instance per call; `TokenAuthenticator` builds refresh JSON via string interpolation rather than Gson.
7. **Unimplemented Roadmap References**: `ke_hoach_phat_trien.md` and `.cursorrules` reference `ScanExamScreen`, `QuickDemoFloatingMenu`, and PDF export, which do not yet exist in source code.
8. **Limited Test Coverage**: Only 3 JVM unit test files (17 `@Test` methods) exist; no tests cover ViewModels, Excel parsers, `ApiClient`, or Compose UI (`app/src/androidTest` does not exist).
9. **Rule Deviations in Existing Code**: `AuthViewModel`, `ProfileViewModel`, `StudentHomeViewModel`, and `AdminViewModels` return `UiState.Error` on network failure rather than `MockData` fallback; `StudentScreens.kt` (1,725 lines) and `TeacherScreens.kt` contain large composables, silent `catch (_: Exception)` blocks, and some direct `ApiClient` calls inside composables.
