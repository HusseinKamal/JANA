Tests intentionally skipped per user request

# Implementation notes: Join Zoom deep link + calendar sync

Branch `develop`, 5 commits (not pushed):

1. `feat(zoom): open the exact Zoom meeting via deep link with https fallback`
2. `feat(calendar): structured calendar sync with result types; Android ContentResolver insert`
3. `feat(calendar): iOS EventKit sync`
4. `feat(calendar): RFC 5545 .ics export on desktop`
5. `feat(calendar): allow re-tap after sync and finalize strings`

No new test classes. Two existing tests were edited so they compile and still assert the same behavior
(`LiveLessonsViewModelTest`, `LessonDetailViewModelTest` fakes).

## Files changed

core/designsystem
- commonMain: `ZoomLinks.kt` (new), `CalendarSync.kt` (new), `PlatformActions.kt` (`tryOpenUrl`, `syncCalendarEvents`; old `syncCalendar` removed), `composeResources/values{,-ar}/strings.xml`
- androidMain: `PlatformActions.android.kt`, `CalendarPermissionRequester.kt` (new), `AndroidManifest.xml` (READ/WRITE_CALENDAR)
- iosMain: `PlatformActions.ios.kt`
- jvmMain: `PlatformActions.jvm.kt`, `IcsBuilder.kt` (new)

androidApp: `MainActivity.kt` (`CalendarPermissionRequester.attach(this)` before `setContent`)
iosApp: `Info.plist` (`LSApplicationQueriesSchemes` = zoomus; three calendar usage descriptions, English only)

feature/home (live tab): `LiveLessonsContract/ViewModel/Screen`, `CalendarSyncCard`, `ZoomJoinInfo` (KDoc), `CalendarSyncOutcome` (new), `CalendarEventMapper` (new), `LiveLessonRepository`, `LiveLessonRepositoryImpl`, `SyncCalendarUseCase`
feature/home (teacher tab): `TeacherProfileContract/ViewModel/Screen`, `TeacherModule` (8th `get()`)
Tests (fix only): `LiveLessonsViewModelTest`, `LessonDetailViewModelTest`

## Decisions

- **Deep-link schemes**: Android and iOS `zoomus://zoom.us/join?confno=<number>[&pwd=<pwd>]`; Desktop `zoommtg://zoom.us/join?...`. `openZoomMeeting(meetingNumber, joinUrl)` tries the deep link first, then the https `joinUrl`. It returns false only when both fail; both screens then show the "Zoom link isn't available yet" snackbar (`live_error_zoom_not_found`).
- **Passcode parsing**: `parseZoomPasscode` takes the first `pwd` key from the query (text after `?`, before `#`). The raw, still percent-encoded value goes into the deep link unchanged (no decode or re-encode). A blank or missing `pwd` is omitted.
- **Blank joinUrl rule** (kept from before): blank `joinUrl` or `meetingNumber <= 0` gives `ShowZoomError(LiveError.NotFound)` and never opens anything. Reason: a deep link without passcode could open a meeting the student may not enter yet. Documented in the KDoc of both ViewModels. Reversal is a one-line change in each.
- **Teacher tab**: `JoinZoom` now carries `lessonId` and goes through `GetZoomJoinInfoUseCase`, like the Live tab. A private `joining` flag ignores double taps (no UI state change). `ShowNoZoomLink` is removed; the string `live_no_zoom_link` is kept (unused by code now, harmless).
- **Lesson Player** still uses `openZoomUrl` (out of scope), unchanged.
- **Android fallback**: no permission, or no visible writable calendar, opens the system "new event" editor (`ACTION_INSERT`) for the soonest event and returns `PermissionDenied` / `Unavailable`. `isCalendarSynced` stays false in that case.
- **Android permission flow**: `CalendarPermissionRequester.attach` registers a `RequestMultiplePermissions` launcher in `MainActivity.onCreate` (replaced on every Activity creation). `ensureCalendarPermission()` returns true if already granted, false if no Activity is attached, otherwise prompts once (Mutex-guarded, awaits a `CompletableDeferred`). Permissions are declared in the designsystem library manifest; the merged app manifest contains both (checked).
- **Android calendar choice**: visible, `CALENDAR_ACCESS_LEVEL >= 500`; prefers a Google account's own calendar, then `isPrimary = 1`, then the first row.
- **Duplicate handling**: Android and iOS skip an event when one in the same calendar/time window has the description/notes marker `Jana lesson id: <id>`. Desktop cannot read the calendar, so it reports `skipped = 0`; the stable `UID:<id>@jana.app` makes calendar apps replace the event on re-import.
- **Reminder**: 15 minutes before, alert (Android Reminders row, iOS `EKAlarm`, ICS `VALARM`).
- **Desktop file handling**: UTF-8 `.ics` written to `<tmp>/jana-lessons.ics` and opened with `Desktop.open`. If that is unsupported or throws, the file is copied to `~/Downloads/jana-lessons.ics` (or the home folder) and the path is shown in the snackbar.
- **Snackbar message order**: saved file path, opened in calendar app, nothing added (all already present), added with skipped, added.
- **Re-tap**: the "Synced" button is enabled again, so a second tap reports "Already in your calendar".
- **Literals in event data**: "Join: <url>" and the lesson-id marker are calendar data, not UI text, so they are not in strings.xml.
- **Windows `zoommtg://`**: `Desktop.browse` may not throw when no handler is registered for the scheme, so the https fallback may not trigger on a machine without Zoom registered. Accepted limitation.
- **Strings**: `live_sync_success` text changed; added `live_sync_success_with_skipped`, `live_sync_already_added`, `live_sync_opened_in_calendar`, `live_sync_saved_to_file`, `live_sync_permission_denied`, `live_sync_unavailable` in EN and AR. The old `.replace("%1\$d", ...)` hack is gone (`getString(res, args)`).
- **Open-settings snackbar action**: skipped (the message already says Settings).

## Verification (run from repo root, all with `--offline`)

| Command | Result |
|---|---|
| `.\gradlew.bat --offline :core:designsystem:compileKotlinJvm :core:designsystem:compileCommonMainKotlinMetadata :feature:home:compileKotlinJvm :feature:home:jvmTest :feature:auth:jvmTest :androidApp:assembleDebug :androidApp:installDebug :desktopApp:compileKotlin :core:designsystem:compileKotlinIosSimulatorArm64` (final run, after commit 5 content) | BUILD SUCCESSFUL; iOS task `SKIPPED` |
| Same compile/test tasks run after each commit | BUILD SUCCESSFUL |
| Merged manifest `androidApp/build/intermediates/merged_manifests/debug/.../AndroidManifest.xml` | contains `READ_CALENDAR` and `WRITE_CALENDAR` |
| `[xml]` parse of `iosApp/iosApp/Info.plist` | parses |
| EN/AR strings key parity (Compare-Object on `name` sets) | EN 493, AR 493, 0 differences |
| Scratch run (uncommitted, deleted) of `parseZoomPasscode`/`zoomDeepLink` | `?pwd=abc%2Bdef` -> `zoomus://zoom.us/join?confno=123&pwd=abc%2Bdef`; no query, blank `pwd=`, and `?foo=1` -> no `pwd`; `?foo=1&pwd=x#a` -> `pwd=x` |
| Scratch run of `buildIcs` (Arabic title, `,` `;` `\`, multi-line + 200-char description) | ends with CRLF, no bare CR/LF, max physical line 75 octets, unfolded text identical to input (no split multi-byte char), UID/DTSTART/DTEND/VALARM/URL present, escapes `\\ \; \, \n` correct, file written as UTF-8 |
| Emulator-5554, throwaway hook in `MainActivity` (reverted; `git status` clean except the plan file) | See below |

Emulator observations (Android, `com.hussein.jana`, permissions granted via `pm grant`):
- No calendar on the image: both runs returned `Unavailable` (editor fallback path), no rows written.
- After adding a LOCAL calendar (access 700) through the provider: run 1 `Success(added=2, skipped=0)`; run 2 `Success(added=0, skipped=2)`. `content query` showed both events with correct `dtstart`/`dtend`, `eventTimezone=Africa/Cairo`, description including the marker line, and two reminders (`minutes=15, method=1`).
- Permissions revoked: the system permission dialog appeared (so the launcher flow works); tapping "Don't allow" returned `PermissionDenied`.
- Cleanup: scratch calendar and events deleted, permissions revoked, hook removed, clean debug build reinstalled.

## Not verified

- **iOS**: `PlatformActions.ios.kt` (EventKit, `tryOpenUrl`) was never compiled; Kotlin/Native tasks are skipped on Windows. Binding names to check on a Mac: `requestFullAccessToEventsWithCompletion`, `requestAccessToEntityType:completion:`, `saveEvent:span:commit:error:`, `openURL(url, options, completionHandler)`, `cValue<NSOperatingSystemVersion>`, `EKEvent.URL`. Info.plist keys are English only (no iOS localization exists).
- Zoom was not exercised against a real lesson or the real Zoom app (no meeting data or Zoom install on the emulator); only the link construction and the ViewModel rules (via the existing test) were checked.
- Calendar sync was not driven from the UI with real lessons; the Android insert was driven through a hook with fake events.
- Desktop `Desktop.open` of the `.ics` and the Downloads fallback were not run (only the generated bytes).
- The Compose snackbar texts were not looked at on screen.

## Follow-ups

- Native Zoom SDK join using `sdkSignature` / `sdkKey` (kept in `ZoomJoinInfo`) instead of the deep link.
- Compile and test the iOS actuals on a Mac; consider iOS localization for the calendar usage strings.
- Optional "Open settings" action on the permission-denied snackbar.
- Desktop: detect an unregistered `zoommtg://` handler so the https fallback triggers on Windows.

## Review iteration 2
- Fixed review finding 1: added @OptIn(ExperimentalForeignApi::class) to iOS requestCalendarAccess (still UNVERIFIED, not compiled on Windows).
- `.\gradlew.bat --offline :core:designsystem:compileKotlinJvm :core:designsystem:compileKotlinIosSimulatorArm64` -> BUILD SUCCESSFUL; iOS task SKIPPED on Windows.
- Findings 2 and 3 are non-blocking and unchanged (accepted limitation, disclosed above).
- Cross-part integration check: Zoom (ZoomLinks/tryOpenUrl) and calendar (syncCalendarEvents) are separate code paths; the same final-run compile of JVM passed, nothing else touched.
