# Student login and register connected to the Jana backend

The change replaces the stubbed login/register (and the wip fake-token fallback from 00eaca6) with real calls to the Spring backend. It adds a `:core:session` module that owns an encrypted, per-account session vault, puts the Ktor bearer plugin on the shared HTTP client with one-shot refresh, and rebuilds the Login and Register screens around a Teacher ID (UUID) that is checked against `GET /api/v1/branding/{id}` before any auth call. Errors flow as a sealed `AuthError` from the data layer, become an `AuthUiError` enum in the ViewModels, and are resolved to EN/AR strings only in the composables. The phone field is gone from Register, and Profile logout now revokes the refresh token through a `SessionLogoutService` interface so `feature:home` does not depend on `feature:auth`.

Watch for: a deliberate logout with an expired refresh token lands on Login with the "session expired" banner (confirmed); stale tokens left in the active slot by the 00eaca6 fake fallback still route Splash to Home (likely); iOS now targets `http://localhost:8080` in every build configuration, including release (confirmed); login only proves the teacher exists, not that the student belongs to that teacher (confirmed, backend contract limit, not documented). None of these block the task as specified.

**Verdict**: APPROVED

## High-level view

The bearer plugin is the real `ktor-client-auth` 3.0.3 resolved offline. Public paths (login, register, refresh, forgot/reset, branding) return `false` from `sendWithoutRequest` and get `AuthCircuitBreaker`, so they never carry a token and a 401 from them is never retried. Authenticated calls refresh at most once per request (Ktor removes the provider from the candidate set after one attempt). A refresh that gets any HTTP error clears the session and emits `sessionExpired`, which `App.kt` turns into `replaceAll(AuthRoute.Login(sessionExpired = true))`. A refresh that fails at the network level keeps the session. Logout is not a public path, which is where the session-expired banner leaks into a deliberate logout.

`SessionManager` keeps one encrypted record per `teacherId:userId` in `SecureStorage` and mirrors the active account into `TokenRepository`, which Splash and the bearer plugin read. DataStore holds only `active_account_id` and `last_teacher_id`. Desktop `SecureStorage` is now AES-256-GCM with the key in `~/.jana/secure.key`; the key-on-same-disk limit is documented. `restore()` does not reconcile a `TokenRepository` slot that has no matching account record, so pre-existing tokens keep the user "signed in".

Teacher validation is a local UUID regex followed by the branding lookup, composed inside `LoginUseCase` and `RegisterStudentUseCase`. Branding 404/400 becomes a field-level "Teacher not found". Request bodies match the OpenAPI contract exactly: login `{email, password}`, register `{email, fullName, password, role: "STUDENT", teacherId}` (role is sent because the client has `encodeDefaults = true`). The backend's 500-on-wrong-credentials bug is mapped to "invalid email or password" for login only and is written up for the backend team.

Base URLs come from the existing `appBaseUrl` expect/actual: Android debug `10.0.2.2:8080` overridable with `-Pjana.baseUrl`, release `https://api.jana.app`, cleartext allowed only by the debug `network_security_config.xml`. iOS has no debug/release split.

The existing auth tests were rewritten against the new constructors and typed errors; no test classes were added. All requested Gradle tasks pass offline and EN/AR strings have 478/478 matching keys. The live register → login → refresh → logout run is blocked because the backend cannot create a teacher (register as TEACHER returns 500), which the impl notes record along with what the user must supply.

<details>
<summary>Issues (7)</summary>

1. **Logout shows "session expired"** (confirmed, non-blocking): when both tokens are expired, the logout POST triggers a failed refresh that emits `sessionExpired`. Mark the logout request with `AuthCircuitBreaker` or suppress `notifySessionExpired()` during logout.
2. **Orphan active-slot tokens route to Home** (likely, non-blocking): `SessionManagerImpl.restore()` leaves `TokenRepository` tokens that have no account record, such as the 00eaca6 fake tokens. Clear the slot in `restore()` when there is no active account.
3. **iOS release points at localhost** (confirmed, non-blocking): the `Info.plist` `BASE_URL` and the `AppConfig.ios.kt` fallback are both `http://localhost:8080` for every configuration. Use a per-configuration build setting, or keep the production fallback.
4. **Teacher context unverified on login** (confirmed, non-blocking): any existing teacher ID is accepted and stored as the session's teacher. Add this to the backend issues in the impl notes (ask for `teacherId` in `UserSummary` or on login).
5. **Only the first validation field is mapped** (confirmed, low): `fieldOf` reads only the first `field: msg` segment. Map every segment, or accept the limit since client rules mirror the server's.
6. **EmailAlreadyUsed mapping unscoped and unconfirmed** (confirmed, low): the 409/EXISTS rule applies to every call, and the real duplicate-email response is unknown. Scope it to `REGISTER` and adjust it after probe (d).
7. **Blocked live probes** (non-blocking, backend-dependent): register, duplicate register, login OK, `students/me`, refresh, logout and refresh-after-logout have not been exercised. Re-run them once a teacher with branding exists.

</details>

<details>
<summary>Details</summary>

### Logout through the bearer plugin can raise "session expired"

`AuthRepositoryImpl.logout()` POSTs `/api/v1/auth/logout` with the active refresh token. Because `LOGOUT` is deliberately not in `AuthEndpoints.publicPaths`, the request carries the access token and is eligible for refresh. When both tokens have expired, the sequence is:

```
Profile "Log out"
  └─ logout POST (Bearer expired) ──401──► Auth plugin refreshTokens
                                              └─ POST /refresh ──4xx/5xx──► onRefreshFailed()
                                                                              ├─ clearActiveSession()
                                                                              └─ sessionExpired.emit  ──► App.kt: replaceAll(Login(sessionExpired = true))
  └─ catch (ignored) → clearActiveSession() again → ProfileEffect.NavigateToLogin → replaceAll(Login())
```

Two `replaceAll` calls race (confirmed by reading `JanaHttpClient.refreshTokens`, `SessionTokenStore.onRefreshFailed`, `App.kt` and `ProfileViewModel.confirmLogout`). If the `App.kt` collector runs second, or the Profile screen's effect collector is already disposed, the user sees "Your session expired" right after choosing to log out. The local session is cleared correctly in both orders; only the message is wrong. Marking the logout request with `AuthCircuitBreaker` (the result is ignored anyway), or suppressing `notifySessionExpired()` while a logout is in progress, avoids it.

The refresh branch treats every `ResponseException`, including 5xx, as a rejected refresh token. That is required today because the backend answers an unknown refresh token with 500 (impl notes, backend issue 5), but it also means a transient 502/503 from a proxy signs the user out. Worth revisiting once the backend returns 401 for bad refresh tokens.

### Orphan tokens in the active slot

`SessionManagerImpl.restore()` reads `active_account_id`; when it is null it leaves `TokenRepository` untouched (FEAT-001 findings state this explicitly). Splash still routes on `TokenRepository.isLoggedIn()`. Any device that ran the 00eaca6 build holds `access_<hash>` tokens written by the removed fake fallback, with no account record. Such a device goes straight to Home with an unusable token, and because Home is still mock-backed nothing ever returns a 401 to trigger refresh and clean up (likely; depends on the device having run the wip build). Logging out once fixes it. Clearing `TokenRepository` in `restore()` when there is no active account record would make "valid saved session" in the task literally true. Splash tests use `TokenRepository` directly and would not be affected.

### Teacher context on login is asserted, not verified

The backend `LoginRequest` has no teacher field and `UserSummary` carries no `teacherId`, so `LoginUseCase` can only confirm that the typed teacher has branding. A student of teacher A who types teacher B's ID logs in successfully, and the session record is keyed and labelled `B:<userId>` (confirmed from the DTOs and `toSessionAccount`). This follows the user's decision, but the impl notes don't list it among the backend issues. Once other features read `activeSession.teacher`, they would show the wrong platform. The backend fix is to return the student's `teacherId` in `UserSummary` (the client can then compare it) or to accept `teacherId` on login.

A related limit is already documented: branding 404 also covers a teacher who exists but has no branding, so that teacher's students cannot sign in.

### Backend error mapping

Two small gaps in `AuthErrorMapper` (confirmed). `fieldOf` uses only the first `field: msg` segment of a multi-field `VALIDATION_ERROR`, and the backend orders segments arbitrarily, so a second backend-rejected field is not highlighted. Client validation mirrors the same rules, so this mostly matters if the server rules drift. Second, the `EmailAlreadyUsed` heuristic (409 or a code containing EXISTS/DUPLICATE/CONFLICT) is not scoped to `REGISTER`. The duplicate-email status itself is still unconfirmed, because the backend can't create a teacher. If it turns out to be 500 INTERNAL_ERROR like the other client errors, the user sees "server error" on a duplicate email.

### iOS base URL in release builds

`Info.plist` now sets `BASE_URL = http://localhost:8080` and `NSAllowsLocalNetworking`, and the `AppConfig.ios.kt` fallback changed from `https://api.jana.app` to `http://localhost:8080` (confirmed). The plist has no per-configuration value, so an iOS release archive would point at localhost. The `ApiConfig` KDoc says to change the plist for release, but nothing enforces it. A build-setting substitution (`$(JANA_BASE_URL)` set per Debug/Release in the Xcode project), or keeping the production fallback when the key is absent, would match the Android split. The iOS code is not compiled on this host.

### Test coverage

The three existing auth test files were adapted (AuthViewModelTest 20, RegisterViewModelTest 26, ForgotPasswordViewModelTest 2 untouched); splash, home and datastore suites pass unchanged. Per the user's preference no new test classes were added. Not tested: `AuthErrorMapper`, the bearer refresh/circuit-breaker behaviour in `createHttpClient`, `SessionManagerImpl` (index maintenance, restore, clear), the AES-GCM `SecureStorage`, and `AuthRepositoryImpl.logout` clearing on failure. The only runtime check of the new wiring was the Koin resolution run in fixer iteration 1.

</details>

<details>
<summary>File map</summary>

- `androidApp/build.gradle.kts`: debug `BASE_URL` from `-Pjana.baseUrl`, default `http://10.0.2.2:8080`
- `androidApp/src/{main,debug}/res/xml/network_security_config.xml`, `AndroidManifest.xml`: cleartext off in main, on in debug
- `iosApp/iosApp/Info.plist`, `core/common/.../AppConfig.ios.kt`: localhost base URL and ATS local networking
- `core/datastore/.../SecureStorage.jvm.kt`: AES-256-GCM desktop storage
- `core/datastore/.../AppPreferences.kt`: `activeAccountId`, `lastTeacherId`
- `core/datastore/.../TokenRepository.kt`: `clearSession()` removes only the three active-slot keys
- `core/network/.../JanaHttpClient.kt`: Ktor `Auth` bearer, refresh, `clearBearerTokenCache()`
- `core/network/.../{AuthEndpoints,BearerTokenStore,RefreshTokenDtos,ApiConfig}.kt`: public-path list, token-store contract, refresh DTOs, base-URL docs
- `core/session/**` (new): `SessionManager`, `SessionTokenStore`, `SessionLogoutService`, `SessionAccount` model
- `core/di/.../CoreModule.kt`, `settings.gradle.kts`: session and token-store wiring
- `core/navigation/.../Routes.kt`, `shared/.../App.kt`: `Login(sessionExpired)` and the session-expired collector
- `core/designsystem/.../{JanaTextField,Components,JanaPasswordField,JanaErrorBanner}.kt`: shared slots, button shape/icons, password field, error banner
- `core/designsystem/composeResources/values{,-ar}/strings.xml`: teacher-ID/error strings added, platform-code/phone/identifier strings removed
- `feature/auth/domain/**`: `AuthError`, `AuthResult`, models, validator, six use cases
- `feature/auth/data/**`: `AuthApi`, `TeacherBrandingApi`, DTOs, mappers, `AuthRepositoryImpl` (fallback removed), `SessionLogoutServiceImpl`
- `feature/auth/{AuthContract,AuthViewModel,AuthScreen,AuthUiError,AuthEntryProvider}.kt`, `components/StudentLoginContent.kt`: typed-error Login MVI
- `feature/auth/register/**`: Teacher ID replaces platform code, phone removed, typed errors, min-8 password
- `feature/auth/components/{AuthTextField,PasswordField}.kt`, `register/components/PhoneField.kt`: deleted
- `feature/auth/src/jvmTest/**`: existing tests adapted
- `feature/home/.../StudentProfileRepositoryImpl.kt`: logout through `SessionLogoutService`
- `.agents/tasks/auth_api_{task,plan,impl}.md`: task, plan, implementation notes

Full diff: `git diff 00eaca6..HEAD`

</details>
