# ExamApplication — Code Quality & Engineering Rules

These rules are tailored to `ExamApplication`'s verified Kotlin `2.0.21` + Jetpack Compose + Retrofit + Android Keystore stack.

## 1. Naming & Structure Conventions
- **Classes & Files**: PascalCase matching file names (`ApproverViewModel.kt`, `ProctoringEventBuffer.kt`). Group UI by role under `ui/{admin,approver,auth,profile,student,teacher}` and shared UI primitives in `ui/components/Common.kt`.
- **Composables**: PascalCase nouns/phrases (`ExamTakingScreen`, `ExamTopBar`), accepting `modifier: Modifier = Modifier` where reusable.
- **Constants & Routes**: Define navigation routes in `Routes` (`navigation/InternalExamApp.kt`), workflow/validation constants in `AppConstants.kt`, and security event names in `SecurityEventType.kt`. Do not scatter raw route or status strings across screens.

## 2. Responsibility & Complexity Management
- **Separate UI from Networking**: Place new API calls, polling loops, and STOMP coordination inside `ViewModel`s rather than calling `ApiClient` directly inside `@Composable` functions.
- **Keep Screens Modular**: Extract sub-components and dialog/section composables instead of expanding monolithic screen files (e.g., `StudentScreens.kt`).
- **Avoid Adding Legacy XML Code**: All active UI uses Jetpack Compose. Do not add Fragments, RecyclerView adapters, or XML layouts.
- **No Unnecessary Abstractions**: Use the existing `ViewModel` + `ApiClient` + singleton store pattern; do not introduce Hilt/Koin/UseCases unless explicitly requested.

## 3. Null & Error Handling
- **Avoid Silent Exception Swallowing**: Do not add new `catch (_: Exception) {}` blocks. Differentiate `IOException` (network/offline — apply `MockData` fallback where appropriate or show retryable `UiState.Error`) from HTTP `401`/`403`/`409` and parsing/unexpected errors.
- **State Modeling**: Represent asynchronous UI states with `UiState<T>` (`Loading`, `Success`, `Error`) and handle empty/null backend fields safely (`orEmpty()`, safe defaults) in DTO-to-UI mapping.
- **Preserve JSON Parsing Safety**: Use Gson models (`AuthModels.kt`) instead of manual string concatenation when constructing or parsing JSON payloads.

## 4. Logging & Privacy
- Never log JWT access tokens, refresh tokens, passwords, raw AES keys, decrypted exam questions, or student answers via `android.util.Log` or `println`.
- Keep log output minimal and guarded against PII/sensitive payload leakage.

## 5. Resource, Lifecycle & Concurrency Management
- **Main Thread Safety**: Perform all Retrofit calls, `OkHttp` operations, `SharedPreferences` crypto, and `.xlsx` `ZipInputStream`/`XmlPullParser` work off the Main thread (`Dispatchers.IO` / `viewModelScope` / Retrofit `suspend`).
- **Lifecycle Cleanup**: Unregister `ScreenCaptureManager` callbacks, `NetworkMonitor` callbacks, `AppLifecycleMonitor` observers, and close `ProctoringStompClient` / `ZipInputStream` cleanly in `DisposableEffect.onDispose` or lifecycle hooks.
- **Shared State Synchronization**: Guard concurrent offline queue/file mutations with Coroutines `Mutex` (as in `ProctoringEventBuffer`) or `synchronized` (as in `TokenAuthenticator`).

## 6. Security & Anti-Cheat Rules
- Never disable or weaken `FLAG_SECURE`, `android:allowBackup="false"`, or `network_security_config.xml` cleartext restrictions.
- Keep domain-separated AAD strings in `KeystoreCryptoManager` calls (`session:*`, `exam_attempt:*`, `proctoring_buffer:*`).
- Ensure any new sensitive `SharedPreferences` entry is encrypted via `KeystoreCryptoManager` and cleared inside `SessionManager.clearSession()`.
- Never hardcode production API keys or secrets in `BuildConfig` or source files.

## 7. Performance & Offline Storage
- **Retrofit/OkHttp Reuse**: Avoid creating new `OkHttpClient` instances per request; reuse the shared clients in `ApiClient` (and prefer caching `Retrofit` instances per `baseUrl` when refactoring `ApiClient`).
- **Compose Performance**: Hoist state appropriately, use stable `key`s in `LazyColumn`/`LazyRow`, and avoid triggering side effects directly during composition (use `LaunchedEffect`).
- **Offline Batching**: Route proctoring events through `ProctoringEventBuffer` (batched every 10s / 20 events, immediate flush only for critical events like `SCREENSHOT_ATTEMPT` or `SPLIT_SCREEN_DETECTED`).

## 8. Testing Standards
- **Location & Framework**: Write JVM unit tests in `app/src/test/java/com/internalexam/` using JUnit 4 (`junit:junit:4.13.2`).
- **Crypto & Storage Tests**: Leverage `KeystoreCryptoManager`'s built-in JVM fallback and clear in-memory/pref state between tests (see `ClientSecurityBufferAndRoleTest.kt`).
- **Coverage Expectations**: Add unit tests whenever modifying `SessionManager`, `TokenAuthenticator`, `ExamAttemptStore`, `ProctoringEventBuffer`, `SecurityEventType`, `AppConstants`, Excel parsers (`ExamExcelParser`, `QuestionExcelParser`), or pure ViewModel/mapper logic.

## 9. Static Analysis & Verification
- **Configured Tools**: **No ktlint, detekt, Spotless, or SonarQube configuration exists in this repository.** Do not invent or require unconfigured third-party linter gates.
- **Actual Checks Available**:
  - `.\gradlew.bat testDebugUnitTest` (unit test execution)
  - `.\gradlew.bat assembleDebug` (Kotlin compilation + Android resource packaging)
  - `.\gradlew.bat lintDebug` (standard Android Lint)
- Always fix new compiler/Compose warnings introduced by your edits and run the verification checklist in `RULES_AI_CODING.md`.
