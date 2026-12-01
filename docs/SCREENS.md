# Jana Student – Screen Inventory

A map of every screen in the Jana Student app (Compose Multiplatform: Android, iOS, Desktop): what it does, where its code lives, how you reach it, and what is still missing.

Use it as context when asking an AI assistant to build or finish a screen. Section 1 lists the rules every screen follows. Section 2 lists the screens. Section 3 lists the gaps.

Status legend:

| Status | Meaning |
|---|---|
| ✅ Done | Built and wired into navigation. Uses mock data until the backend exists. |
| 🟡 Partial | Built, but part of the requested behaviour is missing or faked. |
| ❌ Missing | Not built yet. |
| 🗑️ Remove | Old file that no tab uses. Delete it. |

Snapshot taken from branch `develop` at commit `14e513f`, plus uncommitted work in `tabs/profile/presentation/{feedback,notifications,settings,subscriptions}`.

---

## 1. Rules every screen follows

Give these rules to the AI together with the screen description.

### Business rule: no teacher marketplace
- Each teacher has their own Jana platform. A student logs in to one teacher's platform with a **platform code** plus their credentials.
- Never build teacher discovery, teacher lists, teacher search or public teacher profiles.
- The student can switch only between teacher accounts they have already logged in to and saved on the device.
- All data (courses, exams, messages, payments, subscriptions, feedback, progress) belongs to the **active teacher**. Never mix data from two teachers.

### Architecture
- Each screen is split into `data/` (remote, local, mapper, repository), `domain/` (model, repository interface, use case) and `presentation/` (Contract, ViewModel, Screen, components).
- **MVI.** Each screen has a `XxxContract.kt` with an immutable `XxxUiState` data class, a sealed `XxxIntent` and a sealed `XxxEffect`.
- ViewModels extend `BaseMviViewModel` from `core/common` and expose `state` and `effect`.
- ViewModels send typed effects. The Screen turns them into text with `stringResource`, so ViewModels contain no user-facing strings.
- **State hoisting.** A stateful `XxxScreen` gets its ViewModel with `koinViewModel()` and passes `state` plus `onIntent` to a stateless `XxxContent`. Small components receive values and lambdas, never a ViewModel.
- **Koin.** Repositories and stores use `single { }`. Use cases use `factory { }`. ViewModels use `viewModel { }`. Route arguments are passed with `koinViewModel { parametersOf(id) }`.
- **Navigation 3.** Routes live in `core/navigation/.../Routes.kt`. Each feature registers its screens in an `XxxEntryProvider` (e.g. `HomeEntryProvider.kt`). Screens navigate with `AppNavigator`, obtained through `koinInject()`. Its methods are `navigate`, `back`, `popTo` and `replaceAll`.
- Each back-stack entry gets its own ViewModel, which is cleared when the entry is popped (`EntryViewModelStoreDecorator.kt`).
- **Mock data.** Until the backend exists, repositories call `delay(...)` and return `Result.success(mock)`. Each one carries a comment such as `// TODO: replace with real API call — GET /api/v1/...` naming the endpoint.

### UI
- **Strings.** All text comes from shared Compose resources in English (`core/designsystem/src/commonMain/composeResources/values/strings.xml`) and Arabic (`values-ar/strings.xml`). Every new key goes in both files.
- **Colors.** Use only `MaterialTheme.colorScheme` or the tokens in `core/designsystem/.../Color.kt`. No hardcoded colors.
- **Right-to-left.** Use `Start`/`End`, never `Left`/`Right`, and use `Icons.AutoMirrored.*` for icons that point in a direction.
- **Tab screens** sit inside `HomeScreen`'s Scaffold. Give their own Scaffold `contentWindowInsets = WindowInsets(0, 0, 0, 0)`, or the space at the top and bottom doubles.
- **Detail screens** have their own top bar: an AutoMirrored back arrow, and the item's name as the title (one line, ellipsized).
- **Payment rule.** Unlock content only after the backend verifies the payment: create checkout, then verify, then reload the item.
- **Shared components.** Anything used on two or more screens belongs in `core/designsystem` (see section 4).

### Language switching
- Changing between Arabic and English rebuilds the whole app tree, so the app restarts on Home. Navigation state is created inside `key(language)` in `shared/.../App.kt`.
- Do not move the navigation state outside that `key`: the app crashes with "Key … was used multiple times".

---

## 2. Screens

Paths are short forms:

- `HOME` = `feature/home/src/commonMain/kotlin/com/hussein/jana/feature/home`
- `AUTH` = `feature/auth/src/commonMain/kotlin/com/hussein/jana/feature/auth`

### 2.1 Splash

| Screen | Status | Route | Code |
|---|---|---|---|
| Splash | ✅ | `SplashRoute` | `feature/splash/.../SplashScreen.kt` |

- **What it shows:** the brand, the tagline, a "Get Started" button and a "Sign In" link.
- **Where it goes:** with a session it opens Home (`replaceAll(HomeRoute.Root())`). Without one it opens Register (Get Started) or Login (Sign In).
- **TODO:** check that a saved session is still valid before skipping straight to Home.

### 2.2 Authentication

| Screen | Status | Route | Code |
|---|---|---|---|
| Login | ✅ | `AuthRoute.Login` | `AUTH/AuthScreen.kt`, `components/StudentLoginContent.kt` |
| Register | ✅ | `AuthRoute.Register` | `AUTH/register/RegisterScreen.kt` |
| Forgot Password | ✅ | `ForgotPasswordRoute` | `AUTH/forgotpassword/ForgotPasswordScreen.kt` |
| OTP Verification | ✅ | `OtpVerificationRoute(contact)` | `AUTH/otp/OtpVerificationScreen.kt` |
| Reset Password | ✅ | `ResetPasswordRoute(contact)` | `AUTH/resetpassword/ResetPasswordScreen.kt` |

**Login**
- **Fields:** teacher platform code, email or phone, password with a show/hide toggle, and "Remember this device". It validates the fields before submitting.
- **Links:** Forgot Password and Register. The Google and Facebook buttons only show "coming soon".
- **On success:** it opens Home with `replaceAll`.
- **TODO:**
  - Send the platform code in the login request.
  - Store tokens in secure platform storage (Android Keystore, iOS Keychain, an encrypted file on Desktop), never in plain preferences.
  - Save the account to the session manager so the student can switch to it later.

**Register**
- **Fields:** teacher platform code, full name, email or username, phone with a country code, password with a strength meter, confirm password, and accept terms.
- **On success:** it opens Home.
- **TODO:** send the platform code and email in the register request. Go to OTP Verification if the backend asks for it.

**Forgot Password → OTP Verification → Reset Password**
- **Forgot Password:** the student enters their email or phone and taps Send Code.
- **OTP Verification:** the student types the code into `JanaOtpInputField` and taps Verify. A Resend option is available.
- **Reset Password:** the student enters and confirms a new password. On success, `replaceAll(AuthRoute.Login())`.
- **TODO:** connect real endpoints, add a resend cooldown timer, and add rate-limit errors.

### 2.3 Home host (bottom navigation)

| Screen | Status | Route | Code |
|---|---|---|---|
| Home host | ✅ | `HomeRoute.Root` | `HOME/HomeScreen.kt`, `HomeContract.kt`, `HomeViewModel.kt` |

- **Top bar:** the same on every tab, "Mr./Mrs. {teacher name} · {subject}" (`homeTopBarTitle`). It falls back to "Jana" when the name is unknown.
- **Bottom tabs**, in order (`HomeTab`):

| # | Tab | Icon | Enum value | Screen |
|---|---|---|---|---|
| 1 | Live | `Videocam` | `LIVE_LESSONS` | `LiveLessonsTabScreen` |
| 2 | Teacher | `School` | `MY_TEACHER_CHAT` | `TeacherTabScreen` |
| 3 | JANA AI | `AutoAwesome` | `JANA_AI` | `JanaAiTabScreen` |
| 4 | Courses | `MenuBook` | `COURSES` | `CoursesTabScreen` |
| 5 | Profile | `Person` | `PROFILE` | `ProfileTabScreen` |

- **TODO:** `HomeViewModel` hardcodes the teacher name, gender and subject. Read them from the active teacher context instead (see section 3, P1).

### 2.4 Live tab

| Screen | Status | Route | Code |
|---|---|---|---|
| Live Lessons (3 inner tabs) | ✅ | tab 1 | `HOME/tabs/live/presentation/list/LiveLessonsScreen.kt` |
| Lesson Detail | ✅ | `HomeRoute.LessonDetail(lessonId)` | `HOME/tabs/live/presentation/detail/LessonDetailScreen.kt` |
| File Preview | 🟡 | `HomeRoute.FilePreview(title, url, fileType)` | `HOME/tabs/live/presentation/preview/FilePreviewScreen.kt` |

**Live Lessons** has three inner tabs (`JanaInnerTabRow`):
- **Upcoming:** a large card for the next or live-now lesson, with date, time, a countdown when it starts within 60 minutes, and "Join Live (Zoom)". A calendar sync card sits below it.
- **Next:** a short list of the remaining future lessons.
- **Previous:** past lessons, each marked "Ended".

Tapping any lesson opens Lesson Detail. Lesson rows don't show the teacher's name, because it is already in the top bar.

**Lesson Detail**
- **Top bar:** the lesson's name.
- **Content:** title, subject, date and time, status chip, and description.
- **Files:** PDF, DOCX and PPTX, each with Preview and Download.
- **Exams:** exams attached to the lesson, each with a "Start Exam" button.

**File Preview**
- Opens a lesson file inside the app.
- **TODO:** check that PDF, DOCX and PPTX all render on Android, iOS and Desktop. Add a download progress indicator and offline caching.

**Live tab gaps**
- **Zoom:** joining opens the Zoom URL. The spec asks for the native Zoom SDK on Android and iOS and a desktop meeting integration.
- **Attendance:** there is no attendance status.
- **iOS calendar sync:** it only opens the Calendar app. Adding events needs EventKit.

### 2.5 Teacher tab

| Screen | Status | Route | Code |
|---|---|---|---|
| Teacher Profile | ✅ | tab 2 | `HOME/tabs/teacher/presentation/profile/TeacherProfileScreen.kt` |
| Teacher Chat | 🟡 | `HomeRoute.TeacherChat` | `HOME/tabs/teacher/presentation/chat/TeacherChatScreen.kt` |

**Teacher Profile** shows only the active teacher. Each section loads separately, with its own loading, error-with-retry and empty states. Top to bottom:
1. **Header:** `JanaProfileHeader` with a Coil photo (initials as fallback), "Mr./Mrs. name", subject and bio.
2. **Chat with teacher:** a `JanaNavigationCard` that opens Teacher Chat.
3. **Courses and subscriptions:** this teacher's courses on `JanaCourseCard`. Tapping a card opens Course Detail. Subscribe opens `CourseDetail(id, openCheckout = true)`.
4. **Live lessons and subscription:** a `JanaSubscriptionStatusCard` (active until a date, or Subscribe with the price, using the checkout sheet), then the upcoming lessons.

**Teacher Chat**
- **Top bar:** the teacher's avatar and name.
- **Content:** message bubbles (`JanaChatBubble`), the newest at the bottom, and an input box (`JanaChatInput`) whose Send button is disabled while the box is empty.
- **TODO:** connect `GET /api/v1/conversations` and `/conversations/{id}/messages` and WebSocket real-time updates. Add read receipts, attachments, and push notifications for new messages.

### 2.6 JANA AI tab

| Screen | Status | Route | Code |
|---|---|---|---|
| JANA AI chat | 🟡 | tab 3 | `HOME/tabs/janaai/JanaAiTabScreen.kt`, `AiChatContract.kt`, `AiChatViewModel.kt` |

- **What it shows:** a session banner for the next lesson, AI and user message bubbles with highlighted phrases and equations, quick replies, quick actions (Prep for Session, Review Notes, Socratic check, Exam Mode), and an input box.
- **TODO:**
  - Send every message through the backend at `POST /api/v1/ai/chat`. The app must never call Gemini directly.
  - Remove the hardcoded session data (`sessionTeacher = "Dr. Ahmed Hassan"` and similar) and use the active teacher context.
  - Build voice input, chat history and the quick actions, which only show "coming soon" today.
  - Add the spec's modes: lesson explanation, step-by-step hints, practice questions and lesson summary.

### 2.7 Courses tab, learning and exams

| Screen | Status | Route | Code |
|---|---|---|---|
| Courses list | ✅ | tab 4 | `HOME/tabs/courses/presentation/list/CoursesScreen.kt` |
| Course Detail | ✅ | `HomeRoute.CourseDetail(courseId, openCheckout)` | `HOME/tabs/courses/presentation/detail/CourseDetailScreen.kt` |
| Checkout sheet | ✅ | bottom sheet in Course Detail | `CourseCheckoutSheetContent` + `JanaBottomSheet` |
| Lesson Player | 🟡 | `HomeRoute.LessonPlayer(lessonId, courseId)` | `HOME/tabs/courses/presentation/player/LessonPlayerScreen.kt` |
| Exam flow | ✅ | `ExamInstructions` / `ExamQuestions` / `ExamResults` / `ExamAttemptHistory` | `HOME/tabs/courses/presentation/exams/ExamScreen.kt` |

**Courses list**
- One `JanaCourseCard` per row in a `LazyColumn`. Each card has a 1dp `outlineVariant` border and no shadow.
- **Subscribed course:** progress bar, subject chips, and Start or Continue.
- **Locked course:** lock chip, price (`JanaPriceTag`) and Subscribe. Subscribe opens Course Detail with the checkout sheet already open.
- A locked course with no price shows as locked with no Subscribe button.
- The list updates by itself after a purchase, through `ObserveCoursesUseCase` and `CourseCatalogStore`.

**Course Detail**
- **Top bar:** the course's name.
- **Header:** description, subjects and progress.
- **Units:** sections that expand to show their lessons (`CourseUnitSection`, `CourseLessonItem`).
- **When locked:** lessons show a lock and tapping one shows "Subscribe to unlock this lesson". A Subscribe & Pay bar sits at the bottom.

**Checkout sheet**
- The student picks a payment method (Card, Wallet or Fawry) and taps "Pay {price}".
- The sheet steps through processing, then verifying. It ends with "Subscription activated" or a failure message with Retry.
- If a payment comes back PENDING, Retry checks the same payment again instead of starting a new one. The paid payment is kept until reloading the course confirms the unlock, so the student is never charged twice.

**Lesson Player**
- Has tabs for Zoom session, Notes and Exam, mute and video toggles, seeking, a completion toggle, and a Start Exam button.
- **TODO:**
  - **Recorded video:** play recorded lessons with resume from the last position, mark the lesson complete when the video finishes, and save progress to the backend.
  - **Video player:** check which player is used on each platform.
  - **Lesson files:** add a tab or button for the lesson's files that opens File Preview.

**Exam flow** (`ExamStep`: `INSTRUCTIONS` → `QUESTIONS` → `RESULTS` → `ATTEMPT_HISTORY`)
- **Instructions:** exam details, then Start.
- **Questions:** one question at a time with Next and Previous, a flag for review, and a countdown (`remainingSeconds`). A confirmation dialog appears before submitting.
- **Results:** the score.
- **Attempt History:** past attempts, with a Retake button.
- **TODO:**
  - Add the remaining question types: true/false, multiple correct answers and written answers. Today only single-choice options exist.
  - Submit automatically when the timer reaches zero.
  - Support open (untimed) exams.
  - Check deadlines and attempt limits on the backend (`POST /api/v1/exams/{id}/attempts`, `POST /api/v1/exam-attempts/{id}/submit`). Don't trust the timer on the device.

### 2.8 Profile tab and its screens

| Screen | Status | Route | Code |
|---|---|---|---|
| Profile | ✅ | tab 5 | `HOME/tabs/profile/presentation/profile/ProfileScreen.kt` |
| Edit Profile | ✅ | `HomeRoute.EditProfile` | `.../profile/presentation/edit/EditProfileScreen.kt` |
| Syllabus | ✅ | `HomeRoute.Syllabus` | `.../profile/presentation/syllabus/SyllabusScreen.kt` |
| Progress | ✅ | `HomeRoute.Progress` | `.../profile/presentation/progress/ProgressScreen.kt` |
| Saved Platforms (switch teacher) | 🟡 | `HomeRoute.SavedPlatforms` | `.../profile/presentation/platforms/SavedPlatformsScreen.kt` |
| Notifications list | 🟡 uncommitted | `HomeRoute.NotificationsList` | `.../profile/presentation/notifications/NotificationsScreen.kt` |
| Lesson Feedback and Feedback History | 🟡 uncommitted | `HomeRoute.LessonFeedback(lessonId, title)`, `HomeRoute.FeedbackHistory` | `.../profile/presentation/feedback/FeedbackScreen.kt` |
| Subscriptions and Payment History | 🟡 uncommitted | `HomeRoute.SubscriptionsAndPayments`, `HomeRoute.PaymentHistory` | `.../profile/presentation/subscriptions/SubscriptionsScreen.kt` |
| Settings | 🟡 uncommitted | `HomeRoute.Settings` | `.../profile/presentation/settings/SettingsScreen.kt` |

**Profile** (a `LazyColumn` of sections)
- **Header:** avatar, name, email, phone and "Edit profile".
- **Learning:** a progress ring summary, plus Progress and Syllabus rows.
- **Notifications:** a main switch and five switches for live lesson reminders, exam reminders, new messages, feedback and subscription expiry. The five are disabled while the main switch is off. Saved in DataStore.
- **Preferences:** language, Arabic or English, picked in a selection sheet. Switching restarts the app on Home.
- **Account:** current teacher platform, subscriptions, about and version, and Logout. Logout asks for confirmation (`JanaConfirmDialog`), then calls `replaceAll(AuthRoute.Login())`.

**Edit Profile**
- **Fields:** name, phone and email, with validation. Saving shows a loading state, then a snackbar, then goes back.
- The "Change photo" button is hidden until there is an upload endpoint. Port WearVerse's `ImagePicker.kt` once `POST /api/v1/me/avatar` exists.

**Syllabus**
- Shows the student's subscribed courses with their units and lessons, read-only. Tapping a course opens Course Detail.

**Progress**
- Shows overall completion, a progress bar for each course (`JanaLabeledProgressBar`), the number of live lessons attended, and exams (`JanaStatCard`).
- The summary on the Profile tab briefly shows a spinner each time a course changes.

**Saved Platforms**
- Lists the teacher accounts saved on this device. The student can switch to an account, remove one, or add one by platform code. Adding asks for credentials.
- **TODO:** build the real multi-account session manager and active teacher context (section 3, P1).

**Notifications list**
- Notification items, tapping one, and "Mark all read".
- **TODO:** commit this work. Then send each notification type to the right screen (lesson, exam, chat, feedback, subscription), add push notifications (FCM on Android, APNs on iOS), and ask for the phone's notification permission.

**Feedback**
- **Lesson Feedback:** the student gives a rating and a comment after a lesson, then submits.
- **Feedback History:** the same screen in history mode, showing the teacher's comments.
- **TODO:** commit this work, open Lesson Feedback when a lesson ends, and notify the student when the teacher replies.

**Subscriptions and Payment History**
- Shows the current teacher's subscription plans and status, and a list of payment transactions.
- **TODO:** commit this work, then add renewal and an expiry warning. `GET /api/v1/me/subscriptions` and `GET /api/v1/subscriptions/plans` must be checked against the real backend.

**Settings**
- Language, dark mode and notifications toggles.
- **TODO:** commit this work. Settings now exist both here and on the Profile tab, so pick one place for each setting.

### 2.9 Old screens to delete 🗑️

No tab uses these files. They are left over from an earlier design.

| File | Why delete it |
|---|---|
| `HOME/tabs/teachers/` (`TeachersTabScreen`, `TeacherCard`, `TeacherSearchBar`, `SubjectFilterRow`, tests) | A teacher marketplace (browse and search teachers), which the spec forbids. Also remove the `teachers_*` strings. |
| `HOME/tabs/schedule/` (`ScheduleTabScreen` and tests) | Replaced by the Live tab. |
| `HOME/tabs/progress/ProgressTabScreen.kt` | Replaced by Profile → Progress. |
| `HOME/tabs/home/` (`HomeTabScreen`, dashboard cards) | Not in the 5-tab design. Its dashboard cards could be reused for a dashboard later. |

---

## 3. What is missing, in priority order

### P1 – Core business rules (not built)
1. **Active teacher context and session manager**
   - One `ActiveTeacherContext` that holds the active teacher id, student id, platform account id, branding and session state.
   - Every teacher-specific repository reads from it. Today the teacher is hardcoded in `HomeViewModel`, `MockTeacherData` and `AiChatState`.
   - Switching teacher clears the other teacher's in-memory data and invalidates cached data that belongs to them.
2. **Secure token storage and token refresh**
   - Store tokens in secure storage on each platform (expect/actual), never in plain preferences.
   - Refresh tokens through `POST /api/v1/auth/refresh` with Ktor's Auth plugin.
   - When a session expires, show a screen that asks the student to log in again.
3. **Dynamic teacher branding**
   - Build `TeacherBrandingRepository`, `GetTeacherBrandingUseCase`, `TeacherThemeManager` and `TeacherThemeState`.
   - Generate a Material 3 color scheme from the teacher's colors (from `GET /api/v1/me/branding`), save it per teacher, and apply it in `JanaTheme`.
   - The spec's `PlatformBranding` screen can be a preview inside Saved Platforms.
4. **Real backend wiring**
   - `core/network` has a Ktor client, but every repository is still mock.
   - Check each endpoint against the real Spring Boot backend before writing DTOs. Don't make up API contracts.

### P2 – Missing features on existing screens
5. **Recorded video:** play recorded lessons with resume, mark them complete, and save progress.
6. **Exams:** add the remaining question types, submit automatically when time runs out, support open exams, and check rules on the backend.
7. **Real-time teacher chat:** WebSocket messages and read receipts.
8. **Notifications:** push notifications, the phone's notification permission, and opening the right screen from each notification.
9. **Real payment gateway:** open the gateway's checkout URL, verify payments with backend callbacks, and fix the brief progress spinner after a purchase.
10. **Native Zoom and attendance:** the Zoom SDK on Android and iOS, a desktop meeting integration, and attendance status.

### P3 – Spec features not built
11. **Dashboard:** upcoming lessons, active subscriptions, recently opened courses, pending exams, recent feedback and progress. The spec lists a "Home" inside Main, but the current 5-tab design has no dashboard tab. Decide whether to add one or show these items on the Live tab.
12. **Offline caching:** Room in `core/database`, separated per teacher account.
13. **Tests:** ViewModel, repository and important UI tests. They were skipped on purpose while features were being built.
14. **iOS verification:** iOS code has not been compiled on a Mac. `core:database` fails to compile for iOS, a problem that already existed. The iOS language-switching code (`AppLocale.ios.kt`, `AppLanguagePlatform.kt`) needs a Mac build.

### Housekeeping
- Commit the uncommitted Feedback, Notifications, Settings and Subscriptions screens.
- Delete the old screens in section 2.9.
- Fix the deprecation warnings: use `Icons.AutoMirrored.Rounded.MenuBook` and `Icons.AutoMirrored.Filled.Assignment`, and replace `LocalClipboardManager` with `LocalClipboard`.
- Gradle can't download from `dl.google.com` on this machine because of a certificate error (`PKIX path building failed`). Fix that before adding new Google libraries. Once it's fixed, `EntryViewModelStoreDecorator` can be replaced by the official `rememberViewModelStoreNavEntryDecorator()`.

---

## 4. Shared UI components (`core/designsystem`)

Reuse these before creating new ones. Each one takes plain values and lambdas, never a ViewModel.

| Group | Components |
|---|---|
| Buttons and cards | `JanaButton`, `JanaOutlinedButton`, `JanaAmberButton`, `JanaAiButton`, `JanaCard`, `JanaLiveBadge`, `JanaLogoCard` |
| Top bars and tabs | `JanaTopBar`, `JanaBackTopBar`, `JanaInnerTabRow`, `JanaSubTabRow`, `JanaWeekStrip` |
| Inputs | `JanaTextField`, `JanaOtpInputField`, `JanaChatInput` |
| States | `JanaLoadingState`, `JanaErrorState`, `JanaEmptyState` |
| Lessons and files | `JanaStatusChip`, `JanaDateTimeLabel`, `JanaCountdownBadge`, `JanaFileTypeIcon`, `JanaSectionHeader` |
| Courses and commerce | `JanaCourseCard` (+ `JanaCourseCardUiModel`), `JanaLockedBadge`, `JanaPriceTag`, `JanaBottomSheet`, `JanaSubscriptionStatusCard` |
| Profile and settings | `JanaAvatar`, `JanaInitialsAvatar`, `JanaProfileHeader`, `JanaNavigationCard`, `JanaSettingsSection`, `JanaSettingsRow`, `JanaSwitchRow`, `JanaConfirmDialog` |
| Progress | `JanaProgressRing`, `JanaLabeledProgressBar`, `JanaStatCard` |
| Chat | `JanaChatBubble` |
| Platform actions (expect/actual) | `openUrl`, `openZoomUrl`, `openNativeCalendar`, `syncCalendar`, `previewFile` |
| Theme | `JanaTheme`, `Color.kt` tokens, `AppLocaleManager`, `LocalAppLanguage` |

The spec also asks for `JanaLessonCard`, `JanaExamCard` and `JanaDialog`. Today they exist as `UpcomingLessonCard`/`NextLessonItem` in the Live feature, `LessonExamCard` in the Live feature, and `JanaConfirmDialog`. Move the lesson and exam cards to `core/designsystem` when a second screen needs them.

---

## 5. Template for asking an AI to build a screen

```text
Build the <Screen name> screen for the Jana Student app (Kotlin Compose Multiplatform).
Read docs/SCREENS.md sections 1 and 4 first and follow every rule there.

Screen: <copy the screen's entry from section 2 or 3>
Route: HomeRoute.<Name>(<args>) in core/navigation/.../Routes.kt, wired in HomeEntryProvider.kt
Code location: HOME/tabs/<feature>/{data,domain,presentation/<screen>}/
Copy the patterns from: <an existing similar screen, e.g. tabs/teacher/presentation/profile>
Reuse these shared components: <names from section 4>
Data: mock repository with delay + Result.success and a TODO naming <endpoint>
Strings: add EN + AR keys to core/designsystem composeResources
Verify: .\gradlew.bat :feature:home:compileCommonMainKotlinMetadata :androidApp:assembleDebug
```
