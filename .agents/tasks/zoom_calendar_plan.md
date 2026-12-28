# Implementation Plan: Join Zoom deep link + real calendar sync (Android / iOS / Desktop)

Repo: `d:/AndroidApps/JANA/JANA`, branch `develop`, no worktree. Gradle always `--offline` (`.\gradlew.bat --offline ...`).
Rules: no new test classes (only fix existing tests that stop compiling); clean architecture + MVI; all user text in
`core/designsystem/src/commonMain/composeResources/values{,-ar}/strings.xml` with identical key sets.
Notes for the implementer go to `.agents/tasks/zoom_calendar_impl.md`.

## Findings from reading the code (these correct a few names in the brief)
- `LiveLesson` has `startEpochMs`, `endEpochMs`, `durationMinutes`, `zoomUrl`, `description`, `subject`, `title` (not `dateTimeMs`).
- `_appContext` is `internal var` in `core/designsystem/src/androidMain/kotlin/.../AppLanguagePlatform.kt`, set by `initAppContext(this)` in `JanaApp.onCreate`.
- `core/designsystem/src/androidMain/AndroidManifest.xml` exists and is empty (`<manifest/>`); the module uses `androidMultiplatformLibrary` + `appcompat` (brings `androidx.activity` and `androidx.core` transitively).
- Koin: `TeacherModule.kt` has `viewModel { TeacherProfileViewModel(get() x7) }`; `LiveLessonsModule.kt` registers `GetZoomJoinInfoUseCase` and `SyncCalendarUseCase` with `factoryOf`. Both live in the same Koin graph.
- `TeacherProfileScreen.kt` line ~221: `onJoinZoomClick = { onIntent(TeacherProfileIntent.JoinZoom(lesson.zoomUrl)) }`; effects handled around lines 90-95 (`OpenZoomUrl`, `ShowNoZoomLink`).
- No TeacherProfileViewModel test exists. `LessonPlayerViewModelTest` uses `LessonPlayerEffect.OpenZoomUrl`, which stays unchanged (player is out of scope), so it should keep compiling.
- Fakes implementing `LiveLessonRepository` (must change): `feature/home/src/jvmTest/.../tabs/live/LiveLessonsViewModelTest.kt` (line ~73) and `.../LessonDetailViewModelTest.kt` (line ~74).
- No iOS localization exists (no `.lproj`/`InfoPlist.strings`) -> Info.plist usage strings in English only.
- Desktop module task: `:desktopApp:compileKotlin` (kotlinJvm plugin; mainClass `com.hussein.jana.MainKt`).
- Existing string `live_sync_success` = "%1$d lesson(s) synced successfully." (EN) / "تمت مزامنة %1$d حصة." (AR). The Screen currently does `.replace("%1\$d", ...)`; new code uses `getString(Res.string.x, arg)`.

## Decisions (made, not open)
1. **Passcode handling**: extract the raw, still percent-encoded `pwd` value from the `joinUrl` query and put it into the deep link unchanged. No decode/re-encode needed, so no URL-encoder in commonMain.
2. **Blank joinUrl**: keep the existing rule. Blank `joinUrl` OR `meetingNumber <= 0` -> `LiveError.NotFound` ("Zoom link isn't available yet"). Reason: the backend uses a blank link to say "not ready", and a deep link without passcode would open a meeting the student may not be allowed into yet. Documented in the ViewModel KDoc.
3. **Teacher tab**: `TeacherProfileIntent.JoinZoom` now carries `lessonId`; the ViewModel calls `GetZoomJoinInfoUseCase`; `ShowNoZoomLink` is removed (blank link now maps to `ShowZoomError(NotFound)`). Keep the string `live_no_zoom_link` (still referenced elsewhere/harmless).
4. **Where types live**: `CalendarEvent`, `CalendarSyncResult` in a new `core/designsystem/.../CalendarSync.kt`; expect function declared in `PlatformActions.kt`. Domain outcome `CalendarSyncOutcome` in feature/home so the domain layer does not depend on designsystem types.
5. **Success shape**: `CalendarSyncResult.Success(added: Int, skipped: Int, savedPath: String? = null)`. `savedPath == null` means "added directly / opened in calendar app"; non-null means Desktop wrote the .ics file there and could not open it. Desktop cannot de-duplicate, so it reports `skipped = 0` (the UID makes calendar apps replace on re-import).
6. **Android fallback semantic**: when permission is denied or no writable calendar exists, launch the system editor (`ACTION_INSERT`) for the single soonest event AND return `PermissionDenied` / `Unavailable`. `isCalendarSynced` stays false in that case.
7. **Android permissions manifest**: declare `READ_CALENDAR` and `WRITE_CALENDAR` in `core/designsystem/src/androidMain/AndroidManifest.xml` (the code that needs them lives there; manifest merger adds them to the app). Verify in the merged manifest after `:androidApp:assembleDebug`; if absent, move them to `androidApp/src/main/AndroidManifest.xml`.
8. **Open-settings snackbar action**: skip (YAGNI; the message text already says Settings).
9. **Commit order vs. compile**: an `expect` needs actuals on all targets for `:feature:home:compileKotlinJvm`. Commit 2 therefore adds Android actual plus temporary stub actuals (`Unavailable`) for iOS and JVM; commits 3 and 4 replace them. Strings and test-fake fixes needed for compilation go in the commit that breaks them. Commit 5 is the remaining UI polish.
10. **Hard-coded English in event body**: "Join: <url>" and "Jana lesson id: <id>" are calendar data (stable marker), not UI chrome. Keep as literals in the mapper, note this in impl notes.
11. **Desktop deep link risk**: on Windows an unregistered `zoommtg://` scheme may not throw from `Desktop.browse`; accepted limitation, note in impl notes.

## Commit 1: Part A, Zoom deep link (all platforms + both tabs)
`feat(zoom): open the exact Zoom meeting via deep link with https fallback`

- [ ] 1. Add pure link helpers in new `core/designsystem/src/commonMain/kotlin/com/hussein/jana/core/designsystem/ZoomLinks.kt`.
      `internal fun parseZoomPasscode(joinUrl: String): String?` (query after `?`, split `&`, first key `pwd`, non-blank, raw value, stop at `#`).
      `internal fun zoomDeepLink(scheme: String, meetingNumber: Long, passcode: String?): String` -> `"$scheme://zoom.us/join?confno=$meetingNumber"` + `"&pwd=$passcode"` if not null.
      `fun openZoomMeeting(meetingNumber: Long, joinUrl: String): Boolean` = `tryOpenUrl(zoomDeepLink(zoomScheme, n, pwd)) || (joinUrl.isNotBlank() && tryOpenUrl(joinUrl))`; `internal expect val zoomScheme: String`.
      Files: `ZoomLinks.kt`.
      Verify: `.\gradlew.bat --offline :core:designsystem:compileCommonMainKotlinMetadata`. Scratch (uncommitted) check of `parseZoomPasscode`/`zoomDeepLink` with: `https://us06web.zoom.us/j/123?pwd=abc%2Bdef`, no query, `?foo=1&pwd=x#a`, blank pwd.

- [ ] 2. In `PlatformActions.kt` add `expect fun tryOpenUrl(url: String): Boolean` (keep `openUrl`, `openZoomUrl` unchanged; Lesson Player keeps using `openZoomUrl`). Add actuals:
      - Android (`PlatformActions.android.kt`): `zoomScheme = "zoomus"`; `tryOpenUrl` = `_appContext?.startActivity(Intent(ACTION_VIEW, Uri.parse(url)).addFlags(FLAG_ACTIVITY_NEW_TASK))` inside try, catch `ActivityNotFoundException` (and `SecurityException`) -> false; no `<queries>`, no `QUERY_ALL_PACKAGES`. Note: an https URL always resolves to a browser, so true.
      - iOS (`PlatformActions.ios.kt`): `zoomScheme = "zoomus"`; `tryOpenUrl`: `NSURL.URLWithString(url)` ?: false; `if (!app.canOpenURL(nsUrl)) return false`; `app.openURL(nsUrl, options = emptyMap<Any?, Any?>(), completionHandler = null)`; return true. Remove `@Suppress("DEPRECATION")` only from the new function; `openUrl` stays as is. UNVERIFIED on Windows (check binding signature `openURL(url, options: Map<Any?, *>, completionHandler: ((Boolean)->Unit)?)`).
      - Desktop (`PlatformActions.jvm.kt`): `zoomScheme = "zoommtg"`; `tryOpenUrl`: false unless `Desktop.isDesktopSupported() && isSupported(Action.BROWSE)`; `browse(URI(url))` in try/catch (any Exception) -> false.
      Files: `PlatformActions.kt`, `PlatformActions.android.kt`, `PlatformActions.ios.kt`, `PlatformActions.jvm.kt`.
      Verify: `.\gradlew.bat --offline :core:designsystem:compileKotlinJvm :core:designsystem:compileCommonMainKotlinMetadata`.

- [ ] 3. iOS Info.plist: add `LSApplicationQueriesSchemes` array with `zoomus` to `iosApp/iosApp/Info.plist` (before the closing `</dict>`).
      Files: `iosApp/iosApp/Info.plist`.
      Verify: PowerShell `[xml](Get-Content iosApp\iosApp\Info.plist)` parses without error.

- [ ] 4. Live tab: in `LiveLessonsContract.kt` replace `OpenZoomUrl(url)` with `OpenZoomMeeting(meetingNumber: Long, joinUrl: String)`. In `LiveLessonsViewModel.joinZoom()`: on success, if `info.joinUrl.isBlank() || info.meetingNumber <= 0` -> `ShowZoomError(NotFound)` else `OpenZoomMeeting(info.meetingNumber, info.joinUrl)`; add KDoc stating the blank-link rule (Decision 2). In `LiveLessonsScreen.kt` handle: `if (!openZoomMeeting(effect.meetingNumber, effect.joinUrl)) snackbarHostState.showSnackbar(getString(liveErrorRes(LiveError.NotFound, forZoomJoin = true)))`; swap import `openZoomUrl` -> `openZoomMeeting`, add `LiveError` import. Update `ZoomJoinInfo` KDoc (meetingNumber now used).
      Files: `LiveLessonsContract.kt`, `LiveLessonsViewModel.kt`, `LiveLessonsScreen.kt`, `ZoomJoinInfo.kt`.
      Verify: `.\gradlew.bat --offline :feature:home:compileKotlinJvm`.

- [ ] 5. Teacher tab: `TeacherProfileContract.kt`: `JoinZoom(val lessonId: String)`; effects: replace `OpenZoomUrl` with `OpenZoomMeeting(meetingNumber, joinUrl)`, remove `ShowNoZoomLink`, add `ShowZoomError(error: LiveError)`. `TeacherProfileViewModel.kt`: add constructor param `private val getZoomJoinInfo: GetZoomJoinInfoUseCase` as the LAST parameter; private `joining` flag (not UI state, keeps look unchanged) to ignore double taps; `joinZoom(lessonId)` mirrors the Live ViewModel logic (same blank/<=0 -> NotFound, failure -> `ShowZoomError(it as? LiveError ?: LiveError.Unknown)`). `TeacherModule.kt`: add an 8th `get()`. `TeacherProfileScreen.kt`: call `openZoomMeeting` (false -> NotFound snackbar), show `getString(liveErrorRes(effect.error, forZoomJoin = true))` for `ShowZoomError`, remove `ShowNoZoomLink` branch and the now-unused `noZoomLink` val/imports (`live_no_zoom_link`, `openZoomUrl`), change line ~221 to `JoinZoom(lesson.id)`.
      Files: `TeacherProfileContract.kt`, `TeacherProfileViewModel.kt`, `TeacherModule.kt`, `TeacherProfileScreen.kt`.
      Verify: `.\gradlew.bat --offline :feature:home:compileKotlinJvm`.

- [ ] 6. Fix existing test: `LiveLessonsViewModelTest.kt` test "JoinZoom success opens the join url" -> assert `effect is LiveLessonsEffect.OpenZoomMeeting`, `meetingNumber == 123L`, `joinUrl == "https://zoom.us/test"`. No new tests. `LessonPlayerViewModelTest.kt` should need no change; confirm it compiles.
      Files: `feature/home/src/jvmTest/.../tabs/live/LiveLessonsViewModelTest.kt`.
      Verify: `.\gradlew.bat --offline :feature:home:jvmTest` passes.

## Commit 2: Part B common API + domain/data/ViewModel/strings + Android actual (+ temporary stubs)
`feat(calendar): structured calendar sync with result types; Android ContentResolver insert`

- [ ] 7. Create `core/designsystem/src/commonMain/kotlin/.../CalendarSync.kt`:
      ```
      data class CalendarEvent(val id: String, val title: String, val startEpochMs: Long, val endEpochMs: Long,
                               val description: String? = null, val location: String? = null)
      sealed interface CalendarSyncResult {
          data class Success(val added: Int, val skipped: Int, val savedPath: String? = null,
                                     val openedExternally: Boolean = false) : CalendarSyncResult
          data object PermissionDenied : CalendarSyncResult
          data object Unavailable : CalendarSyncResult
          data class Failed(val reason: String? = null) : CalendarSyncResult
      }
      ```
      In `PlatformActions.kt` replace `syncCalendar(titles, startEpochMs)` with `expect suspend fun syncCalendarEvents(events: List<CalendarEvent>): CalendarSyncResult`; KDoc each result. Add `internal const val LESSON_MARKER_PREFIX = "Jana lesson id: "` and `fun calendarMarker(id: String) = LESSON_MARKER_PREFIX + id` in `CalendarSync.kt` (shared by Android/iOS dedupe).
      Files: `CalendarSync.kt` (new), `PlatformActions.kt`.

- [ ] 8. Temporary stub actuals so all targets compile: iOS and JVM `syncCalendarEvents` return `CalendarSyncResult.Unavailable` (remove old `syncCalendar` from both). Replaced in commits 3 and 4.
      Files: `PlatformActions.ios.kt`, `PlatformActions.jvm.kt`.

- [ ] 9. Android actual. New `core/designsystem/src/androidMain/kotlin/.../CalendarPermissionRequester.kt`:
      `object CalendarPermissionRequester { fun attach(activity: ComponentActivity); suspend fun ensureCalendarPermission(): Boolean }`.
      `attach` calls `activity.registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> pending?.complete(r.values.all { it }) }` and stores the launcher (overwritten on every `onCreate`, so rotation is safe). `ensureCalendarPermission`: return true if both permissions already granted (`ContextCompat.checkSelfPermission` with `_appContext`); return false if no launcher attached; otherwise guard with a `Mutex`, create `CompletableDeferred<Boolean>`, `launch(arrayOf(READ_CALENDAR, WRITE_CALENDAR))`, await. If `ComponentActivity`/`ActivityResultContracts` do not resolve, add `implementation(libs.androidx.activity.compose)` (exists in the catalog) to `androidMain.dependencies` in `core/designsystem/build.gradle.kts`.
      Files: `CalendarPermissionRequester.kt` (new), `core/designsystem/src/androidMain/AndroidManifest.xml` (add the two `<uses-permission>`; Decision 7).

- [ ] 10. Android `syncCalendarEvents` in `PlatformActions.android.kt` (replaces old `syncCalendar`):
      1. `ctx = _appContext ?: return Failed("no context")`; `if (events.isEmpty()) return Success(0, 0)`.
      2. If `!CalendarPermissionRequester.ensureCalendarPermission()` -> `launchEditor(soonest)`; return `PermissionDenied`.
      3. `withContext(Dispatchers.IO)`: pick calendar by querying `Calendars.CONTENT_URI` with `VISIBLE = 1 AND CALENDAR_ACCESS_LEVEL >= CAL_ACCESS_CONTRIBUTOR (500)`; prefer `ACCOUNT_TYPE = "com.google"` with `OWNER_ACCOUNT = ACCOUNT_NAME`, then the literal column `"isPrimary" = 1`, then first row. None -> `launchEditor(soonest)`; `Unavailable`.
      4. Per event: dedupe by querying `Events.CONTENT_URI` with `CALENDAR_ID = ? AND DTSTART = ? AND DELETED = 0 AND DESCRIPTION LIKE '%<marker>%'` (use selection args; escape `%`/`_` not needed for ids but pass the marker as an arg). Found -> skipped++. Else insert `ContentValues`: `CALENDAR_ID, TITLE, DTSTART, DTEND, DESCRIPTION, EVENT_LOCATION, EVENT_TIMEZONE = TimeZone.getDefault().id, HAS_ALARM = 1`; take `ContentUris.parseId(uri)`; insert `Reminders` row `EVENT_ID, MINUTES = 15, METHOD = METHOD_ALERT`. added++.
      5. Wrap in try/catch: `SecurityException` -> `PermissionDenied`; other `Exception` -> `Failed(e.message)`. Return `Success(added, skipped)`.
      6. `launchEditor(event)`: `Intent(ACTION_INSERT, Events.CONTENT_URI)` with `TITLE, DESCRIPTION, EVENT_LOCATION, EXTRA_EVENT_BEGIN_TIME, EXTRA_EVENT_END_TIME, Events.EVENT_TIMEZONE = TimeZone.getDefault().id`, `FLAG_ACTIVITY_NEW_TASK`, in try/catch `ActivityNotFoundException`.
      Files: `PlatformActions.android.kt`.
      Verify: `.\gradlew.bat --offline :core:designsystem:compileKotlinJvm :core:designsystem:compileCommonMainKotlinMetadata` and `:androidApp:assembleDebug` after step 11.

- [ ] 11. Wire the requester: in `androidApp/src/main/kotlin/com/hussein/jana/MainActivity.kt` call `CalendarPermissionRequester.attach(this)` in `onCreate` after `super.onCreate` and before `setContent`.
      Files: `MainActivity.kt`.
      Verify: `.\gradlew.bat --offline :androidApp:assembleDebug`; then inspect merged manifest `androidApp/build/intermediates/merged_manifests/debug*/**/AndroidManifest.xml` for both calendar permissions.

- [ ] 12. Domain/data/presentation (feature/home, paths under `.../tabs/live/`):
      - New `domain/model/CalendarSyncOutcome.kt`: `sealed interface CalendarSyncOutcome { data class Synced(val added: Int, val skipped: Int, val savedPath: String? = null, val openedExternally: Boolean = false); data object PermissionDenied; data object Unavailable; data class Failed(val reason: String? = null) }`.
      - `domain/repository/LiveLessonRepository.kt`: `suspend fun syncCalendar(lessons: List<LiveLesson>): Result<CalendarSyncOutcome>`.
      - `domain/usecase/SyncCalendarUseCase.kt`: return type `Result<CalendarSyncOutcome>`.
      - New `data/mapper/CalendarEventMapper.kt`: `fun LiveLesson.toCalendarEvent(): CalendarEvent` and `fun CalendarSyncResult.toOutcome()`. Event: title = `title` plus ` - subject` when subject is non-blank and not already in the title; start = `startEpochMs`; end = `start + durationMinutes * 60_000` (if `durationMinutes <= 0` use `endEpochMs` when greater than start, else start + 60 min); description = lines [`description` if non-blank, `"Join: $zoomUrl"` if non-blank, `calendarMarker(id)`] joined by `\n`; location = `zoomUrl` or null.
      - `data/repository/LiveLessonRepositoryImpl.kt`: `import ...designsystem.syncCalendarEvents`; `syncCalendar` = `runCatching { syncCalendarEvents(lessons.map { it.toCalendarEvent() }).toOutcome() }` (rethrow `CancellationException`).
      - `presentation/list/LiveLessonsContract.kt`: replace `SyncCalendarSuccess(count)` with `CalendarSynced(added: Int, skipped: Int, savedPath: String?)`; add `ShowCalendarPermissionDenied`, `ShowCalendarUnavailable`; keep `ShowCalendarSyncFailed`.
      - `presentation/list/LiveLessonsViewModel.kt` `handleSyncCalendar()`: ignore re-entrance with a private `syncing` flag; map outcome: `Synced` -> `setState { copy(isCalendarSynced = true) }` + `CalendarSynced(...)`; `PermissionDenied`/`Unavailable` -> matching effects; `Failed` or `Result.failure` -> `ShowCalendarSyncFailed`.
      Files: as listed above.
      Verify: `.\gradlew.bat --offline :feature:home:compileKotlinJvm`.

- [ ] 13. Strings (EN and AR, identical keys), in `values/strings.xml` and `values-ar/strings.xml` next to the existing `live_sync_success` block:
      - change `live_sync_success` text: EN "%1$d lessons added to your calendar", AR "تمت إضافة %1$d حصة إلى التقويم"
      - `live_sync_success_with_skipped`: EN "%1$d lessons added, %2$d already in your calendar", AR "تمت إضافة %1$d حصة، و%2$d موجودة مسبقاً في التقويم"
      - `live_sync_already_added`: EN "Already in your calendar", AR "موجودة مسبقاً في التقويم"
      - `live_sync_opened_in_calendar`: EN "Opened in your calendar app", AR "تم الفتح في تطبيق التقويم"
      - `live_sync_saved_to_file`: EN "Calendar file saved to %1$s", AR "تم حفظ ملف التقويم في %1$s"
      - `live_sync_permission_denied`: EN "Allow calendar access in Settings to add lessons", AR "اسمح بالوصول إلى التقويم من الإعدادات لإضافة الحصص"
      - `live_sync_unavailable`: EN "No calendar is available on this device", AR "لا يتوفر تقويم على هذا الجهاز"
      Keep `live_calendar_sync_failed`. Escape apostrophes (`\'`) as in the existing files.
      Files: both `strings.xml`.

- [ ] 14. `LiveLessonsScreen.kt` effect handling: `CalendarSynced` -> pick message: order of checks: `savedPath != null` -> `getString(live_sync_saved_to_file, savedPath)`; `openedExternally` -> `live_sync_opened_in_calendar`; `added == 0 && skipped > 0` -> `live_sync_already_added`; `added > 0 && skipped > 0` -> `live_sync_success_with_skipped` (added, skipped); `added > 0` -> `live_sync_success` (added). `openedExternally: Boolean = false` is a field on `CalendarSyncResult.Success`, `CalendarSyncOutcome.Synced` and `LiveLessonsEffect.CalendarSynced` (add it already in steps 7, 12 and the contract); only Desktop sets it, when `Desktop.open` succeeded. Remove the `.replace("%1\$d", ...)` hack. Add effects for permission denied / unavailable using the new strings.
      Files: `LiveLessonsScreen.kt`, plus the `openedExternally` field in `CalendarSync.kt`, `CalendarSyncOutcome.kt`, `LiveLessonsContract.kt`, `CalendarEventMapper.kt`.
      Verify: `.\gradlew.bat --offline :feature:home:compileKotlinJvm`.

- [ ] 15. Fix existing test fakes to the new signature: `LiveLessonsViewModelTest.kt` (`syncCalendar` returns `Result.success(CalendarSyncOutcome.Synced(1, 0))`; the existing sync test still asserts `isCalendarSynced`), `LessonDetailViewModelTest.kt` (same fake return). No new tests.
      Files: the two test files.
      Verify: `.\gradlew.bat --offline :feature:home:jvmTest :feature:auth:jvmTest` pass; `.\gradlew.bat --offline :androidApp:assembleDebug` builds.

- [ ] 16. Emulator check (throwaway, NOT committed): install debug build on emulator-5554 (`adb reverse tcp:8080 tcp:8080` already set), `adb shell pm grant com.hussein.jana android.permission.READ_CALENDAR` (and WRITE_CALENDAR; confirm real applicationId in `androidApp/build.gradle.kts`), temporarily call `syncCalendarEvents` with 2 fake events twice from a debug hook, then `adb shell content query --uri content://com.android.calendar/events --projection title:dtstart:dtend:eventTimezone:description` (first run added=2, second run skipped=2) and `.../reminders`. Revoke permission and confirm editor fallback + `PermissionDenied`. Revert the hook (`git status` must show only intended files). If the emulator has no Google account the calendar list may be empty -> expect `Unavailable` + editor; record what was observed.

## Commit 3: iOS EventKit actual (cannot compile on Windows)
`feat(calendar): iOS EventKit sync`

- [ ] 17. Replace the stub in `PlatformActions.ios.kt` with EventKit (`import platform.EventKit.*`, `platform.Foundation.*`, `kotlinx.cinterop.*`, `kotlin.coroutines.resume`, `kotlinx.coroutines.suspendCancellableCoroutine`):
      - `private suspend fun requestAccess(store: EKEventStore): Boolean = suspendCancellableCoroutine { c -> val done: (Boolean, NSError?) -> Unit = { granted, _ -> c.resume(granted) }; if (NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(NSOperatingSystemVersion(17, 0, 0))) store.requestFullAccessToEventsWithCompletion(done) else store.requestAccessToEntityType(EKEntityTypeEvent, done) }` (`NSOperatingSystemVersion` is a C struct: construct with `cValue<NSOperatingSystemVersion> { majorVersion = 17; minorVersion = 0; patchVersion = 0 }`).
      - Denied -> `PermissionDenied`. `store.defaultCalendarForNewEvents` null -> `Unavailable`.
      - For each event: `NSDate.dateWithTimeIntervalSince1970(ms / 1000.0)`; predicate `store.predicateForEventsWithStartDate(start, endDate = end, calendars = null)`; `store.eventsMatchingPredicate(pred)` -> list of `EKEvent`; skip if any has `notes` containing `calendarMarker(id)`. Else `EKEvent.eventWithEventStore(store)`: `title`, `startDate`, `endDate`, `notes`, `location`, `URL = NSURL.URLWithString(zoomUrl)` (only if non-blank and valid), `calendar = defaultCalendar`, `addAlarm(EKAlarm.alarmWithRelativeOffset(-15.0 * 60.0))`; save with `memScoped { val err = alloc<ObjCObjectVar<NSError?>>(); val ok = store.saveEvent(event, span = EKSpanThisEvent, commit = true, error = err.ptr); ... }`; failure -> `Failed(err.value?.localizedDescription)`.
      - Keep `nativeCalendarUrl`, `previewFile`, `openUrl` as is.
      State in the code comment and in the impl notes: UNVERIFIED (no Kotlin/Native on Windows); the implementer must double-check binding names against the K/N EventKit stubs (`requestFullAccessToEventsWithCompletion`, `requestAccessToEntityType:completion:`, `saveEvent:span:commit:error:`).
      Files: `PlatformActions.ios.kt`.
      Verify: `.\gradlew.bat --offline :core:designsystem:compileKotlinIosSimulatorArm64` (expect SKIPPED on Windows; record the exact output). Also `:core:designsystem:compileKotlinJvm` still passes.

- [ ] 18. `iosApp/iosApp/Info.plist`: add `NSCalendarsFullAccessUsageDescription`, `NSCalendarsWriteOnlyAccessUsageDescription`, `NSCalendarsUsageDescription` with the English text "Jana adds your booked lessons to your calendar so you don't miss them." (No Arabic: the project has no iOS localization files.)
      Files: `iosApp/iosApp/Info.plist`.
      Verify: `[xml](Get-Content iosApp\iosApp\Info.plist)` parses.

## Commit 4: Desktop .ics
`feat(calendar): RFC 5545 .ics export on desktop`

- [ ] 19. New `core/designsystem/src/jvmMain/kotlin/.../IcsBuilder.kt` with `internal fun buildIcs(events: List<CalendarEvent>, nowEpochMs: Long): String` (pure): lines `BEGIN:VCALENDAR`, `VERSION:2.0`, `PRODID:-//JANA//Live Lessons//EN`, `CALSCALE:GREGORIAN`, `METHOD:PUBLISH`; per event `BEGIN:VEVENT`, `UID:<id>@jana.app`, `DTSTAMP`, `DTSTART`, `DTEND` (UTC, `yyyyMMdd'T'HHmmss'Z'` via `DateTimeFormatter` with `ZoneOffset.UTC`), `SUMMARY`, `DESCRIPTION`, `LOCATION` (omit empty), `URL:<location>` when it starts with http (not TEXT-escaped), `BEGIN:VALARM`/`TRIGGER:-PT15M`/`ACTION:DISPLAY`/`DESCRIPTION:<summary escaped>`/`END:VALARM`, `END:VEVENT`; `END:VCALENDAR`. `escapeIcsText`: replace `\` first, then `;`, `,`, `\r\n`/`\n` -> `\n`. `foldIcsLine`: split at 75 octets of UTF-8 without cutting a multi-byte char, continuation lines start with one space (their budget is 74 + the space). Every line ends with CRLF including the last.
      Files: `IcsBuilder.kt` (new).
      Verify: scratch run (uncommitted `main` or kotlin script) printing the output for an event with Arabic title, comma, semicolon, backslash, multi-line description and 200-char description; assert each physical line <= 75 octets, CRLF only, `UID`, `DTEND`, `VALARM` present. Then `.\gradlew.bat --offline :core:designsystem:compileKotlinJvm`.

- [ ] 20. Replace the stub in `PlatformActions.jvm.kt`: `syncCalendarEvents`: empty -> `Success(0, 0)`. Build `ics`; write bytes (`Charsets.UTF_8`) to `File(System.getProperty("java.io.tmpdir"), "jana-lessons.ics")`. If `Desktop.isDesktopSupported() && isSupported(Action.OPEN)`: try `Desktop.getDesktop().open(file)` -> `Success(n, 0, savedPath = null, openedExternally = true)`. On unsupported or exception: copy to `~/Downloads/jana-lessons.ics` (if `~/Downloads` exists, else `user.home`) -> `Success(n, 0, savedPath = path)`. Write failure -> `Failed(e.message)`. Run file IO under `withContext(Dispatchers.IO)`.
      Files: `PlatformActions.jvm.kt`.
      Verify: `.\gradlew.bat --offline :core:designsystem:compileKotlinJvm :desktopApp:compileKotlin`.

## Commit 5: UI polish, parity, notes
`feat(calendar): allow re-tap after sync and finalize strings`

- [ ] 21. `CalendarSyncCard.kt`: in the `isSynced` branch make the outlined "Synced" button `enabled = true` with `onClick = onSyncClick`, so a second tap goes through the sync and reports "already in your calendar" (instead of an inert button).
      Files: `feature/home/.../list/components/CalendarSyncCard.kt`.
      Verify: `.\gradlew.bat --offline :feature:home:compileKotlinJvm :feature:home:jvmTest`.

- [ ] 22. String parity check (PowerShell, run from repo root): compare sorted `name=` attribute sets of the two `strings.xml` files; expected: zero differences. Add result to impl notes.
      Command: `$a=[xml](gc core\designsystem\src\commonMain\composeResources\values\strings.xml -Raw -Encoding UTF8); $b=[xml](gc core\designsystem\src\commonMain\composeResources\values-ar\strings.xml -Raw -Encoding UTF8); Compare-Object ($a.resources.string.name|sort) ($b.resources.string.name|sort)`

- [ ] 23. Write `.agents/tasks/zoom_calendar_impl.md`: what changed, decisions 1-11, verification output, iOS unverified/SKIPPED statement, emulator observations, Windows `zoommtg://` caveat.

## Final verification (run from `d:/AndroidApps/JANA/JANA`, all `--offline`)
1. `.\gradlew.bat --offline :core:designsystem:compileKotlinJvm :core:designsystem:compileCommonMainKotlinMetadata`
2. `.\gradlew.bat --offline :feature:home:compileKotlinJvm :feature:home:jvmTest :feature:auth:jvmTest`
3. `.\gradlew.bat --offline :androidApp:assembleDebug`
4. `.\gradlew.bat --offline :desktopApp:compileKotlin`
5. String parity script (step 22).
6. `.\gradlew.bat --offline :core:designsystem:compileKotlinIosSimulatorArm64` -> record SKIPPED on Windows.
7. `git status` shows no scratch/debug files; one commit per chunk above; do not push.

## Open decisions with recommendation
- Blank `joinUrl` with a valid `meetingNumber`: recommend NotFound (Decision 2). Reversal would be a one-line change in the two ViewModels.
- Open-settings snackbar action: recommend skip.
- Android calendar choice when several writable calendars exist: recommend Google primary, else first writable (Step 10).
- Desktop dedupe: not possible; recommend relying on the UID and reporting `skipped = 0`.
