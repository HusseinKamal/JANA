# JANA Backend: Requirements Prompt and Investigation Report

## 1. Summary

The JANA app (Kotlin Multiplatform and Compose; Android, iOS, Desktop) is a multi-tenant student app for private teachers. Each teacher is a "platform" identified by a teacher UUID or a 4-character teacher code. A student registers and logs in against one teacher.

Only the auth and branding endpoints are wired to a real backend today. The backend is Spring Boot with Swagger at `/v3/api-docs`, and it already serves those endpoints. Everything else is mock data with `TODO: replace with real API call` comments. Those comments name the intended endpoints, for example `GET /api/v1/courses`, `POST /api/v1/payments/{id}/verify` and `GET /api/v1/me/progress`. The mock DTOs and domain models define the shapes the backend must serve.

Section 2 is the copy-paste prompt for an AI coding agent. Section 3 is the evidence with file citations. Section 4 has conclusions and recommended fixes. Nothing in the repo was modified except this file.

Findings the backend team must act on:
- Wrong login credentials currently return HTTP 500 `INTERNAL_ERROR`. They must return 401.
- Two logins by the same account within one second return 500 (duplicate refresh token). Refresh tokens must be unique.
- The forgot-password flow in the app is mock only and passes only the contact to the reset screen. The real `reset-password` call needs `email`, `otp` and `newPassword`. This is a client gap and the prompt records an assumption for it.

---

## 2. THE PROMPT (copy everything between the markers)

<!-- BEGIN PROMPT -->

You are a senior backend engineer. Build the complete production-grade backend for **JANA**, a multi-tenant e-learning app for private teachers and their students. A Kotlin Multiplatform client (Android, iOS, Desktop) already exists and cannot be changed by you. Your backend must match the contracts below exactly. Items marked **[EVIDENCE]** come from the existing app code or the existing Swagger contract. Items marked **[ASSUMPTION]** are sensible additions you should implement but may adjust. Do not invent request fields on endpoints marked [EVIDENCE].

### 1. App overview and roles

- Each **teacher** owns a "platform": branding (logo, colors, tagline), courses, live lessons, a chat with students, and subscription plans. [EVIDENCE]
- A **student** signs up or logs in with a teacher identifier. A student can hold accounts on several teacher platforms. The client stores each as account `teacherId:userId` and has a "Saved platforms" screen to switch between them. [EVIDENCE]
- Roles in the Swagger enum: `STUDENT`, `TEACHER`, `ADMIN`, `PARENT`. The app only registers `STUDENT` and always sends `"role":"STUDENT"`. [EVIDENCE]
- A teacher must be approved by an admin before students can register. The client maps a 400 whose message contains "not approved" to a "teacher not approved" error. [EVIDENCE]
- Teacher and admin tooling is not in the app. Provide minimal admin and teacher endpoints, since the data must come from somewhere. [ASSUMPTION]
- Languages: English and Arabic, with RTL for Arabic (`AppLanguage` = `en` | `ar`). [EVIDENCE]
- Currency: EGP. Payment methods: `CARD`, `WALLET`, `FAWRY` (Egypt). [EVIDENCE]
- Teacher gender enum: `MALE`, `FEMALE`, `UNKNOWN`. The client uses it for the honorific. [EVIDENCE]

### 2. Recommended tech stack (default, adjustable)

- Kotlin 2 + Spring Boot 3 (Web, Validation, Security, Data JPA), JDK 21. This matches the existing backend: Spring-style validation messages and springdoc `/v3/api-docs` + Swagger UI. [EVIDENCE for Spring Boot]
- PostgreSQL 16, Flyway migrations, UUID primary keys.
- Redis for rate limiting, OTP storage and refresh-token revocation lists (optional; can be replaced by DB tables).
- JWT access tokens (HS256 or RS256, 15 min) and opaque or JWT refresh tokens (30 days, rotating, hashed in DB).
- springdoc-openapi for the OpenAPI document.
- Object storage (S3-compatible, such as MinIO locally) for avatars, lesson files and teacher branding images.
- WebSocket (STOMP or raw) for teacher chat push, plus REST fallback. REST is mandatory.
- Payment gateway abstraction (default: Paymob adapter, since it supports card, wallet and Fawry in Egypt). Put it behind a `PaymentGateway` interface so it is swappable. [ASSUMPTION]
- LLM provider abstraction for AI chat (default: OpenAI-compatible Chat Completions API). [ASSUMPTION]
- FCM for push notifications.
- Testing: JUnit 5, Testcontainers (Postgres, Redis), MockMvc or REST-assured. Packaging: Docker, docker-compose.

### 3. Global API conventions [EVIDENCE unless noted]

- Base URL is the server root, for example `http://10.0.2.2:8080` for the Android emulator, `http://localhost:8080`, and production `https://api.jana.app`. All paths are absolute and start with `/api/v1`. The client builds URLs as base + absolute path, so do not rely on a base path.
- JSON only. The client ignores unknown fields, so adding response fields is safe. Never rename or remove the fields listed below.
- Auth header: `Authorization: Bearer <accessToken>`.
- **Error body (all errors):**
  ```json
  {"code":"VALIDATION_ERROR","message":"password: Password must be at least 8 characters","timestamp":1796729245417}
  ```
  `timestamp` is epoch milliseconds (a number). Codes: `VALIDATION_ERROR` (400), `NOT_FOUND` (404), `UNAUTHORIZED` (401), `FORBIDDEN` (403), `CONFLICT` (409), `INTERNAL_ERROR` (500). Add `RATE_LIMITED` (429), `PAYMENT_REQUIRED` (402) and `UNPROCESSABLE` (422) [ASSUMPTION].
- Validation messages for 400 must look like `field: reason` (multiple joined by `; `). The client parses text before the first `:` and recognises `email`, `password`, `fullName`, `teacherId`. [EVIDENCE: `AuthErrorMapper.fieldOf`]
- The client treats any 5xx as "server problem". It treats 409 or a code containing `EXISTS`, `DUPLICATE` or `CONFLICT` as "email already used".
- Response bodies are returned directly. There is no `{data: ...}` envelope on the existing endpoints. Keep that for all new endpoints. (`sharedmodels.ApiResponse` exists in the app but is unused by the real calls.)
- Timestamps: ISO-8601 UTC strings for `createdAt`/`updatedAt` (see `BrandingDto`). Epoch milliseconds (`Long`) where the DTO names it `...EpochMs` / `...Ms`.
- IDs are strings (UUID).
- Pagination [ASSUMPTION]: list endpoints accept `?page=0&size=20`, default size 20, max 100, and return a plain JSON array plus headers `X-Total-Count` and `X-Page`. Keep arrays as the body because the client currently deserialises lists as `List<Dto>`.
- Tenant scoping: every authenticated request is scoped to the active teacher platform. That platform is taken from the JWT claims (`teacherId`, `userId`, `role`). The client does not send a teacher id on these calls. [EVIDENCE: TODO comments say "scoped to the active teacher platform via the authenticated session"]
- Client timeouts: connect 15 s, socket 60 s, request 60 s. Keep every endpoint under 10 s. Make payment verification idempotent.
- On 401 the client calls refresh once and retries. If refresh returns any HTTP error, the client logs the user out. If refresh fails by network, the client keeps the session.

### 4. Authentication and session (REAL, implemented today in the client)

Public (no bearer): login, register, refresh, forgot-password, reset-password, `GET /branding/{id}`. All other endpoints need a bearer token. Logout needs one.

**4.1 `POST /api/v1/auth/register`**
Request:
```json
{"email":"a@b.com","fullName":"Sara Ali","password":"min8chars","role":"STUDENT","teacherId":"<uuid or 4-char code>"}
```
Validation: `email` well-formed, `fullName` required, `password` at least 8 characters (message: `password: Password must be at least 8 characters`), `role` in `STUDENT|TEACHER|ADMIN|PARENT` (only allow `STUDENT` from this public endpoint [ASSUMPTION]), `teacherId` UUID or teacher code.
Response 200 or 201: `AuthResponse` (below).
Errors: 400 `VALIDATION_ERROR`; 400 with message containing `not approved` (teacher not approved); 404 `NOT_FOUND` "Teacher not found"; 409 `CONFLICT` email already registered on this platform. A student may reuse one email on different teacher platforms. [ASSUMPTION: uniqueness is `(email, teacher_id)`.]

**4.2 `POST /api/v1/auth/login`**
Request: `{"email":"...","password":"...","teacherCode":"QSBT"}`. `teacherCode` is optional and carries the 4-character code, or the client omits it when it only has a UUID. Also accept `teacherId` (UUID) [ASSUMPTION]. The Swagger `LoginRequest` listed only email and password, and the backend accepted the extra `teacherCode`.
Response: `AuthResponse`.
Errors: **401 `UNAUTHORIZED` for wrong credentials (the current backend returns 500 and that is a bug).** The client also accepts 403. 404 "Teacher not found" for an unknown code. 400 `VALIDATION_ERROR`. 400 "not approved". 429 after too many failures.
Bug to fix: two logins of the same account within one second must not fail. Make refresh tokens unique (random 256-bit value or a `jti` claim), not derived from time.

**4.3 `AuthResponse`** (all fields required)
```json
{
  "accessToken":"jwt",
  "refreshToken":"opaque-or-jwt",
  "user":{
    "id":"uuid","email":"a@b.com","fullName":"Sara Ali","avatarUrl":null,
    "role":"STUDENT","status":"ACTIVE","emailVerified":false,"profileComplete":false
  },
  "isNewUser":true
}
```
`status` enum: `ACTIVE|SUSPENDED|DELETED`. A suspended or deleted user gets 403 on login. `isNewUser` is true only on register (and optionally the first login).

**4.4 `POST /api/v1/auth/refresh`**
Request `{"refreshToken":"..."}`. Response: `AuthResponse`. The core network client reads only `accessToken` and `refreshToken` from it, so both must be present. Rotate the refresh token on every use and invalidate the old one. A reused or expired token returns 401. Any 4xx or 5xx from this endpoint makes the client log the user out, so return 401 only for truly invalid tokens.

**4.5 `POST /api/v1/auth/logout`**
Request `{"refreshToken":"..."}`. Bearer required. Response 200 with an empty body. The client ignores any failure. Revoke that refresh token.

**4.6 Password reset (the app UI has: forgot password, then OTP screen with a 4-digit code and a 30 s resend timer, then reset password)**
- `POST /api/v1/auth/forgot-password` `{"email":"..."}` returns 200 with an empty body. Always return 200 even if the email is unknown (no account enumeration). The app UI also says "email or phone"; support email only, and accept phone as a later extension [ASSUMPTION].
- `POST /api/v1/auth/reset-password` `{"email":"...","otp":"1234","newPassword":"min8"}` returns `AuthResponse` [EVIDENCE: Swagger]. It revokes all refresh tokens for that user.
- OTP: **4 digits** (the UI blocks submits shorter than 4) [EVIDENCE], valid 10 minutes, at most 5 attempts, resend allowed after 30 s [EVIDENCE: `resendCountdown = 30`]. Store a hash. [ASSUMPTION for TTL and attempts.]
- [ASSUMPTION] Add `POST /api/v1/auth/verify-reset-otp` `{email, otp}` returning 200 so the OTP screen can verify before the reset screen. The client currently skips this call and sends the OTP only at reset time. Keep both paths working: `reset-password` must verify the OTP itself.
- Email verification (in Swagger): `POST /api/v1/auth/verify-email` `{"otp":"..."}` (bearer) and `POST /api/v1/auth/resend-verification` (bearer). The client does not call them yet, and `emailVerified=false` does not block login.
- Social login (Google, Facebook) buttons exist in the UI but show "coming soon". Do not build it. [EVIDENCE]

**4.7 `GET /api/v1/branding/{teacherId}`** (public)
`{teacherId}` accepts a UUID or the 4-character code. The client calls it before login and register to validate the teacher and to show branding.
Response `BrandingDto`:
```json
{
  "id":"uuid","teacherId":"uuid","teacherCode":"QSBT","displayName":"Ahmed","tagline":"...",
  "logoUrl":"https://...","bannerUrl":"https://...","primaryColor":"#RRGGBB","secondaryColor":"#RRGGBB",
  "aboutHtml":"<p>..</p>","socialLinks":{"facebook":"https://..."},
  "createdAt":"2025-01-01T00:00:00Z","updatedAt":"2025-01-01T00:00:00Z"
}
```
Only `id` and `teacherId` are required; all others are nullable. `socialLinks` is a JSON object with arbitrary values.
Errors: 404 "Teacher not found" (unknown teacher). 404 "Branding not configured for this teacher" (teacher exists, no branding). The client matches the substring `not configured`, so keep that wording. It continues without branding in that case. 400 for a malformed id also counts as teacher-not-found.

**4.8 Other endpoints already in Swagger (keep)**
- `GET /api/v1/students/me` (bearer) returns `{userId,email,fullName,avatarUrl,profileImage,timezone,preferredLanguage,bio,emailVerified}`.
- `GET /api/v1/teachers`, `GET /api/v1/teachers/me`, `GET /api/v1/enrollment/teachers`, `/api/v1/admin/teachers/{teacherId}/branding`, `PUT /api/v1/me/branding` (teacher edits branding), `POST /api/v1/me/avatar` (see section 9).
Keep them as they exist today. Their exact schemas are not in the app code. Re-read `/v3/api-docs` of the running backend before changing them.

**4.9 Tokens and security details**
- Access token claims: `sub`=userId, `teacherId`, `role`, `exp`. Short TTL. The client refreshes on 401.
- Never log passwords. Hash with BCrypt or Argon2. The client masks `password`, `newPassword` and `confirmPassword` in its own logs.
- The client sends a bearer token on every non-public path. A 401 on a public path (wrong password) is final.

### 5. Data model (PostgreSQL)

All tables have `id uuid pk`, `created_at`, `updated_at`. Add soft-delete where noted.

- `users` (id, email, password_hash, full_name, avatar_url, role enum, status enum `ACTIVE|SUSPENDED|DELETED`, email_verified bool, profile_complete bool, phone nullable, bio nullable, timezone default `Africa/Cairo`, preferred_language `en|ar`, teacher_id fk nullable for students). Unique `(email, teacher_id)`. [phone is an ASSUMPTION; see Edit Profile.]
- `teachers` (id, user_id fk, teacher_code char(4) unique, approved bool, approved_by, approved_at, gender `MALE|FEMALE|UNKNOWN`, subject, bio, photo_url).
- `teacher_branding` (id, teacher_id unique fk, display_name, tagline, logo_url, banner_url, primary_color, secondary_color, about_html, social_links jsonb).
- `enrollments` (student_user_id, teacher_id, created_at; unique pair; `is_active` flag = "active platform" for the saved-platforms screen).
- `refresh_tokens` (id, user_id, token_hash unique, expires_at, revoked_at, replaced_by, user_agent, ip).
- `otp_codes` (id, email, purpose `RESET|VERIFY_EMAIL`, code_hash, expires_at, attempts, consumed_at).
- `courses` (id, teacher_id, title, description, image_url, subjects text[], total_lessons derived, price_amount numeric(10,2) nullable, price_currency char(3) default `EGP`, published bool).
- `course_units` (id, course_id, title, sort_order).
- `course_lessons` (id, unit_id, title, duration_minutes, has_exam bool, zoom_meeting_id, zoom_passcode, zoom_url, teacher_name, subject, description, total_duration_seconds).
- `course_subscriptions` (id, student_id, course_id, status `ACTIVE|EXPIRED|CANCELLED`, started_at, expires_at nullable, payment_id fk).
- `lesson_progress` (student_id, lesson_id, is_completed bool, last_position_seconds, notes text, updated_at; unique pair).
- `live_lessons` (id, teacher_id, subject, level, title, teacher_name, start_at timestamptz, end_at, status `UPCOMING|LIVE_NOW|ENDED`, zoom_url, description).
- `lesson_files` (id, lesson_id (live or course lesson), title, size_bytes, file_type `PDF|DOCX|PPTX|OTHER`, storage_key).
- `exams` (id, lesson_id nullable, course_id nullable, title, subject, is_timed bool, duration_minutes, passing_score_percent default 70, instructions text[]).
- `exam_questions` (id, exam_id, text, sort_order, correct_option_id fk). `exam_options` (id, question_id, text, sort_order).
- `exam_attempts` (id, exam_id, student_id, started_at, submitted_at, score_percent, correct_count, total_count, is_passed, time_taken_seconds). `exam_answers` (attempt_id, question_id, selected_option_id nullable, flagged bool).
- `feedback` (id, student_id, lesson_id, teacher_id, rating smallint 1..5, comment text, created_at).
- `conversations` (id, teacher_id, student_id unique pair). `chat_messages` (id, conversation_id, sender_user_id, text, sent_at, read_at nullable).
- `subscription_plans` (id, teacher_id, code e.g. `live_monthly`, name, price_amount, price_currency, duration_days default 30, kind `LIVE_LESSONS|COURSE_BUNDLE`, active).
- `plan_subscriptions` (id, student_id, plan_id, status `ACTIVE|EXPIRED|NOT_SUBSCRIBED` derived, expires_at, payment_id).
- `payments` (id, student_id, teacher_id, item_type `COURSE|PLAN`, item_id, method `CARD|WALLET|FAWRY`, amount, currency, status `PENDING|SUCCESS|FAILED`, gateway, gateway_ref, checkout_url, created_at, verified_at). Unique `(gateway, gateway_ref)`.
- `notification_settings` (user_id unique, enabled, live_lesson_reminders, exam_reminders, new_messages, feedback, subscription_expiry; all default true).
- `notifications` (id, user_id, type, title, body, data jsonb, is_read, created_at).
- `device_tokens` (user_id, token unique, platform `ANDROID|IOS|DESKTOP`, locale).
- `ai_conversations` (id, user_id, title, subject, created_at), `ai_messages` (id, conversation_id, role `user|assistant`, content, badge, highlight_phrase, equation_display, content2, next_step_prompt, created_at, tokens_in, tokens_out).
- `audit_log` (id, actor_id, action, entity, entity_id, ip, created_at).

Add indexes on every foreign key, on `live_lessons(teacher_id,start_at)` and on `chat_messages(conversation_id,sent_at)`.

### 6. Courses, locked content, enrollment and payment [EVIDENCE for shapes; endpoint paths from client TODO comments]

**Rules**
- A course is **locked** until the student has an active `course_subscriptions` row. Subscription can only be granted by the backend after verified payment. The client only reflects the verified result.
- `price` null means "unknown". The client then shows no Subscribe button, and null is never treated as free. A purchasable course must always have a price.
- There is no promo or unlock-code feature in the app. Do not build one unless requested. [ASSUMPTION: optional later.] Payment is the only unlock path.
- The Courses list shows all of the teacher's published courses. Locked courses show the price. Locked courses show 0 completed lessons.

**`GET /api/v1/courses`** returns an array of:
```json
{
  "id":"uuid","title":"Advanced Mathematics","description":"...","imageUrl":null,
  "totalLessons":6,"completedLessons":4,"subjects":["Calculus","Linear Algebra"],
  "isSubscribed":true,"price":{"amount":450.0,"currencyCode":"EGP"}
}
```
`completedLessons` is per student. `price` may be null. `price.amount` is a number.

**`GET /api/v1/courses/{id}`** returns the same object. 404 `NOT_FOUND` if the course does not exist on this teacher's platform.

**`GET /api/v1/courses/{id}/units`** returns an array of `CourseUnit`:
```json
{
  "id":"...","title":"Foundations","order":1,
  "lessons":[
    {"id":"...","title":"Introduction & Core Concepts","durationMinutes":45,"isCompleted":false,"hasExam":false,
     "zoomMeetingId":"854-129-9031","zoomPasscode":"JANA2024","zoomUrl":"https://zoom.us/j/8541299031",
     "teacherName":"Dr. Ahmed Hassan","subject":"Mathematics","description":"...",
     "lastPositionSeconds":300,"totalDurationSeconds":1800}
  ]
}
```
For a locked course, return 403 `FORBIDDEN` with message `Course is not subscribed`, or return lesson titles only with Zoom fields blanked. Choose the latter so the Course Details page can preview the syllabus: blank `zoomMeetingId`, `zoomPasscode` and `zoomUrl`. [ASSUMPTION]

**`GET /api/v1/lessons/{lessonId}`** [ASSUMPTION] returns one `CourseLesson` for the Lesson Player (the player currently loads a mock). It requires a subscription.
**`PUT /api/v1/lessons/{lessonId}/progress`** [ASSUMPTION] body `{"isCompleted":true,"lastPositionSeconds":300,"notes":"..."}`. It stores completion toggle, last position and notes. `GET` of the lesson returns them.

**Checkout and payment**
- `POST /api/v1/courses/{id}/checkout` body `{"method":"CARD"}` where `method` is `CARD|WALLET|FAWRY`. Response `CheckoutSession`:
  ```json
  {"id":"chk_...","itemId":"<courseId>","amount":450.0,"currencyCode":"EGP","checkoutUrl":null}
  ```
  `checkoutUrl` is the hosted gateway page (nullable). Error 404 for an unknown course. 422 or 400 when the course has no price. 409 if the student is already subscribed.
- `POST /api/v1/payments/{id}/verify` (no body). `{id}` is the checkout id. Response `PaymentVerification`:
  ```json
  {"checkoutId":"chk_...","status":"SUCCESS","isSubscribed":true}
  ```
  `status` is `SUCCESS|PENDING|FAILED`. An unknown id returns 200 with `status=FAILED, isSubscribed=false` (the mock does this). On `SUCCESS` the backend creates the course or plan subscription in the same transaction. The call must be idempotent.
- Add a gateway webhook `POST /api/v1/payments/webhook/{gateway}` (public, HMAC-verified) that marks payments paid even if the app never calls verify. [ASSUMPTION]
- A student may only verify their own checkouts. Verify amounts and currency server-side. Never trust client-sent prices.

**Live-lessons plan** [EVIDENCE: `TeacherSubscription`]
- `GET /api/v1/subscriptions/plans` returns plans for the active teacher. `GET /api/v1/me/subscriptions` returns the student's live-lessons subscription. Response of the latter (maps to `TeacherSubscription`):
  ```json
  {"planId":"live_monthly","planName":"Monthly live lessons","status":"NOT_SUBSCRIBED","expiresAtMs":null,
   "price":{"amount":200.0,"currencyCode":"EGP"}}
  ```
  `status` is `ACTIVE|EXPIRED|NOT_SUBSCRIBED`. `expiresAtMs` is epoch ms or null. Default plan duration is 30 days (the mock grants 30 days on verified payment).
- `POST /api/v1/subscriptions/{planId}/checkout` body `{"method":"CARD"}` returns `CheckoutSession`. Verification uses the same `POST /api/v1/payments/{id}/verify`. Unknown plan returns 404.
- A subscription expiry job sets status to `EXPIRED` and creates a `SUBSCRIPTION_EXPIRY` notification 3 days before and on expiry. [ASSUMPTION]

**Subscriptions and payment history screen** [EVIDENCE: `SubscriptionsViewModel` mock]
- `GET /api/v1/me/subscriptions/all` [ASSUMPTION] returns active items: `{id,title,typeLabel,priceText,renewalDate,isActive}`.
- `GET /api/v1/me/payments` [ASSUMPTION] returns `{id,title,amountText,dateText,paymentMethod,status}` where `status` is `COMPLETED|PENDING|FAILED` and `paymentMethod` is a display string such as `Credit Card (Visa ****4242)`. Return raw values (`amount`, `currency`, `createdAt`, `method`, `last4`) as well as the display strings.

### 7. Live lessons [EVIDENCE: DTOs in `LiveLessonDto`, `LessonFileDto`, `LessonExamDto`]

Paths are named in the client TODOs. All are bearer, scoped to the active teacher, and need an active live-lessons subscription [ASSUMPTION: the Teacher tab sells a "live lessons" plan].

- `GET /api/v1/live-lessons/upcoming` returns the lessons that are `LIVE_NOW` plus lessons later today, as `LiveLessonDto[]`.
- `GET /api/v1/live-lessons/next` returns later upcoming lessons.
- `GET /api/v1/live-lessons/previous` returns `ENDED` lessons, newest first. The profile "attended live lessons" counter uses its size.
- `GET /api/v1/live-lessons/{id}` returns one `LiveLessonDto`.
- `GET /api/v1/live-lessons/{id}/files` returns `LessonFileDto[]`.
- `GET /api/v1/live-lessons/{id}/exams` returns `LessonExamDto[]`.

`LiveLessonDto`:
```json
{
  "id":"lesson_1","subject":"MATHEMATICS","level":"HIGH SCHOOL SENIOR","title":"Advanced Calculus & Integration Techniques",
  "teacherName":"Dr. Ahmed Hassan","dateText":"Today, 4:00 PM","timeText":"4:00 PM – 5:30 PM",
  "startEpochMs":1700000000000,"status":"UPCOMING","minsUntilStart":60,
  "zoomUrl":"https://zoom.us/j/123456789","description":"..."
}
```
`status` is `UPCOMING|LIVE_NOW|ENDED` (anything else is treated as `UPCOMING`). `dateText` and `timeText` are display strings already localised by the server for the request language (see section 11); `startEpochMs` is the source of truth. `minsUntilStart` is computed at request time and is 0 for `LIVE_NOW` and `ENDED`. `zoomUrl` is empty for `ENDED`. The status is computed from `start_at`/`end_at` and "now", not stored manually.

`LessonFileDto`: `{"id","title","sizeText":"2.4 MB","fileType":"PDF|DOCX|PPTX","downloadUrl":"https://..."}`. Use short-lived signed URLs. `fileType` outside those three is treated as `PDF` by the client, so use `PDF`, `DOCX` or `PPTX`.
`LessonExamDto`: `{"id","title","isTimed":true,"durationMinutes":45,"examUrl":"https://..."}`. `durationMinutes` is 0 and `examUrl` empty when absent.

Calendar sync is done on-device. No backend work.
Reminders: send a push 15 minutes before a lesson to students with `live_lesson_reminders` on. [ASSUMPTION; the notification mock shows "starts in 15 minutes".]

### 8. Exams [EVIDENCE: `ExamModels`, `ExamViewModel` (all mock today); paths ASSUMPTION]

The client has four exam screens: instructions, questions with a countdown timer, results, attempt history.

- `GET /api/v1/exams/{examId}` returns:
  ```json
  {"id":"exam_1","title":"Calculus Integration Mid-Term Quiz","subject":"Mathematics","durationMinutes":15,
   "passingScorePercent":70,"totalQuestions":5,
   "instructions":["Ensure you have a stable internet connection before starting.","..."],
   "questions":[{"id":"q1","questionText":"...","options":[{"id":"o1","text":"x² + C"}]}]}
  ```
  **Never send `correctAnswerId` before submission.** The mock client holds it locally and scores locally. That is insecure, so the backend must score. The client will need a small change to adopt this; list it in your handoff notes.
- `POST /api/v1/exams/{examId}/attempts` starts an attempt and returns `{attemptId,startedAt,expiresAt}`.
- `POST /api/v1/exams/attempts/{attemptId}/submit` body `{"answers":[{"questionId":"q1","selectedOptionId":"o1","flagged":false}],"timeTakenSeconds":465}`. Response `ExamAttempt`:
  ```json
  {"attemptId":"att_1","examId":"...","examTitle":"...","dateText":"Just now","scorePercentage":80,"isPassed":true,
   "correctCount":4,"totalCount":5,"timeTakenText":"8 mins 20 secs"}
  ```
  `scorePercentage = floor(correct / total * 100)`, `isPassed = score >= passingScorePercent`. Unanswered questions count as wrong. Enforce the time limit server-side with a small grace period. Auto-submit on expiry.
- `GET /api/v1/exams/{examId}/attempts` returns the student's `ExamAttempt[]`, newest first. `GET /api/v1/exams/attempts/{attemptId}` returns one attempt (for the results screen).
- Retakes are allowed (a "Retake" button exists). Add an optional teacher setting for max attempts. [ASSUMPTION]
- Completed lessons that have an exam feed the "exams completed" counter in progress.

### 9. Student profile, settings, media

**Profile** [EVIDENCE: `StudentProfile`, `StudentProfileValidator`; TODO paths `GET/PUT /api/v1/me/profile`]
- `GET /api/v1/me/profile` returns `{"id":"...","fullName":"Hussein Kamal","email":"h@example.com","phone":"+20 100 123 4567","photoUrl":null}`.
- `PUT /api/v1/me/profile` body `{"fullName","email","phone"}`, response is the updated profile.
- Validation to mirror the client: `fullName` trimmed, at least 2 characters. `email` is optional (blank allowed) but must be well-formed if present. `phone` is required, characters in `0-9 + - ( )` and space, with 8 to 15 digits. Return `VALIDATION_ERROR` with `field: reason` messages.
- The phone field exists in the profile UI but the register API has no phone. Store `phone` on `users`. Changing `email` should reset `emailVerified` and trigger verification. [ASSUMPTION]
- Also keep the Swagger `GET /api/v1/students/me` working.

**Avatar / media**
- `POST /api/v1/me/avatar` (multipart, field `file`, JPEG or PNG or WebP, max 5 MB) returns `{"avatarUrl":"https://..."}`. It is in Swagger already. Strip EXIF, resize to at most 512 px, serve through CDN URLs.
- Teacher-side media upload (branding images, lesson files up to 100 MB, signed upload URLs) is [ASSUMPTION].
- Validate MIME by content, not by extension. Scan or restrict executable types.

**Notification settings** [EVIDENCE: `NotificationPreferences`; TODO path `PUT /api/v1/me/notification-settings`]
- `GET` and `PUT /api/v1/me/notification-settings`:
  ```json
  {"enabled":true,"liveLessonReminders":true,"examReminders":true,"newMessages":true,"feedback":true,"subscriptionExpiry":true}
  ```
  `enabled` is a master switch. When it is false, the per-type values are kept but no push is sent. All default true. The client currently stores these locally and will sync.

**Language and dark mode** are device-local in the app. Store `preferred_language` (`en|ar`) on the user so server messages and emails use it [ASSUMPTION], and accept it in `PUT /api/v1/me/profile` as an optional field.

**Saved platforms (multi-teacher)** [EVIDENCE: `SavedPlatform` {code, teacherName, teacherGender, subject, isActive}; TODO `GET /api/v1/me/platform`, `GET /api/v1/enrollment/teachers`]
- `GET /api/v1/enrollment/teachers` returns the student's platforms:
  ```json
  [{"code":"QSBT","teacherName":"Ahmed","teacherGender":"MALE","subject":"Mathematics","isActive":true}]
  ```
- `POST /api/v1/enrollment/teachers` `{"code":"QSBT"}` adds a platform (404 if unknown, 409 if already added). `DELETE /api/v1/enrollment/teachers/{code}` removes it. Reject deleting the last one (the UI forbids it). `PUT /api/v1/enrollment/teachers/{code}/activate` switches the active platform.
- Note: the mock uses codes like `MATH101` (7 characters), while the login validator expects exactly 4 characters or a UUID. See the gaps list. Accept 4 to 12 alphanumeric characters server-side [ASSUMPTION] and keep issuing 4-character codes.
- `GET /api/v1/me/platform` returns the active teacher profile for the Teacher tab (maps to `TeacherProfile`):
  ```json
  {"id":"uuid","name":"Ahmed","gender":"MALE","subject":"Mathematics","bio":"...","photoUrl":"https://..."}
  ```
  `GET /api/v1/me/branding` returns the `BrandingDto` of the active teacher.
- Switching platform on the client means logging into that teacher's account (the session stores tokens per `teacherId:userId`). Issuing tokens per teacher platform is therefore required. Alternative [ASSUMPTION]: one user, many enrollments, and a `POST /auth/switch-platform`. Pick one and document it. Default: one user row per (email, teacher) as in section 5.

**Learning progress** [EVIDENCE: `LearningProgress`; TODO `GET /api/v1/me/progress`]
```json
{
  "courses":[{"courseId":"...","title":"...","completedLessons":4,"totalLessons":6}],
  "completedLessons":4,"totalLessons":12,"attendedLiveLessons":3,"examsCompleted":1
}
```
`attendedLiveLessons` may be null if unknown. `examsCompleted` counts completed lessons that have an exam, or distinct exams with a submitted attempt (choose the second and document it). Include only subscribed courses.

**Syllabus screen** is `GET /api/v1/courses` filtered to `isSubscribed=true`, plus `GET /api/v1/courses/{id}/units` for each. Offer `GET /api/v1/me/syllabus` as an aggregate to cut round trips. [ASSUMPTION]

**Feedback** [EVIDENCE: `FeedbackViewModel`; backend ASSUMPTION]
- `POST /api/v1/lessons/{lessonId}/feedback` `{"rating":1..5,"comment":"..."}`. The client requires a non-blank comment.
- `GET /api/v1/me/feedback` returns `{id,lessonTitle,teacherName,rating,comment,dateText,createdAt}[]`.
- The teacher can reply, and the student gets a `FEEDBACK` notification (the notification mock shows "responded to your lesson feedback").

### 10. Teacher chat [EVIDENCE: `ChatMessage`; TODO paths `/api/v1/conversations...`]

- `GET /api/v1/conversations` returns the student's conversation(s). A student has one conversation with the active teacher. Return `[{"id":"...","teacherId":"...","lastMessage":"...","unreadCount":0}]`.
- `GET /api/v1/conversations/{id}/messages` returns `ChatMessage[]` oldest first:
  ```json
  {"id":"msg_1","text":"Welcome!","sentAtMs":1700000000000,"isFromStudent":false,"isRead":true}
  ```
  Support `?before=<sentAtMs>&limit=50` for paging. [ASSUMPTION]
- `POST /api/v1/conversations/{id}/messages` body `{"text":"..."}`, response is the created `ChatMessage` with `isFromStudent=true,isRead=false`. Reject blank text with 400 (the client trims first). Max length 4000 characters. [ASSUMPTION]
- The client has no `conversationId`; it resolves the conversation implicitly. Provide a convenience alias `GET /api/v1/conversations/active/messages` and `POST /api/v1/conversations/active/messages` that use the student's conversation with the active teacher. [ASSUMPTION]
- Real time: a WebSocket at `/ws/chat` (bearer in the handshake) pushes new messages and read receipts. Mark messages as read when the student fetches them.
- Push a `NEW_MESSAGES` notification when the teacher replies and the student is offline.
- Teacher-side endpoints (list conversations, reply) are required for the teacher to answer. [ASSUMPTION]
- Rate limit: 30 messages per minute per user.

### 11. AI chat (JANA AI) [EVIDENCE: `AiChatContract`, `AiChatViewModel` are mock; provider not decided in the app]

The Socratic AI tutor screen shows: a session banner (subject, teacher, session time, focus), stats (sessionCount, activeSubjectsCount), quick actions (prep, review, socratic, exam), quick replies, a typing indicator, a microphone button (not implemented, "coming soon"), a history menu ("coming soon").

**Message shape the UI renders** (`AiMessage`):
```json
{
  "id":"msg_1","isFromUser":false,"content":"...","timestamp":"11:04 AM","badge":"Socratic Primer",
  "highlightPhrase":null,"equationDisplay":"2x² - 4x - 6 = 0","content2":"...","nextStepPrompt":null
}
```
All of `badge`, `highlightPhrase`, `equationDisplay`, `content2`, `nextStepPrompt` are optional. Provide `createdAt` (ISO) in addition to the display `timestamp`.

**Endpoints** (all [ASSUMPTION], shapes derived from the UI)
- `POST /api/v1/ai/chat` `{"conversationId":null,"message":"...","quickActionId":null,"subject":"Mathematics","language":"en"}` returns `{"conversationId":"...","userMessage":AiMessage,"reply":AiMessage,"quickReplies":[{"id":"r1","label":"..."}]}`. Optional streaming variant: `POST /api/v1/ai/chat/stream` with SSE.
- `GET /api/v1/ai/session` returns `{userName, sessionSubject, sessionTeacher, sessionTime, sessionFocus, sessionCount, activeSubjectsCount, quickActions:[{id,emoji,titleKey,subtitleKey}]}`. Derive from the student's next live lesson and past usage. `titleKey` values: `ai_action_prep`, `ai_action_review`, `ai_action_socratic`, `ai_action_exam` (resource keys resolved in the client).
- `GET /api/v1/ai/conversations` (history), `GET /api/v1/ai/conversations/{id}/messages`, `DELETE /api/v1/ai/conversations/{id}`.
- `POST /api/v1/ai/quick-actions/{actionId}` starts a guided flow.
- Voice input (mic) is out of scope. Leave a TODO.

**Provider integration**
- `LlmProvider` interface with one default implementation (OpenAI-compatible). Config by env: `LLM_BASE_URL`, `LLM_API_KEY`, `LLM_MODEL`, `LLM_TIMEOUT_SECONDS`, `LLM_MAX_TOKENS`.
- System prompt: a Socratic tutor. It guides with questions rather than answering outright, adapts to level and subject, replies in the user's language (Arabic or English), and stays on educational topics. Ask the model for structured JSON that fills `content`, `highlightPhrase`, `equationDisplay`, `content2`, `nextStepPrompt`, `badge` (`Socratic Primer`, `Reasoning Feedback`, `Socratic Guide`).
- Context: last 20 messages plus the student's current course and subject. Do not send email, phone or other PII to the provider.
- Rate limits: 20 messages per minute and 200 per day per student (configurable). Return 429 `RATE_LIMITED` with `Retry-After`. Daily token budget per teacher platform.
- Safety: input moderation, max input 2000 characters, refuse harmful requests, log blocked prompts without content.
- Persist conversations in `ai_conversations`/`ai_messages`. The provider call has a 30 s timeout (client limit is 60 s). On provider failure return 502 or 503 with a normal error body so the client can show a retry.

### 12. Notifications [EVIDENCE: notification screen and settings mock]

- Types: `LIVE_LESSON_REMINDERS`, `EXAM_REMINDERS`, `NEW_MESSAGES`, `FEEDBACK`, `SUBSCRIPTION_EXPIRY`, plus "New Lesson Material" (use `NEW_MESSAGES` or add `NEW_MATERIAL` [ASSUMPTION]), and "Exam Graded".
- `GET /api/v1/notifications?page=0&size=20` returns `{id,type,title,body,timeAgo?,createdAt,isRead}[]`. The UI mock shows `timeAgo` ("15m ago"); return `createdAt` and optionally a localized `timeAgo`.
- `POST /api/v1/notifications/{id}/read`, `POST /api/v1/notifications/read-all`, `GET /api/v1/notifications/unread-count`.
- `POST /api/v1/me/devices` `{"token":"...","platform":"ANDROID"}` registers an FCM token. `DELETE /api/v1/me/devices/{token}` on logout.
- Respect `notification_settings` per type and the master switch. Titles and bodies are localised by the user's `preferred_language`.
- Scheduler jobs: live-lesson reminder (15 minutes before), exam reminder, subscription expiry, exam graded, teacher reply.

### 13. Cross-cutting requirements

**Validation**: Bean Validation on every request, plus a global exception handler that returns the error body from section 3. Return `field: reason; field2: reason` for multi-field errors. Trim strings. Reject unknown enums with 400.
**Localization**: read `Accept-Language` (`en`, `ar`) and use the user's `preferred_language` when authenticated. Localise server-generated display strings (`dateText`, `timeText`, notification text, emails, error messages for user-facing validation). Store content in a single language per teacher unless the teacher supplies translations [ASSUMPTION]. Use UTF-8 everywhere. Arabic digits and RTL are handled by the client.
**Security**: BCrypt/Argon2 for passwords, JWT verification, CORS locked down, HTTPS only in production (the client logs HTTP bodies only when the base URL starts with `http://`), tenant isolation on every query (always filter by the token's teacherId), IDOR checks (a student can only see their own attempts, payments, chats), input size limits, security headers, secrets from env or a vault, never in code or logs, dependency scanning. Lock refresh tokens to a hash in DB. Brute-force protection on login and OTP.
**Rate limiting** (Redis, per IP and per user): login 5/min per email+IP, register 5/hour per IP, forgot-password 3/hour per email, OTP verify 5 attempts, AI 20/min, chat 30/min, general API 120/min. Return 429 with `Retry-After`.
**Logging and observability**: structured JSON logs with a request id (`X-Request-Id`). Never log passwords, tokens, OTPs or payment details. Mask emails in logs. Actuator health, readiness, Prometheus metrics. Audit log for payments, role and status changes.
**Idempotency**: `Idempotency-Key` header on checkout creation [ASSUMPTION]. Payment verification and webhooks idempotent.
**Caching/ETag**: optional for courses and branding.
**Pagination**: as in section 3.
**Soft delete**: user deletion sets `status=DELETED`, anonymises PII after 30 days.
**Admin/teacher endpoints** [ASSUMPTION]: approve teacher (`POST /api/v1/admin/teachers/{id}/approve`), manage branding (`/api/v1/admin/teachers/{teacherId}/branding` exists), CRUD for courses, units, lessons, live lessons, exams, plans, files, with role checks `TEACHER` (own platform) and `ADMIN` (all).

### 14. Deployment, environment and DevOps

- Dockerfile (multi-stage, non-root), `docker-compose.yml` with app, Postgres, Redis, MinIO. Health check `/actuator/health`. CI pipeline: build, test, lint, image build.
- Run locally on port **8080** (the app's debug base URL is `http://10.0.2.2:8080`). Declare servers in OpenAPI: `http://localhost:8080` and `http://10.0.2.2:8080`. Production base URL `https://api.jana.app`.
- Env vars: `SERVER_PORT`, `SPRING_PROFILES_ACTIVE`, `DB_URL`, `DB_USER`, `DB_PASSWORD`, `REDIS_URL`, `JWT_SECRET` (or key pair paths), `JWT_ACCESS_TTL_MIN=15`, `JWT_REFRESH_TTL_DAYS=30`, `OTP_TTL_MIN=10`, `S3_ENDPOINT`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `PUBLIC_FILES_BASE_URL`, `PAYMENT_GATEWAY`, `PAYMENT_API_KEY`, `PAYMENT_HMAC_SECRET`, `PAYMENT_CALLBACK_URL`, `LLM_BASE_URL`, `LLM_API_KEY`, `LLM_MODEL`, `FCM_CREDENTIALS_JSON`, `SMTP_HOST`, `SMTP_USER`, `SMTP_PASSWORD`, `MAIL_FROM`, `CORS_ALLOWED_ORIGINS`. Provide `.env.example` without real secrets.
- Flyway migrations from an empty DB, plus seed data (dev profile only): one approved teacher with code `QSBT`, branding, 3 courses (Advanced Mathematics EGP 450, Modern Physics EGP 400, Organic Chemistry EGP 350), 2 units with 3 lessons each, live lessons, a live plan `live_monthly` (EGP 200 per 30 days), one exam with 5 questions, one student.
- Email provider for OTP (SMTP) with Arabic and English templates.

### 15. Testing and documentation

- Unit tests for services (auth, payments, exam scoring, progress). Integration tests with Testcontainers for every endpoint above. Contract tests asserting the exact JSON field names listed here, so the Android client keeps working. Security tests: tenant isolation, IDOR, 401/403, rate limits.
- Required automated checks: wrong password returns **401** (not 500); two logins in the same second succeed; refresh rotation; reuse of an old refresh token returns 401; register with a short password returns `400 VALIDATION_ERROR` with message starting `password:`; unknown teacher returns 404 `Teacher not found`; branding without config returns 404 containing `not configured`; unapproved teacher returns 400 containing `not approved`; exam scoring matches the formula; payment verify is idempotent and grants the subscription once.
- OpenAPI served at `/v3/api-docs` and Swagger UI at `/swagger-ui/index.html`, with bearer auth scheme documented, every error response documented, and examples taken from this prompt.
- README with setup, env vars, how to run, how to point the Android app (`-Pjana.baseUrl=...`), and a Postman collection or `.http` file.

### 16. Acceptance criteria

1. Every [EVIDENCE] endpoint returns exactly the JSON field names given here. The Android app, with its mocks replaced by real calls, works without DTO changes.
2. Register, login, refresh, logout, forgot/reset password and branding work end to end, including all listed error cases and codes.
3. A student can browse courses, see locked and unlocked state and prices, pay with CARD, WALLET or FAWRY, verify, and then see the course unlocked and the lessons' Zoom details.
4. Live lessons lists (`upcoming`, `next`, `previous`), files and exams return correctly computed `status`, `minsUntilStart` and localized `dateText`/`timeText`.
5. Exams are scored on the server and results are never leaked before submit.
6. Profile read/update, avatar upload, notification settings, progress, saved platforms and subscriptions endpoints work with the validation rules above.
7. Teacher chat sends and receives messages, with push and read receipts.
8. AI chat answers in Arabic or English, persists history and enforces rate limits.
9. Tenant isolation: a student on teacher A can never read teacher B's data.
10. `docker compose up` starts a working system on port 8080 with seed data. All tests pass. OpenAPI is complete.

### 17. Gaps and assumptions to confirm (state your choice in the README)

1. **[Gap]** Teacher code length: the login validator requires exactly 4 characters (or a UUID), but Saved Platforms mock codes are `MATH101`, `PHYS202`, `CHEM303`. Decision: issue 4-character codes and accept 4 to 12 alphanumerics.
2. **[Gap]** OTP flow: the client does not send the OTP to any endpoint on the OTP screen, and `ResetPasswordRoute` carries only `contact`. The real API needs `email + otp + newPassword`. The client must pass the OTP forward. A `verify-reset-otp` endpoint is added as an option.
3. **[Gap]** The forgot-password UI says "email or phone". The backend accepts only email.
4. **[Gap]** Who owns the multi-account model: one user row per teacher platform (default here) or one global user with enrollments.
5. **[Gap]** Whether live lessons require the live plan subscription, or are free to all students of that teacher.
6. **[Gap]** Paths for lessons, exams, feedback, notifications, AI, devices and payments history are not in the app. They were designed from the UI and are marked [ASSUMPTION].
7. **[Gap]** The exam client scores locally and holds correct answers. The backend will score instead, so the client needs a small update.
8. **[Gap]** The course "Subscribe" flow only supports one-off purchases. Whether a course purchase expires or is lifetime is unknown. Default: lifetime. Plans (live lessons) are 30 days.
9. **[Gap]** Payment provider is not chosen. Paymob is the default suggestion.
10. **[Gap]** `me/subscriptions` returns a single live-lessons plan in the Teacher tab mock but a list in the Subscriptions screen mock. Both are provided (`/me/subscriptions` and `/me/subscriptions/all`).
11. **[Gap]** The Lesson Player's Zoom fields have hard-coded defaults in the client model (`zoomMeetingId = "854-129-9031"`, `zoomPasscode = "JANA2024"`). The backend must always send real values or empty strings.
12. **[Gap]** AI provider, model and quotas are not specified anywhere.
13. **[Gap]** Teacher/admin dashboards and their endpoints do not exist in this app.
14. **[Gap]** Dark mode and language are local-only on the client. Server persistence of `preferred_language` is optional.
15. **[Gap]** Wrong-credential 500 and same-second duplicate login 500 are known bugs in the current backend and must be fixed here.

Deliver: source code, migrations, seed data, tests, Dockerfile and compose, `.env.example`, OpenAPI document, README, and a short list of any deviations from this prompt.

<!-- END PROMPT -->

---

## 3. Evidence (files read)

Paths are relative to `d:\AndroidApps\JANA\JANA`.

| Topic | Source | What it shows |
|---|---|---|
| Base URL and timeouts | `core/network/.../ApiConfig.kt` | Android debug `http://10.0.2.2:8080`, desktop and iOS `http://localhost:8080`, production `https://api.jana.app`. Timeouts 15 s connect, 60 s socket and request. |
| Auth paths | `core/network/.../AuthEndpoints.kt` | `/api/v1/auth/{login,register,refresh,logout,forgot-password,reset-password}`, `/api/v1/branding/{teacherId}`. Public path rules. |
| Token refresh | `core/network/.../JanaHttpClient.kt`, `RefreshTokenDtos.kt` | Bearer plugin, refresh once on 401, logout on refresh HTTP error, keep session on network error. |
| Auth DTOs | `feature/auth/.../data/remote/dto/AuthDtos.kt`, `BrandingDto.kt`, `ApiErrorDto.kt` | Exact field names for login, register, refresh, `AuthResponse`, `UserSummary`, `BrandingDto`, error body `{code,message,timestamp}`. |
| Error mapping | `feature/auth/.../data/mapper/AuthErrorMapper.kt` | Status code and message meanings: 404 teacher not found, 400 "not approved", 409 or EXISTS, 5xx server, "not configured" branding, field-prefixed validation messages. |
| Login with teacher code | `AuthRepositoryImpl.kt`, `AuthInputValidator.kt` | `teacherCode` on login, `teacherId` on register, 4-character code or UUID, min password 8. |
| Backend contract and bugs | `.agents/tasks/auth_api_task.md` | Swagger summary, `UserSummary` enums, verify-email and resend-verification, `students/me`, observed 500 on wrong credentials, 500 on duplicate login in one second. |
| Planned endpoint list | `.agents/tasks/*.md` and TODOs in repositories | `/api/v1/courses`, `/{id}`, `/{id}/units`, `/{id}/checkout`, `/payments/{id}/verify`, `/live-lessons/*`, `/conversations*`, `/me/profile`, `/me/progress`, `/me/subscriptions`, `/me/platform`, `/me/branding`, `/me/notification-settings`, `/subscriptions/plans`, `/subscriptions/{planId}/checkout`, `/me/avatar`, `/enrollment/teachers`. |
| Live lessons | `feature/home/.../tabs/live/data/remote/dto/*`, `LiveLessonRepositoryImpl.kt`, `LiveLessonApi.kt` | DTO fields and mock data. The API class returns empty lists and the repository serves mocks. |
| Courses | `tabs/courses/domain/model/*`, `CourseRepositoryImpl.kt`, `MockCourseData.kt`, `CourseCatalogStore.kt` | `Course`, `CourseUnit`, `CourseLesson`, `Money`. Locked and subscribed logic, null price rule. |
| Payments | `Payment.kt`, `CoursePaymentRepositoryImpl.kt`, `TeacherSubscriptionRepositoryImpl.kt` | `PaymentMethod` CARD/WALLET/FAWRY, `CheckoutSession`, `PaymentVerification`, subscription granted only after verification, 30-day plan. |
| Exams | `ExamModels.kt`, `ExamViewModel.kt` | Mock exam, local scoring, pass at 70 percent, timer, attempt history. |
| Lesson player | `LessonPlayerViewModel.kt` | Zoom link, completion toggle, notes, last position (all local mock). |
| Teacher tab | `tabs/teacher/**` | `TeacherProfile`, `ChatMessage`, `TeacherSubscription`, chat and subscription repositories with TODO paths. |
| Profile | `tabs/profile/**` (models, validators, repos, ViewModels) | `StudentProfile`, validation rules, notification preferences, saved platforms, subscriptions, progress, feedback and notifications (mocks). |
| AI chat | `tabs/janaai/AiChatContract.kt`, `AiChatViewModel.kt` | `AiMessage` fields, quick replies and actions, mock reply after 1.2 s, mic and history marked "coming soon". No network call or provider. |
| Forgot, OTP, reset | `feature/auth/.../forgotpassword`, `otp`, `resetpassword` | Mock only, 4-digit OTP, 30 s resend, passwords compared locally, contact passed between routes. |
| Session storage | `core/session/**`, `core/datastore/AppPreferences.kt`, `UserEntity.kt` | Encrypted per-account session `teacherId:userId`, last teacher id, notification flags, language, dark mode. Room `users` table exists (not backend). |
| Localization | `core/designsystem/.../composeResources/values{,-ar}/strings.xml` | 568 keys in English and Arabic. `AppLanguage` en/ar with RTL. |
| Navigation | `core/navigation/.../Routes.kt` | Screen inventory: auth, forgot, OTP, reset, home tabs (live lessons, teacher chat, JANA AI, courses, profile), lesson detail, course detail, player, file preview, exams, feedback, notifications, subscriptions, payment history, settings, saved platforms, syllabus, progress. |
| Project README | `README.md` | Generic KMP template text. No backend documentation. |

## 4. Conclusions and recommendations

1. The backend contract is real for auth and branding only. The rest is inferred from mock shapes and TODO comments. The prompt marks inferred parts as [ASSUMPTION].
2. Fix first on the existing backend: return 401 for wrong credentials, and make refresh tokens unique so same-second logins succeed.
3. Client follow-ups after the backend exists (not done here): pass the OTP to the reset screen, move exam scoring to the server, replace each mock repository with Ktor calls, and align the saved-platform code length with the 4-character rule.
4. Decide up front on the multi-account model (one user per platform versus a global user with enrollments), because tokens, the `teacherId` claim and the saved-platforms switch depend on it.
5. Confirm the payment gateway and the AI provider before implementation. Both sit behind interfaces in the prompt so the choice does not block other work.
