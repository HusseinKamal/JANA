Tests intentionally skipped per user request

# Auth API integration: implementation notes

No new test classes were written. The existing jvmTests were only updated so they compile against the new API (see "Build and test results").

## Files changed, by commit (branch `develop`, not pushed)

### ae45baf feat(core): session manager, encrypted token storage, bearer refresh and API base-url config
- `androidApp/build.gradle.kts`, `androidApp/src/main/AndroidManifest.xml`, `androidApp/src/main/res/xml/network_security_config.xml`, `androidApp/src/debug/res/xml/network_security_config.xml`
- `iosApp/iosApp/Info.plist`, `core/common/src/iosMain/.../AppConfig.ios.kt`
- `core/datastore/.../AppPreferences.kt`, `TokenRepository.kt`, `jvmMain/.../SecureStorage.jvm.kt`
- `core/network/build.gradle.kts`, `ApiConfig.kt`, `AuthEndpoints.kt` (new), `BearerTokenStore.kt` (new), `JanaHttpClient.kt`, `RefreshTokenDtos.kt` (new)
- `core/session/**` (new module: `SessionManager.kt`, `SessionTokenStore.kt`, `SessionLogoutService.kt`, `model/SessionAccount.kt`, `build.gradle.kts`), `settings.gradle.kts`
- `core/di/build.gradle.kts`, `CoreModule.kt`
- `core/navigation/.../Routes.kt`, `shared/.../App.kt`, `feature/auth/.../AuthEntryProvider.kt`, `AuthScreen.kt`

### 50e5c05 feat(designsystem): shared text, password, error-banner and loading button components
- `core/designsystem/.../JanaTextField.kt`, `Components.kt`, `JanaPasswordField.kt` (new), `JanaErrorBanner.kt` (new)
- `composeResources/values/strings.xml`, `values-ar/strings.xml`

### 03ef45e feat(auth): connect student login/register to backend with teacher validation and secure session
- Domain: `domain/model/{AuthError,AuthResult,AuthSession,AuthUser,TeacherBranding}.kt` (new), `domain/model/AuthResponse.kt` (deleted), `domain/repository/AuthRepository.kt`, `domain/usecase/{ValidateTeacher,Login,RegisterStudent,Logout,RefreshSession,GetLastTeacherId}UseCase.kt` (new), `domain/validation/AuthInputValidator.kt` (new)
- Data: `data/remote/{AuthApi,TeacherBrandingApi}.kt`, `data/remote/dto/{AuthDtos,BrandingDto,ApiErrorDto}.kt`, `data/mapper/{AuthMappers,AuthErrorMapper}.kt`, `data/repository/AuthRepositoryImpl.kt`, `data/session/SessionLogoutServiceImpl.kt`, `di/AuthModule.kt`
- Presentation: `AuthUiError.kt` (new), `AuthContract.kt`, `AuthViewModel.kt`, `AuthScreen.kt`, `components/StudentLoginContent.kt`; `register/{RegisterContract,RegisterViewModel,RegisterScreen}.kt`, `register/components/{PersonalCredentialsCard,AccountSecurityCard}.kt`
- Deleted: `components/AuthTextField.kt`, `components/PasswordField.kt`, `register/components/PhoneField.kt`
- Tests updated: `jvmTest/.../{FakeAuthRepository,AuthViewModelTest,register/RegisterViewModelTest}.kt`
- Home: `feature/home/build.gradle.kts`, `tabs/profile/data/repository/StudentProfileRepositoryImpl.kt`
- Strings: both `strings.xml` locales (platform-code, phone and identifier strings removed; teacher-ID, email and error strings added)

## Shared components (core/designsystem)
- `JanaTextField`: new optional params `labelTrailing`, `trailingContent`, `visualTransformation` (all defaulted; existing call sites unchanged). The label now sits in a Row so a badge can follow it.
- `JanaPasswordField` (new): wraps `JanaTextField` with `PasswordVisualTransformation`, `KeyboardType.Password`, a show/hide `IconButton` (content description from `password_show`/`password_hide`), default `Icons.Rounded.Lock` leading icon, `labelTrailing` slot.
- `JanaErrorBanner` (new): rounded `Surface` on `errorContainer`/`onErrorContainer` with `Icons.Rounded.ErrorOutline`; start-aligned Row so it mirrors in RTL; no hardcoded colors.
- `JanaButton`: new `shape` (default `RoundedCornerShape(12.dp)`), `leadingIcon`, `trailingIcon`. Icons are hidden while loading; the text has `weight(1f, fill = false)` so long labels don't push icons out.

## Decisions
- **Token storage per platform.** Tokens live only in `SecureStorage`, never in DataStore (DataStore holds only `active_account_id` and `last_teacher_id`). Android: EncryptedSharedPreferences. Desktop: AES-256-GCM with a random key in `~/.jana/secure.key` and Base64(IV + ciphertext) in `java.util.prefs` node `jana/secure`. The key sits on the same disk as the data, so this protects against casual reads of the prefs store, not against someone with access to the user's home directory. Owner-only file permissions are applied where POSIX is supported (not on Windows). Values written by the old plain-text implementation decrypt to null, so existing desktop sessions sign out once. iOS: Keychain, unverified by build (iOS targets cannot compile on this Windows host).
- **Multi-account sessions.** `SessionManager` stores one record per `teacherId:userId` (`account.<id>`, index `accounts.index`) and mirrors the active account into `TokenRepository`, which splash and tests still use.
- **Base URL per platform.** Android debug `BuildConfig.BASE_URL` defaults to `http://10.0.2.2:8080` (emulator → host). For a real device, build with `-Pjana.baseUrl=http://<lan-ip>:8080` or run `adb reverse tcp:8080 tcp:8080` and use `http://localhost:8080`. Release uses `https://api.jana.app`. Cleartext is allowed only in the debug network security config. Desktop: `-DBASE_URL=...`. iOS: `BASE_URL` in `Info.plist` (default `http://localhost:8080`, ATS `NSAllowsLocalNetworking`). Change these values for production.
- **Bearer refresh and offline behaviour.** Ktor `Auth { bearer }` (ktor-client-auth 3.0.3) attaches the token to non-public paths and on 401 does one refresh via `POST /api/v1/auth/refresh`. A 4xx/5xx from refresh clears the active session and emits `sessionExpired`. A network error during refresh keeps the session and surfaces the original 401. Public auth paths are marked with `AuthCircuitBreaker` so a failed login is not re-sent with a bearer header. `clearBearerTokenCache()` runs after login, register, refresh and logout because the plugin caches loaded tokens. The backend sends no `WWW-Authenticate` header on 401; Ktor 3.0.3 still triggers refresh on a bare 401 for the single bearer provider.
- **Session-expired navigation.** `App.kt` collects `sessionManager.sessionExpired` outside `key(language)` and calls `replaceAll(AuthRoute.Login(sessionExpired = true))`. Login then shows the `auth_session_expired` banner.
- **Teacher validation via branding.** The teacher ID (a UUID the student receives before login/register) is checked locally for UUID format, then via `GET /api/v1/branding/{id}` before login and register. 404 maps to "teacher not found". A teacher with no branding configured is therefore rejected too (see backend issues).
- **Phone removed from Register.** `RegisterRequest` has no phone field. `PersonalCredentialsCard` carries `// TODO: collect phone via profile update once the backend RegisterRequest/profile API supports it`.
- **Client-only fields.** "Remember device" (login) and "accept terms" (register) are validated in the UI only and never sent.
- **Password rule.** Minimum 8 characters, matching `RegisterRequest.password.minLength = 8`. Uppercase and symbols only raise the strength meter.
- **emailVerified.** Login/register navigate home even when `user.emailVerified == false`. Both VMs carry a TODO to route to email verification once an OTP flow exists (`/auth/verify-email` and `/auth/resend-verification` exist on the backend but are not wired).
- **Forgot/reset password left mocked.** Out of scope for this task (login and register only). `AuthEndpoints.FORGOT_PASSWORD`/`RESET_PASSWORD` are defined and marked public, ready for wiring. `ForgotPasswordViewModel` still has a pre-existing hardcoded English error string.
- **TeacherBrandingApi placement.** It lives in `feature/auth/data/remote` because only auth uses it today. Move it to a shared module when home or other features need branding.

## Backend issues for the backend team
1. **Wrong credentials return 500 instead of 401.** `POST /api/v1/auth/login` with an unknown email or wrong password → `500 {"code":"INTERNAL_ERROR"}`. The app maps 500 + INTERNAL_ERROR on login to "invalid email or password", which also hides real server errors on login.
2. **Non-UUID branding id returns 500 instead of 400.** `GET /api/v1/branding/not-a-uuid` → `500 INTERNAL_ERROR`. The app never sends non-UUIDs (validated locally).
3. **Branding 404 also covers existing teachers without branding.** `GET /api/v1/branding/{id}` → `404 "Branding not configured for this teacher"`. The client cannot tell "no such teacher" from "teacher exists but has no branding", so students of an unbranded teacher can't sign in. A public "teacher exists" check, or default branding, would fix this.
4. **Teacher registration fails with 500.** `POST /api/v1/auth/register` with `role: "TEACHER"` and no `teacherId` → `500 INTERNAL_ERROR`, for emails with and without `+`. A second attempt with the same email also returns 500, and login with that email returns 500, so it's unclear whether the user row was created.
5. **Many auth endpoints return 500 for client errors.** Refresh with an unknown but well-formed body, logout with an invalid token and login with an unknown email all return 500 INTERNAL_ERROR. Only refresh with a garbage string returned a proper `401 UNAUTHORIZED`.
6. **No `WWW-Authenticate` header on 401** (`/students/me`). Not blocking for Ktor, but nonstandard.

## Live API verification (http://localhost:8080)
Bodies were sent exactly as the DTOs serialize them (`encodeDefaults = true`, so `role` is always present).

| # | Request | Status | Code / body |
|---|---|---|---|
| a | GET /api/v1/teachers | 200 | empty page (`totalElements: 0`), no teachers exist |
| b | GET /api/v1/branding/{random uuid} | 404 | NOT_FOUND "Branding not configured for this teacher" → app: TeacherNotFound ✔ |
| b2 | GET /api/v1/branding/not-a-uuid | 500 | INTERNAL_ERROR (backend issue 2) |
| c0 | POST /auth/register `{email, fullName, password, role: STUDENT, teacherId: <random uuid>}` | 404 | NOT_FOUND "Teacher with ID … not found" |
| t1 | POST /auth/register `{role: TEACHER, email: jana.probe.teacher+<ts>@example.com, …}` (no teacherId) | 500 | INTERNAL_ERROR (backend issue 4) |
| t2 | GET /api/v1/teachers/me (no valid token) | 500 | INTERNAL_ERROR |
| t3 | PUT /api/v1/branding (no valid token) | 401 | UNAUTHORIZED |
| c | POST /auth/register, STUDENT with a real teacherId | **BLOCKED** | no teacher can be created (t1) |
| d | POST /auth/register, duplicate email | **BLOCKED** | depends on c |
| e1 | POST /auth/login, wrong password / unknown email | 500 | INTERNAL_ERROR → app: InvalidCredentials ✔ (backend issue 1) |
| e2 | POST /auth/login, correct password | **BLOCKED** | depends on c |
| f1 | GET /api/v1/students/me with a valid Bearer token | **BLOCKED** | depends on e2 |
| f2 | GET /api/v1/students/me without Authorization | 401 | UNAUTHORIZED, no WWW-Authenticate header |
| f3 | GET /api/v1/students/me with a malformed token | 401 | TOKEN_INVALID, no WWW-Authenticate header |
| g0 | POST /auth/refresh `{refreshToken: "garbage"}` | 401 | UNAUTHORIZED "Invalid or expired refresh token" → app: clears session + sessionExpired ✔ |
| g | POST /auth/refresh with a valid token | **BLOCKED** | depends on e2 |
| h | POST /auth/logout with a valid token | **BLOCKED** | depends on e2 (logout with an invalid token → 500; the app ignores logout failures) |
| i | POST /auth/refresh after logout | **BLOCKED** | depends on h |

DTO/mapper check: every observed body matches `ApiErrorDto {code, message, timestamp}` (the 401 from `/students/me` has no `timestamp`, which is optional in the DTO). No probe showed a DTO or mapper mismatch, so no production code changed in this step.

Open points that need a working teacher:
- **Duplicate-email status/code (d).** The mapper treats 409, or a code containing EXISTS/DUPLICATE/CONFLICT, as EmailAlreadyUsed. If the backend returns something else (likely 500, given the pattern above), adjust the REGISTER branch in `data/mapper/AuthErrorMapper.kt`.
- **Register 404 for an unknown teacher (c0).** The REGISTER branch maps this to Unknown ("server error"). In practice the client blocks earlier, because the branding check returns 404 → TeacherNotFound.
- Refresh token rotation (g) and refresh-after-logout rejection (i) are unconfirmed.

### What the user must provide to finish the blocked probes
Either fix teacher registration on the backend, or provide an existing teacher whose branding is configured:
- the teacher's `teacherId` UUID (the value `RegisterRequest.teacherId` expects), and
- branding set for it (`PUT /api/v1/branding` as that teacher, or `PUT /api/v1/admin/teachers/{teacherId}/branding`), so `GET /api/v1/branding/{teacherId}` returns 200.

Then re-run probes c, d, e2, f1, g, h and i.

## Test data created on local backend (delete when done)
Teacher registration returned 500 each time, and login with these emails also returns 500, so it's unconfirmed whether any rows were written. Check for and delete these if present:
- `jana.probe.teacher+1796732443@example.com` (TEACHER, register → 500 twice; id unknown)
- `janaprobeteacher1796732452@example.com` (TEACHER, register → 500; id unknown)

No student accounts were created. `student+1796732371@example.com` was rejected with 404 (unknown teacher). `jana.probe.student+1796732443@example.com` was rejected with 500 because the teacherId was empty.

## Build and test results
From FEAT-001/FEAT-002 (last run on commit 03ef45e). No code changed in this step, so they were not re-run.
- `.\gradlew.bat :core:network:compileKotlinJvm :core:session:compileKotlinJvm :core:di:compileKotlinJvm --offline`: pass
- `.\gradlew.bat :core:designsystem:compileKotlinJvm :feature:home:compileKotlinJvm --offline`: pass
- `.\gradlew.bat :feature:auth:compileKotlinJvm --offline`: pass
- `.\gradlew.bat :feature:auth:jvmTest :feature:splash:jvmTest :feature:home:jvmTest :core:datastore:jvmTest --offline`: pass (AuthViewModelTest 20, RegisterViewModelTest 26, ForgotPasswordViewModelTest 2; splash/home/datastore green)
- `.\gradlew.bat :androidApp:assembleDebug :desktopApp:compileKotlin --offline`: pass
- `.\gradlew.bat :composeApp:compileKotlinJvm --offline`: pass
- EN/AR string key parity: 478/478, `Compare-Object` prints nothing
- iOS: not compiled (Windows host)
- Desktop app manual run against the backend: skipped; no teacher exists, so login can't succeed.

## Fixer iteration 1
No review file existed yet, so this pass ran cross-FEAT integration verification on commit cd15d87. No seam defects were found and no code changed.
- `.\gradlew.bat :core:network:compileKotlinJvm :core:session:compileKotlinJvm :feature:auth:compileKotlinJvm --offline`: pass
- `.\gradlew.bat :feature:home:jvmTest :feature:auth:jvmTest :feature:splash:jvmTest :core:datastore:jvmTest --offline`: pass
- `.\gradlew.bat :composeApp:compileKotlinJvm :desktopApp:compileKotlin :androidApp:assembleDebug --offline`: pass
- EN/AR string key parity: 478/478 keys, no duplicates, `Compare-Object` prints nothing
- Koin runtime resolution: a temporary JVM main (run through a Gradle init script kept outside the repo, both deleted afterwards) called `initKoin()` and resolved HttpClient, BearerTokenStore (SessionTokenStore), SessionManager, SessionLogoutService (bound in authModule), AuthRepository, StudentProfileRepository (home, consumes SessionLogoutService), AuthViewModel, RegisterViewModel, SplashViewModel, ProfileViewModel, EditProfileViewModel, and the 3 FeatureEntryProviders. All 12 resolved, with no cycle between HttpClient -> BearerTokenStore -> SessionManager.
