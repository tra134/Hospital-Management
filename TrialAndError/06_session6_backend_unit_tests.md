# Session 6: Backend Unit Tests Setup

---

### Issue 23 — Lombok annotation processing silently failing (412 compilation errors)

**Symptom:** `./mvnw compile` returned 412 errors. All Lombok-generated methods
(`getDoctor()`, `getFullName()`, `builder()`, `log`, etc.) could not be found at
compile time, even though `@Getter`, `@Setter`, `@Builder`, `@Slf4j` were present
on entities.

**Root cause:** Lombok 1.18.46 is incompatible with JDK 21.0.12.1 (released
2026-08-18). The annotation processor is detected on the classpath but silently
fails to generate any code. Verified by testing Lombok directly with `javac` —
it works outside Maven. The issue is Maven-specific with this Lombok + JDK
combination.

**Fix:** Upgraded Lombok from 1.18.46 to 1.18.48 and added explicit
`annotationProcessorPaths` in `maven-compiler-plugin`:
```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <configuration>
        <parameters>true</parameters>
        <annotationProcessorPaths>
            <path>
                <groupId>org.projectlombok</groupId>
                <artifactId>lombok</artifactId>
                <version>1.18.48</version>
            </path>
        </annotationProcessorPaths>
    </configuration>
</plugin>
```

**Files changed:** `backend/pom.xml`

---

### Issue 24 — `HelloController.java` contained `RoomController` class

**Symptom:** Compilation error: `class RoomController is public, should be declared
in a file named RoomController.java`

**Root cause:** The file `HelloController.java` contained a `public class
RoomController` instead of `HelloController`. A `RoomController.java` also existed
separately.

**Fix:** The file was already renamed to `RoomController.java` by the time we
investigated — confirmed only `RoomController.java` exists.

**Files changed:** N/A (already fixed)

---

### Issue 25 — `IRoomServices` references missing DTOs

**Symptom:** Compilation errors for `RoomResponse`, `FilteredRoomsResponse`,
`PaginationRoomsResponse`, `RoomStatisticResponse`, `TreatmentRoomDetailsResponse`
— none of these classes exist in the codebase.

**Root cause:** `IRoomServices` interface declares methods using DTOs that haven't
been implemented yet. Pre-existing incomplete feature.

**Fix:** Stripped `IRoomServices` down to only `resetLaboratoryRoom()` (the only
method used by `RoomController`). The full interface can be restored when the Room
feature DTOs are implemented.

**Files changed:** `IRoomServices.java`

---

### Issue 26 — `GlobalExceptionHandler` calls `getErrorCode()` but field is `statusCode`

**Symptom:** Compilation error: `cannot find symbol: method getErrorCode()`

**Root cause:** `StatusCodeException` has a field `statusCode` (Lombok `@Getter`
generates `getStatusCode()`), but `GlobalExceptionHandler` calls `getErrorCode()`.
Field name mismatch.

**Fix:** Changed `ex.getErrorCode()` to `ex.getStatusCode()`.

**Files changed:** `GlobalExceptionHandler.java`

---

### Issue 27 — `@WebMvcTest` fails loading full application context

**Symptom:** `RatingControllerTest` with `@WebMvcTest` fails with:
```
Failed to load ApplicationContext — cannot connect to PostgreSQL, Firebase, etc.
```

**Root cause:** `@WebMvcTest` tries to auto-configure the full Spring context
including JPA, security, mail, etc. The test doesn't have a real database or
Firebase credentials.

**Fix:** Switched from `@WebMvcTest` to standalone `MockMvc` using
`MockMvcBuilders.standaloneSetup()` with `GlobalExceptionHandler` as controller
advice. No Spring context needed — pure Mockito unit test.

**Files changed:** `RatingControllerTest.java`

---

### Issue 28 — Test package mismatch (`com.theduckclone.api` vs `com.Hospital.api`)

**Symptom:** Test classes in `com.theduckclone.api.unit` couldn't resolve imports
from `com.Hospital.api.*` because the main source didn't compile.

**Root cause:** The test package name (`com.theduckclone.api`) doesn't match the
main application package (`com.Hospital.api`). Spring's `@WebMvcTest` scans upward
from the test package to find `@SpringBootConfiguration` and fails.

**Fix:** Created tests in `com.Hospital.api.unit` package instead.

**Files changed:** Moved test files to `com.Hospital.api.unit`

---

### Issue 29 — `spring-boot-starter-test` dependency missing from pom.xml

**Symptom:** JUnit 5, Mockito, AssertJ were not available for testing.

**Root cause:** Only `spring-boot-starter-webmvc-test` was declared. While this
transitively includes some test deps, `spring-boot-starter-test` was needed for
full test support.

**Fix:** Added `spring-boot-starter-test` dependency with `test` scope.

**Files changed:** `backend/pom.xml`

---

### Issue 30 — Test method names sounded like errors

**Symptom:** Display names like "booking not found throws NotFoundException" and
"not rated throws NotFoundException" looked scary in the test report even though
all tests passed.

**Fix:** Renamed to friendlier descriptions:
- "Add rating for non-existing booking should throw"
- "Get rating when patient has not been examined should throw"
- "Get rating when patient has not rated yet should throw"
- "POST /api/rating - null rating value should return 400"
- etc.

**Files changed:** `RatingServiceTest.java`, `RatingControllerTest.java`
