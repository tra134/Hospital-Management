# Session 2: Getting the API Tests to Pass

---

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

**Fix:** Changed `authenticate()` to bypass the `AuthenticationManager` entirely.
Since credentials are already verified by `loginWithPassword()` or `loginWithOtp()`
before `authenticate()` is called, there's no need to re-verify. Instead:
1. Load `CustomUserDetails` via `userDetailsService.loadUserByUsername()`
2. Create `UsernamePasswordAuthenticationToken` directly with the user details
3. Set it in `SecurityContextHolder`

**Files changed:** `AuthController.java`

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

**Fix:** Updated test to use `GET /api/auth/logout`.

---

### Issue 11 — `update-profile` is multipart POST, not JSON PUT

**Symptom:** `PUT /api/auth/update-info` returned 500: `No static resource api/auth/update-info`.

**Root cause:** There is no `/update-info` endpoint. The correct endpoint is
`POST /api/auth/update-profile` with `multipart/form-data`.

**Fix:** Updated test to use:
```bash
curl -X POST /api/auth/update-profile -F "fullName=Updated Name"
```

---

### Issue 12 — Business logic errors return 500 instead of 400

**Symptom:** `POST /api/auth/register` with invalid OTP returns HTTP 500 instead of 400.

**Root cause:** `GlobalExceptionHandler` only had a catch-all `@ExceptionHandler(Exception.class)`
that returned 500 for everything.

**Fix:** Added 3 specific exception handlers to `GlobalExceptionHandler.java`:
- `@ExceptionHandler(BadRequestException.class)` → HTTP 400
- `@ExceptionHandler(NotFoundException.class)` → HTTP 404
- `@ExceptionHandler(AccessDeniedException.class)` → HTTP 403

**Files changed:** `GlobalExceptionHandler.java`

---

### Issue 13 — `remote-logout-all` does not invalidate tokens (Not a Bug)

**Root cause:** This is correct behavior. `remote-logout-all` is designed to log out
*other* devices, not the calling device. The caller's own Device row is preserved.

**To properly test:** Login from Device A and Device B, call remote-logout-all from
Device A, then verify Device B's token is invalidated while Device A's stays valid.
