# Session 5: Load Test Methodology Fixes

---

### Issue 19 — /otp-test endpoint is a security hole if reachable in production

**Symptom:** k6 test suite calls `GET /otp-test` to retrieve OTPs — an unauthenticated
endpoint. If pointed at staging/prod, it would normalize a debug endpoint.

**Fix:** Extracted `/otp-test` into `DevTestController` with `@Profile({"dev", "test"})`
so it physically doesn't exist in production.

**Files changed:**
- `DevTestController.java` — **new file**
- `AuthController.java` — removed otpTest method
- `tests/load/helpers.js` — added profile requirement docs

---

### Issue 20 — k6 tests create accounts with no cleanup or DB isolation

**Symptom:** Every VU iteration creates a real Account row with no cleanup.

**Fix:** Added explicit documentation about DB isolation requirements to
`tests/load/helpers.js` and `tests/load/measurement.md`.

**Files changed:** `tests/load/helpers.js`, `tests/load/measurement.md`

---

### Issue 21 — BCrypt cost factor sets a hard floor on login latency

**Symptom:** "Login p95 < 400ms" threshold doesn't account for BCrypt's deliberate
slowness (~50-100ms per hash at cost 10).

**Fix:** Added "BCrypt Cost Factor and Login Latency Floor" section to
`tests/load/measurement.md`.

**Files changed:** `tests/load/measurement.md`

---

### Issue 22 — Spike test "recovery time" is not actually measured

**Symptom:** Expected results claim "Recovery time: 5-10s" but the test doesn't
compute this metric.

**Fix:** Documented the gap in `tests/load/measurement.md` with a description of how to
implement it as a future improvement.

**Files changed:** `tests/load/measurement.md`
