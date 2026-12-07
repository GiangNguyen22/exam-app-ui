# ExamApplication — Google Antigravity Workspace Instructions

## 1. Project Overview
`ExamApplication` (`com.internalexam`) is the Android mobile client for the Internal Exam system. It supports four authenticated roles (`STUDENT`, `TEACHER`, `APPROVER`, `ADMIN`) interacting with `exam-app-backend` over REST and STOMP WebSockets, featuring Maker-Checker exam approval, offline encrypted exam attempt/proctoring buffers, Excel bank/exam import, and anti-cheat proctoring controls.

## 2. Actual Technology Stack
- **Language & Build**: Kotlin `2.0.21`, Java/JVM target `17`, Android Gradle Plugin `8.7.3`, Gradle Wrapper `9.0.0`, single `:app` module (`compileSdk = 35`, `targetSdk = 35`, `minSdk = 24`). Versions are declared directly in `app/build.gradle.kts` (no `gradle/libs.versions.toml`).
- **UI**: Jetpack Compose (`compose-bom:2024.12.01`), Material 3, `material-icons-extended`, Navigation Compose `2.8.5`, Lifecycle (`runtime-compose`, `viewmodel-ktx`, `process`) `2.8.7`, Coil Compose `2.7.0`.
- **Networking & Realtime**: Retrofit `2.11.0` + `converter-gson`, OkHttp `4.12.0` (REST + custom STOMP 1.2 WebSocket client).
- **Concurrency & Security**: Kotlin Coroutines `1.9.0`, Android Keystore AES-256-GCM (`KeystoreCryptoManager`) + `SharedPreferences`.
- **Testing**: JUnit 4 (`4.13.2`) JVM unit tests only (`app/src/test`; no `app/src/androidTest`, Robolectric, MockK, or Compose UI tests).
- **Not Used**: Hilt/Dagger/Koin, Room, DataStore, WorkManager, Firebase, ktlint, detekt, or custom CI/CD pipelines.

## 3. Architecture Overview
- **Entry & Navigation**: Single-Activity (`MainActivity`) using `enableEdgeToEdge()`, `FLAG_SECURE`, and Compose `NavHost` (`navigation/InternalExamApp.kt`) with role-based `RoleBottomBar`.
- **State & DI**: MVVM-lite (`ViewModel` + `StateFlow<UiState<T>>`) paired with Kotlin `object` singletons (`ApiClient`, `SessionManager`, `ExamAttemptStore`, `ProctoringEventBuffer`, `NetworkMonitor`, `AppLifecycleMonitor`).
- **Active Packages**: `data/`, `monitor/`, `navigation/`, `ui/{auth,student,teacher,approver,admin,profile,components,theme}`, and `ui/exam/UiState.kt`.
- **Legacy/Unused XML Layer**: `ui/exam/ExamList*`, `ui/submissions/*`, `data/repository/*`, `model/{Exam,Submission,SubmissionDetailModels}.kt`, XML layouts/menus, and root `res/` are disconnected from `MainActivity`. Do NOT build new features on them and do NOT delete them unless explicitly asked.

## 4. Mandatory Coding Conventions
- **Inspect first**: Read target files, related ViewModels/APIs, and relevant standards before editing.
- **UI & Theme**: Use existing design tokens (`AppIndigo`, `AppMint`, `AppAmber`, `AppCoral`, `AppRed`, `AppBg`, `AppSurface`, `AppCardBorder` in `ui/theme/Theme.kt`), wrap screens in `AppBackground { ... }`, and keep the bottom bar hidden on `Routes.Taking` and `Routes.Submit`.
- **Constants**: Centralize workflow statuses, thresholds, and security event types in `data/AppConstants.kt` and `monitor/SecurityEventType.kt`; avoid magic strings.
- **Threading**: Never perform network, disk, or `.xlsx` ZIP/XML parsing on the Main thread; use `viewModelScope` / `Dispatchers.IO`.
- **Scope & Dependencies**: Avoid unrelated edits, unnecessary abstractions (e.g., introducing Hilt/Room), or new Gradle dependencies without explicit approval.

## 5. Business Logic & Security Preservation Rules
- **Anti-Cheat Integrity**: Never weaken `FLAG_SECURE`, `ScreenCaptureManager` (API 34+ capture callback, clipboard clear, split-screen detection), `AppLifecycleMonitor`, `DisableSelection`, or `ProctoringEventBuffer`.
- **Encryption & Session Isolation**: Preserve AES-256-GCM encryption and AAD domain separation in `KeystoreCryptoManager`, `SessionManager`, `ExamAttemptStore`, and `ProctoringEventBuffer`. Ensure `SessionManager.clearSession()` wipes all sensitive preferences.
- **Workflow Rules**: Preserve Maker-Checker guards (`ExamWorkflowStatus.isEditable`, rejection comment >= 10 chars, release revoke reason >= 5 chars).
- **Offline/Demo Resilience**: Preserve existing `MockData` fallbacks on `IOException` where implemented (see `RULES_AI_CODING.md`).
- **API Contracts**: Never alter `AuthApi.kt` or `AuthModels.kt` request/response contracts without coordinating with `exam-app-backend`.

## 6. Development Workflow
- Activate `.agents/skills/project-development/SKILL.md` (or invoke `/project-development`) for new features, bug fixes, refactoring, performance work, API integration, reviews, and tests.
- Keep changes minimal and consistent with existing patterns.
- Update `FEATURE_CHANGELOG.md` for every feature, refactor, or business-logic change.

## 7. Build & Test Commands
- **Unit tests (JVM)**: `.\gradlew.bat testDebugUnitTest`
- **Debug APK build**: `.\gradlew.bat assembleDebug`
- **Android Lint**: `.\gradlew.bat lintDebug`

## 8. Documentation-Reading Requirements
Before modifying code, consult `.agents/skills/project-development/SKILL.md` to determine which references apply, and read as needed:
- `.agents/skills/project-development/references/architecture.md`
- `.agents/skills/project-development/references/code-quality-rules.md`
- `RULES_AI_CODING.md` (byte-identical to `.cursorrules`)
- `docs/TONG_QUAN_HE_THONG_VA_LUONG_HOAT_DONG.md`
- `PLAN_TRIEN_KHAI_DE_THI_AN_TOAN.md`
- `FEATURE_CHANGELOG.md`

## 9. Verification & Review Requirements
- Run `.\gradlew.bat testDebugUnitTest` and `.\gradlew.bat assembleDebug` after code changes.
- Never claim tests or builds passed without executing them; report the exact commands run and observed outcomes.
- Before finishing, verify anti-cheat behavior, offline fallback behavior, and the verification checklist in `RULES_AI_CODING.md`.
