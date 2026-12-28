# Live tab on the real backend with Paging 3

The Live tab (Upcoming hero, Next, Previous), lesson detail, Zoom join, files, exams and the Home top-bar teacher info now call the real `/api/v1` endpoints. The mock repository is gone. Paging uses real `androidx.paging:paging-common` 3.3.2, which resolves offline for JVM, Android and iOS. A small multiplatform `LazyPagingItems` port in `core:designsystem` replaces the Android-only `paging-compose`.

Watch for: (1) the Teacher tab's upcoming-lessons list and the Profile "attended lessons" count changed from mock to real (empty) data, because they shared the removed mock repository (confirmed, documented). (2) Several behaviors were not exercised against real data: the student has no bookings, so cross-page ordering, the `/files` vs `/materials` choice and the LIVE status refresh are unverified (confirmed, documented). (3) iOS targets were not compiled (tasks skipped on Windows).

**Verdict**: APPROVED

## High-level view

Endpoints live in a `ApiEndpoints` object in `core:network`, mirroring `AuthEndpoints`. None match `isPublicPath`, so they carry the bearer token. The live 401 on `/students/me/lessons` without a token confirms this.

The Upcoming and Next tabs share one paged flow from `/students/me/lessons`, cached once per ViewModel with `cachedIn`. The hero is item 0 and Next is the rest, so switching tabs does not refetch. Previous uses `/students/me/bookings`. A booking page whose items are all filtered out triggers the next backend page inside the same load, so there is no false empty state. CANCELLED bookings are excluded from Previous, and the decision is documented in the repository KDoc and the notes.

Paging config is page size 20, prefetch 5, start at page 0, and `nextKey` null at `last` or `page+1 >= totalPages`. Refresh reloads page 0. The screens implement loading, error with retry, empty and footer-retry states. Zoom errors map to typed `LiveError` values and resolve to localized strings for 403, 404, 5xx and network.

<details>
<summary>Issues (4)</summary>

1. **Teacher/Profile data now real-empty (non-blocking, confirmed)** — `GetTeacherUpcomingLessonsUseCase` and `GetLearningProgressUseCase` now use first-page snapshots of the real endpoints. The Teacher tab shows an empty lesson list and Profile shows 0 attended where mock data used to appear. This is unavoidable once the mock is removed, but confirm product intent.
2. **Booking status derived from the client clock (non-blocking, confirmed)** — a booking has no lesson status, so LIVE_NOW/ENDED comes from device time until the hero fetches `GET /lessons/{id}`. Clock skew can mislabel list items other than the hero.
3. **Unverified against real data (non-blocking, likely)** — cross-page ordering, `/files` vs `/materials`, and LIVE hero refresh were not checked. The backend test teacher is not approved, so no data could be created. Re-check once real bookings exist.
4. **JVM kotlinx-datetime mismatch (non-blocking, confirmed)** — `tabs/teacher/.../TimeFormatting.kt` still uses `kotlinx.datetime.Instant` and will hit `NoClassDefFoundError` on the desktop/JVM runtime. It is pre-existing and out of scope.

</details>

<details>
<summary>Details</summary>

## Paging 3 path and the Compose adapter

The notes record the spike evidence and chose the real library. `LazyPagingItems` is built on `PagingDataPresenter` and exposes `loadState`, `retry`, `refresh`, `peek` and index-triggered prefetch, so call sites look like paging-compose. `BookingPagingSource` is shared by Upcoming and Previous, which keeps filter and sort behavior consistent. `getRefreshKey` returns null, so refresh always restarts at page 0 as required.

## Hero and Next split, Previous filter

Upcoming drops CANCELLED and already-ended bookings and sorts each page ascending by start. Across pages, order relies on the backend and is unverified (issue 3). Previous keeps ATTENDED or past-end bookings, excludes CANCELLED, and sorts newest first within a page.

## Data contract

DTOs in `LiveDtos.kt` and `ActiveTeacherDtos.kt` match the schemas the notes extracted from `/v3/api-docs`. Enum-like fields are strings with null defaults and unknown keys are ignored, so new backend values do not crash parsing. The notes record a booking-time scratch parse that passed and was deleted. I found no invented fields.

## Tests and build evidence

The diff has no added test files. `LiveLessonsViewModelTest`, `LessonDetailViewModelTest` and `HomeViewModelTest` are modified only. Two tests were removed because their behavior moved into paging flows, and the notes list them. `live_api_impl.md` starts with the required line. It records passing results: `:core:network:compileKotlinJvm`, `:feature:home:compileCommonMainKotlinMetadata`, `:feature:home:jvmTest :feature:auth:jvmTest` (0 failures), `:androidApp:assembleDebug`, and EN/AR parity (487/487, no difference). It also records live status codes: 200 for login, lessons, bookings, enrollment teachers, teacher and exams; 404 for lesson, files and materials; 503 for zoom; 401 without a token. I did not re-run any of them.

## Other

`CurlLogging.kt` changed `putIfAbsent` to `getOrPut` to fix a common-metadata compile error, with no change in output.

</details>

<details>
<summary>File map</summary>

Roughly 55 files: `core:network` (`ApiEndpoints`, curl fix), `core:designsystem` (paging adapter, footer, strings EN/AR), `feature:home` live data/domain/presentation, `activeteacher` package, `HomeViewModel`, Teacher/Profile use cases, three existing tests, and the `.agents/tasks` notes. Full diff: `git diff 12c652e HEAD`.

</details>
