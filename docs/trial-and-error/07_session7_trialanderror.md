# Trial & Error Log — Hospital Management Backend

This document records all issues encountered while getting the backend to compile,
start, and pass API tests, along with the fixes applied.

---

## Session 1: Getting the App to Start

### Issue 1 — `application.yml` structure was broken

**Symptom:** App failed to start with missing datasource/JPA config errors.

**Root cause:** `spring.datasource`, `spring.jpa`, and `spring.flyway` blocks were
defined at the YAML root level instead of nested under the `spring:` key.

**Fix:** Moved all `datasource`, `jpa`, and `flyway` blocks under the `spring:` root
key. Hardcoded values for local dev (Supabase DB, JWT secret, mail, Cloudinary,
MS Graph) since env vars are not loaded from `.env` by Spring Boot natively.

**Files changed:** `backend/src/main/resources/application.yml`

---

### Issue 2 — Missing `.env` / environment variables

**Symptom:** `JWT_SECRET` and other secrets were empty or placeholder values.

**Root cause:** `.env` file had placeholder values from initial setup. `spring-dotenv`
library is incompatible with Spring Boot 4.1.0 so env vars aren't auto-loaded.

**Fix:**
- Generated a real 512-bit `JWT_SECRET` via `openssl rand -base64 64`
- Hardcoded all secrets directly in `application.yml` for local dev
- Created `backend/.env` and root `.env` with actual values as reference

**Files changed:** `backend/src/main/resources/application.yml`, `backend/.env`, `.env`

---

### Issue 3 — Firebase crashes on startup (no credentials)

**Symptom:**
```
java.lang.IllegalArgumentException: Must provide the path to a valid JSON service account file
```

**Root cause:** `FirebaseConfig` eagerly initializes `FirebaseApp` on every startup.
Without valid Firebase credentials, the app crashes before it can start.

**Fix:**
- Added `@ConditionalOnProperty(name = "firebase.enabled", havingValue = "true")` to
  `FirebaseConfig` so it only activates when Firebase is enabled
- Created `FirebaseFallbackConfig` that provides a dummy `FirebaseMessaging` bean
  when Firebase is disabled (`firebase.enabled=false` or missing)
- Added `firebase.enabled=false` and `firebase.credentials.path=` to `application.yml`

**Files changed:**
- `FirebaseConfig.java` — added `@ConditionalOnProperty`
- `FirebaseFallbackConfig.java` — **new file**, provides dummy bean
- `application.yml` — added `firebase.enabled: false`

---

### Issue 4 — `JavaMailSender` bean missing

**Symptom:**
```
NoSuchBeanDefinitionException: No qualifying bean of type 'JavaMailSender'
```

**Root cause:** `MSGraphServicesImpl` injects `JavaMailSender` via constructor, but
no mail server is configured locally.

**Fix:** Hardcoded mail properties (`spring.mail.host=smtp.gmail.com`, port 587, etc.)
in `application.yml`. App starts; actual sending would fail at runtime without
real credentials, but the bean is created.

**Files changed:** `application.yml`

---

### Issue 5 — Cloudinary URL missing

**Symptom:**
```
IllegalArgumentException: Must provide cloudinary url
```

**Root cause:** `CloudinaryServicesImpl` reads `cloudinary.url` from env at startup
and throws if null.

**Fix:** Added `cloudinary.url=https://dummy.cloudinary.com` to `application.yml`.

**Files changed:** `application.yml`

---

### Issue 6 — `findPatientProfilesByInfo` missing `@Query` annotation

**Symptom:** Compilation error in `PatientProfileRepository`.

**Root cause:** Method `findPatientProfilesByInfo` was defined with Spring Data
naming conventions but referenced `?1` positional parameters, which require a
`@Query` annotation. The `@Query` was missing — pre-existing bug.

**Fix:** Commented out the broken method. It's not called by any controller.

**Files changed:** `PatientProfileRepository.java`

---

## Session 2: Getting the API Tests to Pass

### Issue 7 — `check-account-exist` returns 403 Forbidden

**Symptom:** `POST /api/auth/check-account-exist` returned HTTP 403 with empty body.

**Root cause:** The `checkAccountExistAndSendOtp` method calls
`firebaseServices.sendNotification()`. With the dummy `FirebaseMessaging` bean
(returning `null`), this throws `NullPointerException`. The empty
`GlobalExceptionHandler` couldn't catch it, so Spring Security's default handler
returned 403.

**Fix:**
- Filled in `GlobalExceptionHandler` with a catch-all `@ExceptionHandler(Exception.class)`
  that returns proper JSON error responses
- Made `FirebaseServicesImpl` conditional (`@ConditionalOnProperty(firebase.enabled=true)`)
- Created `NoOpFirebaseServicesImpl` that logs a warning and does nothing when
  Firebase is disabled

**Files changed:**
- `GlobalExceptionHandler.java` — was empty, added exception handler
- `FirebaseServicesImpl.java` — added `@ConditionalOnProperty`
- `NoOpFirebaseServicesImpl.java` — **new file**, no-op implementation

---

### Issue 8 — `authenticate()` uses `secretPassword` instead of actual password

**Symptom:** Register returns `{"message":"Login success"}` but login-password
returns `{"message":"Login failed"}` (401).

**Root cause:** The private `authenticate(LoginRequest)` method creates a
`UsernamePasswordAuthenticationToken` using `secretPassword` (a config value:
`super-secret-key-for-testing`) as the password. But the DB stores BCrypt hashes
of the user's actual password. `DaoAuthenticationProvider` calls
`passwordEncoder.matches("super-secret-key-for-testing", bcryptHashOfUserPassword)`
which never matches.

This is a pre-existing design issue — the original code assumed all accounts
store a hash of the shared secret, but `register()` stores the hash of the
user's chosen password instead.

**Fix:** Changed `authenticate()` to bypass the `AuthenticationManager` entirely.
Since credentials are already verified by `loginWithPassword()` or `loginWithOtp()`
before `authenticate()` is called, there's no need to re-verify. Instead:
1. Load `CustomUserDetails` via `userDetailsService.loadUserByUsername()`
2. Create `UsernamePasswordAuthenticationToken` directly with the user details
3. Set it in `SecurityContextHolder`

This works for both password login and OTP login flows.

**Files changed:** `AuthController.java`
- Added `CustomUserDetailsService` to constructor injection
- Rewrote `authenticate()` method

---

### Issue 9 — `forget-password` expects `phoneNumber` but test sent `emailOrPhoneNumber`

**Symptom:** `POST /api/auth/forget-password` returned 500: `Cannot invoke
"String.contains(java.lang.CharSequence)" because "emailOrPhone" is null`.

**Root cause:** The request body field is `phoneNumber` (per `ForgetPasswordRequest`
record), but the test sent `emailOrPhoneNumber`. No actual code bug — wrong test input.

**Fix:** Updated test to use correct field name: `{"phoneNumber":"0987654321"}`.

---

### Issue 10 — `logout` is GET, not POST

**Symptom:** `POST /api/auth/logout` returned 405: `Request method 'POST' is not supported`.

**Root cause:** `logout` endpoint is annotated `@GetMapping`, not `@PostMapping`.
This is unusual (logout should ideally be POST/DELETE), but it's the existing design.

**Fix:** Updated test to use `GET /api/auth/logout`.

---

### Issue 11 — `update-profile` is multipart POST, not JSON PUT

**Symptom:** `PUT /api/auth/update-info` returned 500: `No static resource
api/auth/update-info`.

**Root cause:** There is no `/update-info` endpoint. The correct endpoint is
`POST /api/auth/update-profile` with `multipart/form-data` (`@RequestParam`), not
JSON body. It accepts `fullName` and optional `avatar` (MultipartFile).

**Fix:** Updated test to use:
```bash
curl -X POST /api/auth/update-profile -F "fullName=Updated Name"
```

---

## Fixed Issues (Session 2)

### Issue 12 — Business logic errors return 500 instead of 400 ✅ FIXED

**Symptom:** `POST /api/auth/register` with invalid OTP returns HTTP 500 instead of 400.
`POST /api/auth/change-password` with wrong old password returns 500 instead of 400.

**Root cause:** Service methods throw custom exceptions (`BadRequestException`,
`NotFoundException`, `AccessDeniedException`) for business logic errors. The
`GlobalExceptionHandler` only had a catch-all `@ExceptionHandler(Exception.class)`
that returned 500 for everything.

**Fix:** Added 3 specific exception handlers to `GlobalExceptionHandler.java`:

```java
// Pseudocode / structure of the fix:
//
// 1. @ExceptionHandler(BadRequestException.class) → HTTP 400
//    - Returns message from ex.getMessage()
//    - Includes ex.getErrorCode() in response data (app-level codes like 10001-10004)
//    - Used by: register (bad OTP), change-password (wrong pw, mismatch, same pw, invalid format)
//
// 2. @ExceptionHandler(NotFoundException.class) → HTTP 404
//    - Returns message from ex.getMessage()
//    - Used by: getAccountById, deleteAccount, restoreAccount, sendOTPForgetPassword
//
// 3. @ExceptionHandler(AccessDeniedException.class) → HTTP 403
//    - Returns message from ex.getMessage()
//    - Used by: findAccountByToken (invalid JWT)
//
// 4. @ExceptionHandler(Exception.class) → HTTP 500 (catch-all, unchanged)
//    - Still catches unexpected errors as last resort
```

**After fix:**
- `POST /api/auth/register` with bad OTP → 400 + `"OTP is not correct"`
- `POST /api/auth/change-password` with wrong old pw → 400 + `"Current password is not correct"` + `errorCode: 10002`
- `POST /api/auth/change-password` with mismatch → 400 + `"New password and confirm password are not equal"`

---

### Issue 13 — `remote-logout-all` does not invalidate tokens ✅ NOT A BUG (By Design)

**Symptom:** After calling `GET /api/auth/remote-logout-all`, the calling device's token
is still valid and `check-token` returns 200.

**Root cause (after investigation):** This is **correct behavior**. Here's how it works:

```
JwtAuthenticationFilter.doFilterInternal()
  → jwtTokenProvider.validateToken(jwt)         // verifies signature + expiry
  → deviceId = jwtTokenProvider.getTokenIdFromJwt(jwt)
  → deviceServices.checkAuthorizationDevice(deviceId)
      → deviceRepository.findByJwtTokenId(deviceId)  // looks up Device row
      → returns false if Device row doesn't exist     // token rejected

remoteLogoutAll(account, callerTokenId)
  → finds all Device rows for this account EXCEPT caller's
  → hard-deletes those Device rows
  → caller's own Device row is PRESERVED (so their token stays valid)
```

**The test was wrong.** `remote-logout-all` is designed to log out *other* devices,
not the calling device. Our test used the same token to call remote-logout-all and
then to check — of course it was still valid.

**To properly test this, you would need:**
1. Login from Device A → tokenA
2. Login from Device B → tokenB
3. Call remote-logout-all from Device A
4. Check tokenB → should return 401 (Device B's row was deleted)
5. Check tokenA → should return 200 (Device A's row preserved)

---

## Endpoint Reference Table

| # | Endpoint | Method | Auth | Request Body | Notes |
|---|----------|--------|------|-------------|-------|
| 1 | `/api/auth/check-account-exist` | POST | No | `emailOrPhoneNumber` | Returns `true`/`false` |
| 2 | `/api/auth/send-otp` | POST | No | `emailOrPhoneNumber` | Sends OTP via Firebase |
| 3 | `/api/auth/register` | POST | No | `phoneNumber, fullName, password, otp` | Returns JWT |
| 4 | `/api/auth/login-password` | POST | No | `emailOrPhoneNumber, passwordOrOTP` | Returns JWT |
| 5 | `/api/auth/login-otp` | POST | No | `emailOrPhoneNumber, passwordOrOTP` | Returns JWT |
| 6 | `/api/auth/forget-password` | POST | No | `phoneNumber` | Sends reset OTP |
| 7 | `/api/auth/forget-password/verify-change-password` | POST | No | `otp, phoneNumber, newPassword, confirmNewPassword` | Resets password |
| 8 | `/api/auth/otp-test` | GET | No | Query: `phone` | **Debug only** — retrieves OTP from DB |
| 9 | `/api/auth/check-token` | GET | Yes | Header: `Authorization` | Returns token info |
| 10 | `/api/auth/check-info` | GET | Yes | Header: `Authorization` | Returns role, fullName |
| 11 | `/api/auth/change-password` | POST | Yes | `oldPassword, newPassword, confirmNewPassword` | |
| 12 | `/api/auth/update-profile` | POST | Yes | Multipart: `fullName, avatar?` | Returns updated info |
| 13 | `/api/auth/update-device-info` | POST | Yes | `deviceId, platform, appVersion` | |
| 14 | `/api/auth/devices` | GET | Yes | Header: `Authorization` | Lists devices |
| 15 | `/api/auth/logout` | GET | Yes | Header: `Authorization` | Invalidates token |
| 16 | `/api/auth/remote-logout` | POST | Yes | `logOutTokenId` | Logs out specific device |
| 17 | `/api/auth/remote-logout-all` | GET | Yes | Header: `Authorization` | Logs out all devices |

---

## Files Modified (Summary)

| File | Change |
|------|--------|
| `application.yml` | Fixed YAML structure, hardcoded dev configs |
| `.env`, `backend/.env` | Generated real JWT_SECRET, added missing vars |
| `FirebaseConfig.java` | Added `@ConditionalOnProperty` |
| `FirebaseFallbackConfig.java` | **New** — dummy FirebaseMessaging bean |
| `FirebaseServicesImpl.java` | Added `@ConditionalOnProperty` |
| `NoOpFirebaseServicesImpl.java` | **New** — no-op Firebase service |
| `GlobalExceptionHandler.java` | Was empty → added BadRequest/NotFound/AccessDenied handlers |
| `AuthController.java` | Fixed `authenticate()`, added `otp-test` endpoint |
| `SecurityConfig.java` | Added `/api/auth/otp-test` to public endpoints |
| `PatientProfileRepository.java` | Commented out broken `findPatientProfilesByInfo` |

---

## Test Results (2026-09-09 — After Issue 12 Fix)

```
=== TEST GROUP 1: Public Endpoints ===
  PASS  1.1  check-account-exist (non-existent) (HTTP 200)
  PASS  1.2  otp-test endpoint (HTTP 200)
  PASS  1.3  check-account-exist (existing account) (HTTP 200)
  PASS  1.4  login with wrong password (401) (HTTP 401)

=== TEST GROUP 2: Registration Flow ===
  PASS  2.1  register (bad OTP, expect 400) (HTTP 400)  [FIXED: was 500]
  PASS  2.2  forget-password (existing account) (HTTP 200)
  PASS  2.3  reset password to known value (HTTP 200)
  PASS  2.4  login-password (HTTP 200)

=== TEST GROUP 3: Check Token & Info ===
  PASS  3.1  check-token (valid) (HTTP 200)
  PASS  3.1  token valid=true
  PASS  3.2  check-token (invalid token) (HTTP 401)
  PASS  3.3  check-token (no auth) (HTTP 403)
  PASS  3.4  check-info (HTTP 200)
  PASS  3.4  fullName present

=== TEST GROUP 4: Password Management ===
  PASS  4.1  change-password (HTTP 200)
  PASS  4.2  login with new password (HTTP 200)
  PASS  4.3  change-password (wrong old pw) (HTTP 400)  [FIXED: was 500]
  PASS  4.4  change-password (mismatch) (HTTP 400)  [FIXED: was 500]

=== TEST GROUP 5: Profile & Device Management ===
  PASS  5.1  update-profile (HTTP 200)
  PASS  5.1  name updated
  PASS  5.2  check-info (after update) (HTTP 200)
  PASS  5.2  fullName=Test User Final
  PASS  5.3  get devices (HTTP 200)
  PASS  5.3  devices array
  PASS  5.4  update-device-info (HTTP 200)

=== TEST GROUP 6: Login with OTP ===
  PASS  6.1  send-otp for login (HTTP 200)
  PASS  6.2  login-otp (HTTP 200)

=== TEST GROUP 7: Logout & Token Invalidation ===
  PASS  7.1  logout (HTTP 200)
  PASS  7.2  check-token after logout (401) (HTTP 401)
  PASS  7.3  remote-logout-all (HTTP 200)
  PASS  7.4  caller token after remote-logout-all (HTTP 200) [By design: only invalidates OTHER devices]

PASSED: 31/31
```

**All issues resolved.** No remaining known issues with expected vs actual behavior.

---

## Session 3: CI/CD DataSource Configuration Failure

### Issue 14 — `application.yml` excluded from git by `.gitignore` ✅ FIXED

**Symptom:** CI/CD GitHub Actions failure during `spring-boot:run`:
```
Failed to configure a DataSource: 'url' attribute is not specified and no embedded datasource could be configured.
Reason: Failed to determine a suitable driver class
```

**Root cause:** `.gitignore` line 89 had a blanket rule:
```
backend/src/main/resources/
```
This excluded the **entire** `backend/src/main/resources/` directory from git, including:
- `application.yml` (contains `spring.datasource.url`)
- All Flyway migration SQL files
- `application-dev.yml`, `application-prod.yml`

When CI checked out the code, `backend/src/main/resources/` did not exist. Spring Boot
started with zero configuration, so `spring.datasource.url` was never set, and the
auto-configured DataSource failed.

**Why it worked locally:** The files exist on disk locally even though they're not
tracked by git. Local development was fine because the untracked `application.yml`
was present on the filesystem.

**Fix:** Changed `.gitignore` line 89 from a blanket exclusion to targeted exclusions
for only the sensitive files:
```gitignore
# Before (BROKEN):
backend/src/main/resources/

# After (FIXED):
# Only exclude sensitive files, NOT application.yml or migrations
backend/src/main/resources/firebase-service-account.json
backend/src/main/resources/application-prod.yml
```

Also staged the newly trackable files:
- `backend/src/main/resources/application.yml`
- `backend/src/main/resources/application-dev.yml`
- `backend/src/main/resources/db/migration/V1__init_schema.sql`
- `backend/src/main/resources/db/migration/V2__add_version_columns.sql`
- `backend/src/main/resources/db/migration/V3__add_idempotency_key_table.sql`

**Files changed:** `.gitignore`, `backend/src/main/resources/*` (newly tracked)

---

### Issue 15 — Test assumes pre-existing account; fails on fresh CI database ✅ FIXED

**Symptom:** Test Group 2 (Registration Flow) fails in CI:
```
FAIL 2.2 forget-password (existing account) - expected=200 got=404
  Body: {"success":false,"message":"Account not found: 0987654321",...}
FAIL 2.3 reset password to known value - expected=200 got=400
FAIL 2.4 login-password - expected=200 got=401
FATAL: No token obtained. Aborting.
```

**Root cause:** The test script assumed a specific account (`0987654321`) already existed
in the database from a previous manual run. In CI, the PostgreSQL service starts with
a fresh empty database — no accounts exist. When test 2.2 calls `forget-password`
for `0987654321`, the backend returns 404 because the account doesn't exist.

**Fix:** Added a SEED section at the top of the test script that:
1. Calls `POST /api/auth/check-account-exist` to check if the account exists
2. If the account is missing (`data: false`), the endpoint already creates a
   `TemporaryUser` with an OTP (even with Firebase disabled, the OTP is stored in DB)
3. Retrieves the OTP via `GET /api/auth/otp-test?phone=0987654321`
4. Registers the account via `POST /api/auth/register` with the retrieved OTP

Also fixed the cleanup section to work in CI (no Docker) by falling back to `psql`
directly when `docker exec hospital-db` is unavailable.

**Files changed:** `test/unit_test/test_auth_api.sh`

---

## Session 4: k6 Load Test Improvements

### Issue 16 — auth-error-test.js lacked proper check() assertions ✅ FIXED

**Symptom:** The error test tracked correct/incorrect status codes via counters,
but only 2 of 6 scenarios used k6 `check()` assertions. A 500 Internal Server
Error where a 401 was expected would be silently counted without failing the test
or showing up in the report.

**Root cause:** `Missing Phone`, `Malformed JSON`, and `Not Found` scenarios only
used manual if/else with counters — no `check()` calls. k6 `check()` assertions
are the standard way to verify expected behavior and they show pass/fail in the
report.

**Fix:** Added named `check()` assertions to every scenario:

| Scenario | Check |
|----------|-------|
| Wrong password | `wrong-pw → 401` |
| Missing phone | `missing-phone → 4xx` |
| Bad token | `bad-token → 401` |
| Malformed JSON | `bad-json → 400` |
| Not found | `not-found → 404` |

Renamed counters for clarity (`wrongPwErr401` → `wrongPwOk`, etc.) so the
summary shows `ok / bad` pairs per scenario.

**Files changed:** `tests/load/auth-error-test.js`

---

### Issue 17 — All test summaries missing p90, iterations, vus_max, http_reqs ✅ FIXED

**Symptom:** The user needed specific metrics to evaluate API quality:
`http_req_duration` (p50, p90, p95, p99), `http_req_failed`, `http_reqs`,
`iterations`, and `vus`. Summaries were inconsistent — some had p90, some
didn't; `iterations` and `vus_max` were missing from most.

**Root cause:** Summaries were written incrementally without a standard template.
`p90` was never included. `iterations` and `vus` were only shown in the load
test.

**Fix:** Standardized all 4 test summaries to print:

```
  VUs (max):          ...
  Iterations:         ...
  HTTP requests:      ...
  HTTP failures:      ...%

  ── Latency (http_req_duration) ──
  Avg:                ... ms
  p50:                ... ms
  p90:                ... ms
  p95:                ... ms
  p99:                ... ms
  Max:                ... ms
```

Extracted helper lambdas (`p()`, `c()`, `pct()`) to reduce duplication.

**Files changed:**
- `tests/load/auth-load-test.js`
- `tests/load/auth-stress-test.js`
- `tests/load/auth-spike-test.js`
- `tests/load/auth-error-test.js`

---

### Issue 18 — measurement.md outdated after k6 changes ✅ FIXED

**Symptom:** `measurement.md` didn't document p90, didn't describe the
check-based error assertions, and expected result tables were missing p50/p90.

**Fix:** Updated docs to:
- Add p90 to the percentile explanation table
- Document each error scenario's expected status code and how it's checked
- Add p50/p90 rows to expected result tables for load, stress, and spike tests

**Files changed:** `tests/load/measurement.md`

---

## Session 5: Load Test Methodology Fixes

### Issue 19 — /otp-test endpoint is a security hole if reachable in production ✅ FIXED

**Symptom:** The k6 test suite's `setupAccount()` flow calls `GET /otp-test`
to retrieve OTPs in plaintext — an unauthenticated endpoint that returns real
user OTPs. If the test suite is ever pointed at staging/prod, it would rely on
and normalize a debug endpoint that shouldn't exist outside local dev.

**Root cause:** `/otp-test` was implemented directly in `AuthController` as a
permanent endpoint with no profile gating. It was in `PUBLIC_ENDPOINTS` in
`SecurityConfig`, making it accessible without authentication.

**Fix:**
- Extracted `/otp-test` from `AuthController` into a new `DevTestController`
- Annotated `DevTestController` with `@Profile({"dev", "test"})` so the endpoint
  physically does not exist when running with `spring.profiles.active=prod`
- Kept `/api/auth/otp-test` in `PUBLIC_ENDPOINTS` (harmless in prod since the
  endpoint doesn't exist; needed in dev/test for k6 tests)
- Updated k6 `helpers.js` with clear documentation that tests require the dev
  profile, and added a descriptive error message if `otp-test` returns non-200

**Files changed:**
- `backend/src/main/java/com/Hospital/api/controller/DevTestController.java` — **new file**
- `backend/src/main/java/com/Hospital/api/controller/AuthController.java` — removed otpTest method
- `tests/load/helpers.js` — added profile requirement docs + better error message

---

### Issue 20 — k6 tests create accounts with no cleanup or DB isolation ✅ FIXED (docs)

**Symptom:** Every VU iteration in setup() creates a real Account row. A 200-VU
stress test running for 3 minutes creates hundreds of permanent rows with no
described cleanup step. Running against a personal dev DB pollutes the same
database used for feature development.

**Root cause:** No documentation about test database requirements. The
`setupAccount()` function was documented as "creates a fresh account" without
mentioning that the rows persist.

**Fix:** Added explicit documentation to:
- `tests/load/helpers.js` — header comment explaining DB isolation requirement
- `tests/load/measurement.md` — prerequisites section requires disposable test database
- `tests/load/measurement.md` — test account setup section notes rows are not cleaned up

**Not yet implemented:** Automated cleanup (e.g., DELETE WHERE phone LIKE
'LoadTest%') or Testcontainers-based test DB. This is a recommendation for
future work.

**Files changed:** `tests/load/helpers.js`, `tests/load/measurement.md`

---

### Issue 21 — BCrypt cost factor sets a hard floor on login latency ✅ DOCUMENTED

**Symptom:** The "Login p95 < 400ms" threshold is a generic guess that doesn't
account for BCrypt's deliberate slowness. `BCryptPasswordEncoder()` with default
cost 10 takes ~50-100ms per hash — that's the minimum latency for any login
request, regardless of system performance.

**Root cause:** Thresholds were written without considering the cryptographic
cost floor. If someone later increases BCrypt cost for security (e.g., cost 12
→ ~300-400ms per hash), the threshold would fail and look like a performance
regression.

**Fix:** Added a "BCrypt Cost Factor and Login Latency Floor" section to
`measurement.md` explaining:
- How cost factor maps to latency floor
- Why login has a higher floor than other endpoints
- That thresholds must move with cost factor changes

**Files changed:** `tests/load/measurement.md`

---

### Issue 22 — Spike test "recovery time" is not actually measured ✅ DOCUMENTED

**Symptom:** The expected results table claims "Recovery time: 5-10s" but the
test doesn't compute this metric. It's an eyeballed expectation, not a measured
value.

**Root cause:** No threshold or custom metric tracks "time to return to baseline
after spike." The test reports latency and error rate but doesn't compute the
recovery duration.

**Fix:** Documented the gap in `measurement.md` with a description of how to
implement it (track when p95 drops back to pre-spike baseline after VUs decrease).
Marked as a future improvement.

**Files changed:** `tests/load/measurement.md`
