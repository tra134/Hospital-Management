# Session 4: k6 Load Test Improvements

---

### Issue 16 — auth-error-test.js lacked proper check() assertions

**Symptom:** The error test tracked status codes via counters but only 2 of 6
scenarios used k6 `check()` assertions.

**Fix:** Added named `check()` assertions to every scenario and renamed counters
for clarity.

**Files changed:** `k6/auth-error-test.js`

---

### Issue 17 — All test summaries missing p90, iterations, vus_max, http_reqs

**Symptom:** Summaries were inconsistent — some had p90, some didn't.

**Fix:** Standardized all 4 test summaries to print the same metrics. Extracted
helper lambdas to reduce duplication.

**Files changed:** `k6/auth-load-test.js`, `k6/auth-stress-test.js`,
`k6/auth-spike-test.js`, `k6/auth-error-test.js`

---

### Issue 18 — measurement.md outdated after k6 changes

**Fix:** Updated docs to add p90, document error scenario assertions, and add
p50/p90 rows to expected result tables.

**Files changed:** `k6/measurement.md`
