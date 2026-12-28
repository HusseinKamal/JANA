# Zoom deep-link join and cross-platform calendar sync

Join Zoom now opens `zoomus://zoom.us/join?confno=<n>&pwd=<pwd>` (`zoommtg://` on desktop), taking the passcode from `joinUrl` and falling back to the HTTPS `joinUrl`. `LiveLessonsEffect.OpenZoomMeeting` carries `meetingNumber` and `joinUrl`, and the Teacher tab goes through `GetZoomJoinInfoUseCase`. Calendar sync is implemented per platform: Android via CalendarContract with a MainActivity-registered permission requester, iOS via EventKit, desktop via an RFC 5545 `.ics`. The coder ran the JVM and Android builds, tests and an emulator check. The iOS code was never compiled.

Watch for: the iOS EventKit code was never compiled (Windows host); the earlier missing `@OptIn(ExperimentalForeignApi)` on `requestCalendarAccess` is fixed in dd53f75 (confirmed). Desktop `zoommtg://` may skip the HTTPS fallback (possible, accepted).

**Verdict**: APPROVED

## High-level view

The deep-link logic is small and platform-neutral (`ZoomLinks.kt`). The scheme is an `expect` value, the passcode is copied raw from the query, and the HTTPS URL is the fallback. Blank `joinUrl` or a non-positive meeting number is treated as "not available" without opening anything. This is documented and matches the plan.

Calendar sync returns a typed result (`Success(added, skipped)`, `PermissionDenied`, `Unavailable`, `Failed`). The Android path was exercised on an emulator: insert, 15-minute reminder, idempotent second run, and the permission dialog. Desktop `.ics` bytes were checked for CRLF, 75-octet folding, escaping and UTF-8. Desktop cannot detect duplicates, so it relies on a stable UID.

The iOS implementation is the gap. It is API-plausible; the opt-in omission was fixed in dd53f75, and the implementation notes state honestly that it is unverified.

<details>
<summary>Issues (2)</summary>

1. **Desktop `zoommtg://` fallback (possible, non-blocking)** — on Windows `Desktop.browse` may not throw when no handler exists, so the HTTPS fallback may not run. Already documented as an accepted limitation.
2. **Unverified runtime paths (informational, non-blocking)** — UI-driven sync with real lessons, real Zoom app, desktop `Desktop.open` and Downloads fallback, and snackbar rendering were not exercised. The notes say so.

</details>

<details>
<summary>Details</summary>

### iOS EventKit compile risk
The pass-2 commit dd53f75 adds `@OptIn(ExperimentalForeignApi::class)` to `requestCalendarAccess` (confirmed in source), resolving the prior blocking finding. iOS remains uncompiled; the binding names listed in the impl notes should be checked on a Mac. Info.plist adds `zoomus` to `LSApplicationQueriesSchemes` and calendar usage descriptions.

### Desktop scheme fallback

Because `tryOpenUrl` returns true when `Desktop.browse` does not throw, a machine with no `zoommtg` handler may never reach the HTTPS fallback (possible). The notes record this as accepted.

### Scope and evidence

No new test classes were added. Two existing test fakes were adjusted and still assert the same behavior. The notes open with "Tests intentionally skipped per user request". EN/AR parity (493/493) and the merged manifest permissions were checked by the coder. The notes honestly list what is unverified.

</details>

<details>
<summary>File map</summary>

Changes since `e991d4e`: `core/designsystem` (ZoomLinks, CalendarSync, IcsBuilder, per-platform PlatformActions, strings EN/AR, manifest), `androidApp/MainActivity`, `iosApp/Info.plist`, `feature/home` live and teacher tabs (contracts, ViewModels, screens, mapper, use case, repository), and two existing tests. Full diff: `git diff e991d4e..HEAD`.

</details>


