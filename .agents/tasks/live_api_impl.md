Tests intentionally skipped per user request

# Home > Live tab on the real backend: implementation notes

No new test classes were written. Only the existing `LiveLessonsViewModelTest`, `LessonDetailViewModelTest` and `HomeViewModelTest` were updated so they compile against the new types (details below).

Commits (branch `develop`, not pushed):
- `4e7c496 feat(paging): add paging-common adapter, footer and live error strings`
- `9c74c8c feat(live): wire Live tab, detail and top bar to the real backend with Paging`
- `c346707 feat(live): hero uses backend lesson status; stdlib Instant for JVM runtime`
- the commit that adds this file (`docs(live): ...`)

## Paging decision: Path A (real androidx Paging 3)

Evidence from `%USERPROFILE%\.gradle\caches\modules-2\files-2.1\androidx.paging`:
- `paging-common` 3.3.2 (metadata jar + sources), `paging-common-jvm` 3.3.2, `paging-common-android` 3.3.2 (`.aar`), `paging-common-iosarm64` and `-iossimulatorarm64` 3.3.2 (`.klib`). There is no `org.jetbrains.androidx.paging` group.
- `paging-compose` exists only at 3.2.1 as an Android `.aar`, so it cannot be used from `commonMain`.

Spike: added `androidx-paging-common = "androidx.paging:paging-common:3.3.2"` to the catalog and depended on it from `core:common`, then ran
`.\gradlew.bat --offline :core:common:compileKotlinJvm :core:common:compileCommonMainKotlinMetadata :core:common:compileKotlinIosSimulatorArm64` -> BUILD SUCCESSFUL, exit 0 (the iOS compile task is SKIPPED on Windows), and `.\gradlew.bat --offline :core:common:compileAndroidMain` -> BUILD SUCCESSFUL, exit 0. The library resolves offline, so Path A was taken and no hand-written paging layer exists.

Final wiring: the dependency lives in `core:designsystem` as `api(libs.androidx.paging.common)` (the spike change in `core:common` was reverted). `feature:home` gets it through its existing `api(project(":core:designsystem"))`.

Because `paging-compose` is Android-only, `core/designsystem/.../paging/LazyPagingItems.kt` is a small multiplatform port of `LazyPagingItems` / `collectAsLazyPagingItems` built on the public `androidx.paging.PagingDataPresenter` (3.3.x). Reading `items[index]` reports the index to Paging, which triggers the next page within `prefetchDistance` (5) of the end. `retry()`, `refresh()`, `peek()`, `itemSnapshotList()` and `loadState: CombinedLoadStates` are exposed like the androidx class.

Paging config (`LiveLessonRepositoryImpl`): `pageSize = 20`, `initialLoadSize = 20`, `prefetchDistance = 5`, no placeholders. Start page 0; `nextKey = null` when `last == true` or `page + 1 >= totalPages`. Pull-to-refresh (`PullToRefreshBox`) calls `refresh()`, which reloads page 0. Both flows are created once in `LiveLessonsViewModel` with `cachedIn(viewModelScope)`, so switching inner tabs does not refetch.

## Verified schemas (from `GET http://localhost:8080/v3/api-docs`, 200)

- `PageBookingResponse`: `totalPages:int32, totalElements:int64, size:int32, content:BookingResponse[], number:int32, sort:SortObject[], numberOfElements:int32, pageable:PageableObject, first, last, empty`. (The live response has `sort` as an object, not an array; we ignore `sort`/`pageable`.)
- `BookingResponse`: `id, lessonId, lessonTitle, lessonStartAt, lessonEndAt, teacherName?, subjectName, studentId, status(CONFIRMED|CANCELLED|ATTENDED), paymentStatus(PENDING|PAID|REFUNDED|WAIVED), bookedAt, cancelledAt?`.
- `LessonResponse`: `id, teacherId, teacherName?, subjectId, subjectName, title, description?, startAt, endAt, timezone, price, currency, capacity, enrolledCount, availableSeats, lessonType(ONE_TO_ONE|GROUP), status(DRAFT|SCHEDULED|LIVE|COMPLETED|CANCELLED), createdAt?, zoomInfo?: LessonZoomInfo{meetingId, joinUrl, status(WAITING|STARTED|ENDED|CANCELLED)}`.
- `StudentZoomCredentials`: `meetingId, meetingNumber:int64, joinUrl, sdkSignature, sdkKey` (all required).
- `LessonFileDto` (`GET /lessons/{lessonId}/files`, plain array): `id, recordedLessonId, storageKey, originalFilename, contentType?, sizeBytes?, downloadUrl, createdAt?`.
- `LessonMaterialResponse` (`GET /lessons/{lessonId}/materials`, plain array): `id, lessonId, fileName, fileUrl, fileType, fileSizeBytes, description?, uploadedBy, createdAt?`.
- `ExamSummaryDto` (`GET /teachers/{teacherId}/exams`, plain array): `id, teacherId, title, examType(TIMED|OPEN), durationMinutes?, deadlineAt?, isPublished, passScore?, scopeType(LESSON|UNIT|COURSE|STANDALONE)?, scopeId?, questionCount, createdAt?`.
- `EnrolledTeacherDto` (`GET /enrollment/teachers`, plain array): `enrollmentId, teacherProfileId, teacherCode, teacherUserId, fullName?, profileImage?, averageRating?, enrolledAt?, branding?: TeacherBrandingSummaryDto{displayName, tagline, logoUrl, primaryColor}`.
- `TeacherPublicResponse` (`GET /teachers/{id}`): `id, userId, teacherCode, fullName, bio, profileImage, qualifications, experienceYears, timezone, averageRating, reviewCount, approvalStatus, subjects: SubjectSummary[]`; `SubjectSummary{id, name, imageUrl?}`.

DTOs in `tabs/live/data/remote/dto/LiveDtos.kt` and `activeteacher/data/remote/dto/ActiveTeacherDtos.kt` use only these fields. Enum-like fields are `String`, optional fields default to `null`, and the shared Json ignores unknown keys, so a new backend value never crashes parsing.

## Endpoints wired and live results

Login: `POST /api/v1/auth/login` `{"email":"jana.probe.qsbt.1798449206@example.com","password":"Passw0rd123","teacherCode":"QSBT"}` -> 200 (single login, no 500).

| Call | Used by | Status | Body |
|---|---|---|---|
| `GET /api/v1/students/me/lessons?page=0&size=20` | Upcoming hero + Next | 200 | empty page: `content:[]`, `totalPages:0`, `last:true`, `empty:true` |
| `GET /api/v1/students/me/bookings?page=0&size=20` | Previous | 200 | empty page, same shape |
| `GET /api/v1/enrollment/teachers` | top bar + exam teacher id | 200 | one entry: `teacherProfileId 22222222-...`, `teacherCode QSBT`, `fullName "Prof. Sarah Johnson"`, `branding.displayName "Dr. Sarah Johnson Academy"` |
| `GET /api/v1/teachers/22222222-2222-2222-2222-222222222222` | top bar subject | 200 | `subjects: []` (the top bar therefore shows the name only) |
| `GET /api/v1/teachers/22222222-.../exams` | lesson exams | 200 | `[]` |
| `GET /api/v1/lessons/{unknown id}` | detail | 404 | `{"code":"NOT_FOUND","message":"Lesson not found",...}` |
| `GET /api/v1/lessons/{unknown id}/zoom/join` | Join button | 503 | `{"code":"SERVICE_UNAVAILABLE","message":"Zoom integration is not configured",...}` |
| `GET /api/v1/lessons/{unknown id}/files` | detail files | 404 | `Lesson not found` |
| `GET /api/v1/lessons/{unknown id}/materials` | not used | 404 | `Lesson not found` |
| `GET /api/v1/students/me/lessons` without token | - | 401 | `{"code":"UNAUTHORIZED",...}` (confirms it is not public) |

The student has no bookings, so no real lesson id exists; detail/zoom/files were probed with the random id `33333333-3333-3333-3333-333333333333`.

None of the new paths matches `AuthEndpoints.isPublicPath` (it matches only the auth endings and `/api/v1/branding/`), so they all carry the bearer token. Paths live in `core/network/.../ApiEndpoints.kt`.

`JanaHttp` logs: the new calls go through the shared Koin `HttpClient`, which carries the logging and curl plugins. I did not launch the app in this step, so the log lines were not observed at runtime.

## Test data (creation attempt)

- Teacher login `jana.probe.teacher.1798444814@example.com` / `Passw0rd123` -> 200.
- `POST /api/v1/lessons` (CreateLessonRequest with a placeholder `subjectId`) -> 403 `{"code":"FORBIDDEN","message":"Teacher account not yet approved"}`. BLOCKED: no lesson could be created, so no booking either.
- `GET /api/v1/subjects` with the teacher token returned an error with no body; not pursued.

### Test data created (delete when done)

None. Nothing was created on the backend.

### Scratch parse instead of real data

A throwaway JVM test (created, run, deleted, never committed; `git status` clean afterwards) decoded a hand-written `PageBookingResponse` (with extra unknown keys, `teacherName: null`, microsecond `bookedAt`) and a `LessonResponse` with `status: LIVE` and `zoomInfo`. Result: booking -> `UPCOMING`, 90 min, id = lessonId, start `1893492000000`; the same booking with a later clock -> `ENDED`; lesson -> `LIVE_NOW`, zoomUrl = `zoomInfo.joinUrl`, 60 min; `formatFileSize(1536) = "1.5 KB"`; `fileTypeOf(null, "a.pdf") = PDF`. Command: `.\gradlew.bat --offline :feature:home:jvmTest --tests "*ScratchParseTest*"` -> BUILD SUCCESSFUL.

The first scratch run failed. It exposed that `kotlinx.datetime.Instant` throws `NoClassDefFoundError` on the JVM runtime (see "Build issues found"). The mapper now uses the stdlib `kotlin.time.Instant`.

## Mapping decisions

- **Hero / Next split.** One flow (`/students/me/lessons`) feeds both. The Upcoming tab shows item 0 as the hero; the Next tab shows the same list from index 1. Documented in the KDoc of `LiveLessonsViewModel`.
- **Upcoming filter and order.** CANCELLED bookings and bookings whose `lessonEndAt` is already past are dropped. Each page is sorted ascending by `lessonStartAt` on the client. Order across pages relies on the backend; I could not check it because there was no data.
- **Previous.** `/students/me/bookings`, kept when `status == ATTENDED` or `lessonEndAt < now`. CANCELLED is excluded because the list has no "cancelled" chip. Newest first within a page. `BookingPagingSource` keeps requesting backend pages in the same load until it has at least one kept item or reaches `last`, so an all-future page never shows a false empty state.
- **Status of a booking.** A booking has no lesson status, so it comes from the client clock: ATTENDED or past the end -> ENDED, inside `[start, end]` -> LIVE_NOW, otherwise UPCOMING. For the hero, the Screen sends `HeroShown(lessonId)` and the ViewModel calls `GET /lessons/{id}` once per hero id. The backend status (LIVE -> LIVE_NOW, SCHEDULED/DRAFT -> UPCOMING, COMPLETED/CANCELLED -> ENDED) then replaces the derived one, so "Live now" appears only when the backend says LIVE. If that call fails, the derived status stays.
- **Lesson id.** `LiveLesson.id` is `lessonId` (not the booking id), because detail, zoom, files and exams all take the lesson id.
- **Zoom join.** The Join button calls `GET /lessons/{id}/zoom/join` and opens `joinUrl` with `openZoomUrl`. `ZoomJoinInfo` keeps `meetingId`, `meetingNumber`, `sdkSignature` and `sdkKey` for a later SDK join. Snackbars: 403 -> "You are not booked on this lesson", 404 or blank joinUrl -> "Zoom link isn't available yet", 5xx -> "Server problem" (today's backend answers 503 "Zoom integration is not configured"), network -> "Can't reach server", anything else -> "Something went wrong". The button is disabled while the request runs.
- **Files vs materials.** `/lessons/{id}/files` is used, as the brief specifies. Its DTO has `recordedLessonId`/`storageKey`, so it looks like files attached to the lesson recording. `/materials` is a separate resource (`fileName`, `fileUrl`, `fileType`, `uploadedBy`). Both return 404 for an unknown lesson. Neither could be compared on real data, so the choice is not verified. `name = originalFilename`. A relative `downloadUrl` is resolved against `ApiConfig.BASE_URL`. The type comes from `contentType`, falling back to the file extension (PDF / DOCX / PPTX / OTHER). `sizeText` uses B/KB/MB.
- **Teacher id resolution.** `ActiveTeacherRepositoryImpl` calls `/enrollment/teachers` and matches `SessionAccount.teacher.teacherId` case-insensitively against `teacherProfileId` or `teacherCode`. If nothing matches and there is exactly one enrollment, that one is used. The result (and the subject) is cached under a `Mutex`, keyed by the session `accountId`, and reset when the account changes.
- **Exams.** `/teachers/{teacherProfileId}/exams`, keeping `isPublished && scopeType == "LESSON" && scopeId == lessonId`. Unpublished exams are hidden from students. Maps to `LessonExam(id, title, isTimed = examType == "TIMED", durationMinutes ?: 0)`. The current `LessonExam` has no `hasAttempted` field, so none was added. "Start Exam" navigation is unchanged.
- **Top bar.** `HomeViewModel` now loads `GetActiveTeacherUseCase`: name = `branding.displayName`, else `fullName`; subject = first of `/teachers/{id}`.subjects (empty today); gender = `UNKNOWN`, since the backend has no gender field. While loading, or if the call fails, name and subject are empty and the title falls back to "Jana". For QSBT the title is now "Jana (Dr. Sarah Johnson Academy)" with no honorific and no subject, where it used to be the mock "Mr. Ahmed / Mathematics".
- **Calendar sync.** The Screen reports the loaded upcoming items (`CalendarLessonsLoaded`) and sync uses their real `startEpochMs`. The platform `syncCalendar(titles, startEpochMs)` API takes start times only, so end times are not passed.
- **Errors.** `LiveErrorMapper.toLiveError()` follows `AuthErrorMapper`: it rethrows `CancellationException`, maps `ResponseException` 401/403/404/5xx to typed `LiveError`s, maps timeouts and `IOException` to `Network`, and everything else to `Unknown`. A 401 after a failed refresh is already handled by the shared client (`tokenStore.onRefreshFailed()` ends the session), so the mapper does not navigate. Screens turn `LiveError` into string resources (`LiveErrorText.kt`); no raw exception messages reach the UI.
- **Detail screen.** A failed lesson load shows `JanaErrorState` with Retry, where it used to show a blank screen. When files or exams fail, that section shows an error row with Retry, and the lesson stays visible.
- **Domain model.** `LiveLesson` lost `level`, `dateText`, `timeText` and `minsUntilStart`, because the backend has none of them. It gained `endEpochMs` and `durationMinutes`. Date and time text is built in `presentation/LessonTimeFormatter.kt` ("Today"/"Tomorrow" from existing strings, else `dd.MM.yyyy`, plus `HH:mm - HH:mm` in the device time zone). The hero card and detail header show `subject` only, where they used to show "subject • level".

## Other code touched outside the Live tab

- `tabs/teacher/.../GetTeacherUpcomingLessonsUseCase` and `tabs/profile/.../GetLearningProgressUseCase` used the removed list methods. They now use non-paged first-page snapshots (`getUpcomingLessonsSnapshot` / `getPreviousLessonsSnapshot`, first 20 items) through the same paging source. With this student, the Profile "attended live lessons" count and the Teacher tab's lesson list now show real (empty) data instead of mock data.
- `core/network/.../CurlLogging.kt`: `putIfAbsent` (JVM-only) was replaced with `getOrPut`. This was a latent compile error in `core:network` common metadata that only surfaced once `feature:home` started depending on `core:network`. The logged output is unchanged.

## What remains mock

- The exam flow (instructions, questions, results).
- The Teacher tab's own data (profile, chat, subscription) and Courses.
- Other Home tabs (Jana AI, Profile apart from the attended count).
- `HomeState.userName` ("Hussein") and `credits` (12) are still hardcoded; they were out of scope.

## Backend bugs and issues found

- Two logins of the same account within the same second return 500 (known; logins were spaced).
- `GET /lessons/{id}/zoom/join` returns 503 `Zoom integration is not configured`, even for an unknown lesson (it does not answer 404 first).
- The test teacher is PENDING, and `POST /lessons` returns 403 "Teacher account not yet approved", so no lesson or booking data can be created for end-to-end checks.
- `PageBookingResponse.sort` is an array in Swagger but an object in the real response (harmless; ignored).

## Build issues found

- Version mismatch: the JVM runtime classpath of `feature:home` resolves kotlinx-datetime 0.7.1 (pulled by Compose Material3 1.9.x). The compile classpath and Android use 0.6.0. On JVM, `kotlinx.datetime.Instant` therefore throws `NoClassDefFoundError`. The new mapper uses the stdlib `kotlin.time.Instant`. `LessonTimeFormatter` catches that `Error` and falls back to UTC. The existing `tabs/teacher/presentation/common/TimeFormatting.kt` still uses `kotlinx.datetime.Instant` and will fail the same way on desktop. It was not changed (out of scope).

## Existing tests changed (compile fixes, no new classes)

- `LiveLessonsViewModelTest`: the fake repository implements the new interface; `LiveLesson(...)` no longer passes `level/dateText/timeText`; the constructor takes the new use cases.
  - Removed `loadLessons success populates state`: the lists moved into Paging flows and are no longer ViewModel state.
  - Removed `JoinZoom with blank url emits ShowNoZoomLink`: joining no longer uses a lesson URL.
  - Replaced by assertions on the current behavior (join success opens the backend `joinUrl`; join failure emits the typed `ShowZoomError`). These are methods inside the existing class.
  - Kept the OpenLessonDetail and calendar-sync tests, adapted to `CalendarLessonsLoaded`.
- `LessonDetailViewModelTest`: the fake repository implements the new interface; `LiveLesson(...)` updated.
- `HomeViewModelTest`: `buildViewModel()` passes a fake `GetActiveTeacherUseCase`; one method was added to the existing class to check the neutral initial state and the loaded teacher.

## Commands run (all from `d:/AndroidApps/JANA/JANA`, all `--offline`)

| Command | Result |
|---|---|
| `:core:common:compileKotlinJvm` (paging spike) | BUILD SUCCESSFUL, exit 0 |
| `:core:common:compileKotlinJvm :core:common:compileCommonMainKotlinMetadata :core:common:compileKotlinIosSimulatorArm64` (spike) | BUILD SUCCESSFUL, exit 0 (iOS task SKIPPED on Windows) |
| `:core:common:compileAndroidMain` (spike) | BUILD SUCCESSFUL, exit 0 |
| `:core:designsystem:compileCommonMainKotlinMetadata` (first try) | FAILED: recursive type in `LazyPagingItems`; fixed |
| `:core:designsystem:compileCommonMainKotlinMetadata` | BUILD SUCCESSFUL, exit 0 |
| `:core:network:compileKotlinJvm :feature:home:compileCommonMainKotlinMetadata` (intermediate) | FAILED: `putIfAbsent` in CurlLogging, kotlin.time opt-ins, old Teacher/Profile call sites; fixed |
| `:feature:home:compileTestKotlinJvm` (intermediate) | FAILED: old test signatures; fixed |
| `:feature:home:jvmTest --tests "*ScratchParseTest*"` (scratch, deleted) | 1st: test failed (`NoClassDefFoundError kotlinx/datetime/Instant`); after the fix: BUILD SUCCESSFUL |
| **`:core:network:compileKotlinJvm :core:designsystem:compileCommonMainKotlinMetadata :feature:home:compileCommonMainKotlinMetadata`** (final) | **BUILD SUCCESSFUL, exit 0** |
| **`:feature:home:jvmTest :feature:auth:jvmTest`** (final) | **BUILD SUCCESSFUL, exit 0**; JUnit XML: 0 failures, 0 errors |
| **`:androidApp:assembleDebug`** (final) | **BUILD SUCCESSFUL, exit 0** |
| EN/AR key parity (PowerShell `[xml]` compare of `values/strings.xml` and `values-ar/strings.xml`) | en=487, ar=487, symmetric difference 0 |

New string keys (EN + AR): `paging_footer_error`, `live_error_zoom_forbidden`, `live_error_zoom_not_found`, `live_error_server`, `live_error_network`, `live_error_unknown`, `lesson_files_load_failed`, `lesson_exams_load_failed`.

iOS targets were not compiled: the iOS compile tasks are SKIPPED on Windows.
