---
name: project-development
description: >-
  End-to-end development workflow and engineering standards for the ExamApplication
  Android (Kotlin, Jetpack Compose, Retrofit, WebSocket/STOMP) repository. Activate
  when implementing new features, fixing bugs, refactoring Compose screens or ViewModels,
  optimizing offline storage or performance, integrating backend REST/STOMP APIs,
  performing code reviews, checking static analysis/code quality, or writing and
  debugging unit tests.
---

# ExamApplication Project Development Workflow

This skill guides AI agents through every phase of development on `ExamApplication`, enforcing the repository's verified Android/Compose architecture, security boundaries, and coding standards via progressive disclosure.

## Documentation Decision Tree (Read Before Implementing)

Load only the references relevant to the current task:

| Task Type | Mandatory References to Read |
| :--- | :--- |
| **All tasks (architecture & patterns)** | [architecture.md](./references/architecture.md) |
| **Code quality, review, refactor, testing** | [code-quality-rules.md](./references/code-quality-rules.md) |
| **Compose UI, MockData fallback, demo flows** | [RULES_AI_CODING.md](../../../RULES_AI_CODING.md) *(identical to `.cursorrules`)* |
| **End-to-end system roles, RBAC & use cases** | [TONG_QUAN_HE_THONG_VA_LUONG_HOAT_DONG.md](../../../docs/TONG_QUAN_HE_THONG_VA_LUONG_HOAT_DONG.md) |
| **Anti-cheat, encryption, token refresh & security** | [PLAN_TRIEN_KHAI_DE_THI_AN_TOAN.md](../../../PLAN_TRIEN_KHAI_DE_THI_AN_TOAN.md) |
| **Recent features & PR/task history** | [FEATURE_CHANGELOG.md](../../../FEATURE_CHANGELOG.md) |

> [!NOTE]
> `ke_hoach_phat_trien.md` and parts of `.cursorrules` / `RULES_AI_CODING.md` reference roadmap items not yet implemented in the codebase (such as `ScanExamScreen`, `QuickDemoFloatingMenu`, and PDF report export). Always verify actual code presence before referencing or building on roadmap features.

## Mandatory 9-Step Workflow

### 1. UNDERSTAND
- Clarify the user's goal, target user role (`STUDENT`, `TEACHER`, `APPROVER`, `ADMIN`), and constraints.
- Identify whether backend API contracts in `exam-app-backend` are affected.

### 2. EXPLORE
- Inspect the relevant files in `app/src/main/java/com/internalexam/` (screens, ViewModels, `ApiClient`, `AuthApi`, `AuthModels`, `monitor/`, `data/`).
- Trace existing navigation routes (`InternalExamApp.kt`), state flows (`UiState<T>`), and offline/security interactions.
- Confirm you are working in active Compose/MVVM-lite files rather than the disconnected legacy XML layer (`ui/submissions/`, `ui/exam/ExamList*`, `data/repository/`).

### 3. ANALYZE
- **Bug fixes**: Identify root cause (e.g., lifecycle leak, STOMP vs polling race, token refresh edge case, unhandled `IOException`, missing AAD).
- **New features**: Evaluate minimal integration options using existing `ApiClient`, `ExamAttemptStore`, `ViewModel`s, and `ui/components/Common.kt`.
- Identify regression risks across exam taking, anti-cheat proctoring, and Maker-Checker workflows.

### 4. READ STANDARDS
- Use the **Documentation Decision Tree** above to read the exact applicable reference files before writing code.

### 5. PLAN
- Specify files to create or modify, state changes, API endpoints/DTOs touched, and error/offline fallback handling.
- Do not introduce new Gradle dependencies, DI frameworks, or architectural layers unless explicitly approved.

### 6. IMPLEMENT
- Follow existing MVVM-lite patterns, theme tokens, centralized constants (`AppConstants.kt`, `SecurityEventType.kt`), and coroutine dispatchers.
- Keep edits minimal, focused, and non-destructive to unrelated files or existing business rules.
- Update `FEATURE_CHANGELOG.md` when adding features, refactoring, or changing business logic.

### 7. VERIFY
Run verification commands from the repository root (`d:\ExamApplication`):
```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```
- When touching lint-sensitive Android APIs or manifests, also run `.\gradlew.bat lintDebug`.
- Check API contract compatibility with `AuthApi.kt` / `AuthModels.kt` and verify anti-cheat / offline persistence behavior.

### 8. REVIEW
Perform a self-review against:
- [code-quality-rules.md](./references/code-quality-rules.md) (naming, lifecycle cleanup, error handling, security, performance).
- [RULES_AI_CODING.md](../../../RULES_AI_CODING.md) verification checklist (`assembleDebug`, demo/offline resilience, responsive mobile UI, anti-cheat preservation).
- Confirm no secrets, raw tokens, or debug-only bypasses were introduced.

### 9. REPORT
- Summarize the root cause or design decisions.
- List all modified/created files.
- Explain the implementation concisely.
- Report exact Gradle build/test commands executed and their observed results.
- Explicitly note remaining risks, assumptions, or unverified runtime scenarios (e.g., physical device/backend integration not run).
