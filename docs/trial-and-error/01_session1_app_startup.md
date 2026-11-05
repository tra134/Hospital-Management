# Session 1: Getting the App to Start

---

### Issue 1 — `application.yml` structure was broken

**Symptom:** App failed to start with missing datasource/JPA config errors.

**Root cause:** `spring.datasource`, `spring.jpa`, and `spring.flyway` blocks were
defined at the YAML root level instead of nested under the `spring:` key.

**Fix:** Moved all `datasource`, `jpa`, and `flyway` blocks under the `spring:` root
key. Hardcoded values for local dev since env vars are not loaded from `.env` by
Spring Boot natively.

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
