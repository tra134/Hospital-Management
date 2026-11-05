# Session 3: CI/CD DataSource Configuration Failure

---

### Issue 14 — `application.yml` excluded from git by `.gitignore`

**Symptom:** CI/CD GitHub Actions failure during `spring-boot:run`:
```
Failed to configure a DataSource: 'url' attribute is not specified
```

**Root cause:** `.gitignore` line 89 had a blanket rule excluding
`backend/src/main/resources/` — including `application.yml` and Flyway migrations.
CI checked out code with zero config.

**Fix:** Changed `.gitignore` to targeted exclusions for only sensitive files:
```gitignore
# Before (BROKEN):
backend/src/main/resources/

# After (FIXED):
backend/src/main/resources/firebase-service-account.json
backend/src/main/resources/application-prod.yml
```

**Files changed:** `.gitignore`, `backend/src/main/resources/*` (newly tracked)

---

### Issue 15 — Test assumes pre-existing account; fails on fresh CI database

**Symptom:** Test Group 2 fails in CI because no accounts exist in fresh DB.

**Root cause:** The test script assumed a specific account (`0987654321`) already
existed. In CI, PostgreSQL starts with a fresh empty database.

**Fix:** Added a SEED section at the top of the test script that creates the
required account if it doesn't exist, using the `otp-test` debug endpoint.

**Files changed:** `test/unit_test/test_auth_api.sh`
