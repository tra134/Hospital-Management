# Session 7: CI/CD & Compilation Fixes

---

### Issue 31 — PostgreSQL service removed from CI, Supabase unreachable from GitHub runners

**Symptom:** `java.net.ConnectException: Connection refused` then `java.net.SocketException: Network is unreachable` when Spring Boot starts in CI.

**Root cause:** Removed the PostgreSQL service container from CI to use Supabase instead. GitHub Actions runners cannot reach Supabase hosts (free-tier projects may also be paused). Without a local PostgreSQL service AND without Supabase access, there's no database for the app.

**Fix:** Re-added the PostgreSQL service container to the CI workflow. The unit tests (Mockito-based) don't need a DB. The integration tests (shell-based API tests) need the app running, which needs a DB. CI uses its own ephemeral PostgreSQL. Supabase GitHub secrets were created but kept for potential future use.

**Files changed:** `.github/workflows/ci.yml`

---

### Issue 32 — `MessageRepository` missing `Conversation` parameter in derived query (IChatServices bean not found)

**Symptom:** `Parameter 0 of constructor in ChatController required a bean of type 'IChatServices' that could not be found.`

**Root cause:** `MessageRepository.findMessagesByConversationAndSequenceNumberGreaterThanOrderBySequenceNumber()` was missing the `Conversation` parameter. Spring Data JPA parses `ByConversationAndSequenceNumberGreaterThan` and expects a `Conversation` argument first. The method only had `(int sequenceNumber, Pageable pageable)`. This caused the repository proxy to fail to create, cascading: `MessageRepository` fails → `ChatServicesImpl` fails → no `IChatServices` bean → `ChatController` reports "could not be found".

**Fix:** Added `Conversation conversation` as the first parameter to the repository method, and updated the call site in `ChatServicesImpl` to pass the `conversation` object.

**Files changed:** `MessageRepository.java`, `ChatServicesImpl.java`

---

### Issue 33 — `RoomServicesImpl` syntax error (extra parenthesis)

**Symptom:** `';' expected` at lines 101-102 of `RoomServicesImpl.java`

**Root cause:** Extra closing parenthesis in ternary expression:
```java
// Broken:
MedicalService medicalService = isLabRoom && request.medicalServiceId()) != null
// Fixed:
MedicalService medicalService = isLabRoom && request.medicalServiceId() != null
```

**Fix:** Removed the extra `)`.

**Files changed:** `RoomServicesImpl.java`

---

### Issue 34 — `INurseServices` interface missing

**Symptom:** `cannot find symbol: class INurseServices` in `RoomServicesImpl`

**Root cause:** `RoomServicesImpl` imports and depends on `INurseServices`, but the interface was never created. Pre-existing incomplete feature.

**Fix:** Created empty stub interface `INurseServices` with no methods. `RoomServicesImpl` was then rewritten with all methods throwing `UnsupportedOperationException("TODO: implement")` since it had too many broken DTO references to compile as-is.

**Files changed:** Created `INurseServices.java`, rewrote `RoomServicesImpl.java`

---

### Issue 35 — `IDoctorServices` references 4 missing DTOs

**Symptom:** `cannot find symbol: class BookingStatisticsResponse`, `FilteredActiveDoctorsResponse`, `PatientStatisticsResponse`, `RatingStatisticsResponse`

**Root cause:** `IDoctorServices` declares methods using DTOs that don't exist yet. Pre-existing incomplete feature.

**Fix:** Commented out the 3 methods that reference missing DTOs (`getPaginationActiveDoctorsDepartment`, `getPatientStatistics`, `getReviews`) and marked them `// TODO: uncomment when DTOs are created`. Removed unused imports (`javax.print.Doc`, `Rating`, `Date`).

**Files changed:** `IDoctorServices.java`

---

### Issue 36 — `IRoomServices` repeatedly reverts from git staging

**Symptom:** After writing `IRoomServices.java` to a stub, `./mvnw compile` would fail because the file reverted to its full version with all missing DTO references.

**Root cause:** The file was staged (`git add`) in a prior commit with the full version. `AM` status in `git status` means the index has the full version while the working tree had the stub. Maven reads the working tree, but `git stash pop` or other operations could restore the index version.

**Fix:** Rewrote `IRoomServices.java` to the full interface (with all DTO imports that now exist as files) and also rewrote `RoomServicesImpl.java` with `UnsupportedOperationException` stubs for all methods. This way the interface matches what controllers expect, and the implementation compiles but doesn't do anything yet.

**Files changed:** `IRoomServices.java`, `RoomServicesImpl.java`
