# k6 Performance Measurement Guide

## Overview

This document describes the k6 load testing suite for the Hospital Management
backend auth system, how to run each test, what metrics are measured, and how
to interpret results.

---

## Prerequisites

- **k6** installed (`brew install k6` on macOS, or see https://k6.io/docs/get-started/installation/)
- Backend running on `localhost:8080` (or set `BASE_URL` env var)
- **Backend must run with `spring.profiles.active=dev`** — the `setupAccount()` flow
  uses `GET /otp-test` to retrieve OTPs, which is gated behind `@Profile({"dev","test"})`.
  Without this profile, `setupAccount()` will throw.
- **Disposable test database** — every VU iteration creates a real Account row.
  Run against a separate test database (Testcontainers, a dedicated schema, or a
  throwaway Supabase project), NOT your personal dev DB. There is no automatic
  cleanup; leftover accounts accumulate after each run.

```bash
# Start backend with dev profile
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Quick install check
k6 version
```

---

## Test Suite

| # | File | Purpose | VUs | Duration |
|---|------|---------|-----|----------|
| 1 | `auth-load-test.js` | Baseline load — normal expected traffic | 20 | 2 min |
| 2 | `auth-stress-test.js` | Scalability — find breaking point | 10→200 | 3 min |
| 3 | `auth-spike-test.js` | Spike/burst traffic recovery | 5→100→5 | 1.5 min |
| 4 | `auth-error-test.js` | Error handling under concurrent load | 10 | 1.5 min |
| — | `helpers.js` | Shared utilities, metrics, setup helpers | — | — |

---

## Running Tests

### Quick Run (stdout only)
```bash
cd tests/load/
k6 run auth-load-test.js
k6 run auth-stress-test.js
k6 run auth-spike-test.js
k6 run auth-error-test.js
```

### With JSON Output (for analysis)
```bash
mkdir -p results/

k6 run --out json=results/auth-load.json auth-load-test.js
k6 run --out json=results/auth-stress.json auth-stress-test.js
k6 run --out json=results/auth-spike.json auth-spike-test.js
k6 run --out json=results/auth-error.json auth-error-test.js
```

### With Custom BASE_URL
```bash
BASE_URL=http://your-server:8080/api/auth k6 run auth-load-test.js
```

### With InfluxDB (Grafana dashboards)
```bash
K6_OUT=influxdb=http://localhost:8086/k6 k6 run auth-load-test.js
```

---

## Metrics Measured

### Built-in k6 Metrics

| Metric | Description |
|--------|-------------|
| `http_req_duration` | Total request latency (DNS + connect + TLS + server processing) |
| `http_req_failed` | Rate of HTTP errors (non-2xx responses) |
| `http_reqs` | Total number of HTTP requests |
| `http_req_waiting` | Time waiting for server response (TTFB-like) |
| `iterations` | Number of complete VU iterations |

Each test summary prints the following latency percentiles:

| Percentile | Meaning |
|------------|---------|
| **p50** (median) | Half of requests finish faster than this |
| **p90** | 90% of requests finish faster than this |
| **p95** | 95% of requests finish faster than this |
| **p99** | 99% of requests finish faster than this (long tail) |

### Custom Metrics

| Metric | Type | Description |
|--------|------|-------------|
| `login_duration` | Trend | Time spent on `/login-password` requests |
| `logout_duration` | Trend | Time spent on `/logout` requests |
| `token_check_duration` | Trend | Time spent on `/check-token` requests |
| `login_success` | Counter | Successful login count |
| `login_fail` | Counter | Failed login count |
| `logout_success` | Counter | Successful logout count |
| `check_token_success` | Counter | Successful token checks |
| `check_info_success` | Counter | Successful info checks |
| `error_rate` | Rate | Overall error rate across all checks |

---

## Thresholds (Pass/Fail Criteria)

Each test defines thresholds. If any threshold fails, k6 exits with non-zero.

### Load Test
- **p95 response time < 500ms** — 95% of requests complete within 500ms
- **p99 response time < 1000ms** — 99% of requests complete within 1s
- **Error rate < 5%** — fewer than 1 in 20 requests fail
- **Login p95 < 400ms** — login endpoint is fast

### Stress Test
- **p95 < 2000ms** — under extreme load, p95 stays under 2s
- **p99 < 5000ms** — under extreme load, p99 stays under 5s
- **Error rate < 10%** — even under stress, 90%+ succeed

### Spike Test
- **p95 < 1500ms** — recovers quickly after burst
- **Error rate < 10%** — spike doesn't cause cascading failures

---

## BCrypt Cost Factor and Login Latency Floor

`BCryptPasswordEncoder()` with Spring Security defaults uses cost factor 10,
which takes ~50-100ms per hash on modern hardware. This is by design — BCrypt
is intentionally slow to resist brute-force attacks.

**Impact on thresholds:**
- Login latency has a **hard floor** equal to one BCrypt hash time (~50-100ms)
- The "Login p95 < 400ms" threshold must account for this: if your BCrypt cost
  is 10, the theoretical minimum p95 is ~100ms; if you bump to cost 12, the
  floor rises to ~300-400ms.
- Other endpoints (check-token, check-info, logout) don't hash passwords and
  have a much lower latency floor.

**To check your current cost factor:**
```java
// In your PasswordEncoder bean:
new BCryptPasswordEncoder()        // default cost = 10
new BCryptPasswordEncoder(12)      // cost = 12 → ~4x slower
```

If you increase the cost factor for security, the `login_duration` p95 threshold
must move with it — a higher floor is not a performance regression.

---

## JVM / Infrastructure Metrics (Recommended)

k6 tells you *that* latency degraded; it can't tell you *why*. To diagnose
root causes, correlate k6 output with server-side metrics during the same
window:

| Metric | What it reveals | Tool |
|--------|----------------|------|
| GC pause time | Long GC pauses cause latency spikes | Spring Actuator + Micrometer |
| Heap usage | Memory pressure → frequent GC | Prometheus + Grafana |
| HikariCP active/idle | Connection pool exhaustion | `spring.datasource.hikari.*` metrics |
| Thread pool saturation | Tomcat thread starvation | `server.tomcat.threads.*` |
| CPU utilization | Infrastructure bottleneck | OS-level or container metrics |

**Setup:** Spring Boot Actuator + Micrometer exporting to Prometheus, with
Grafana dashboards overlaying JVM metrics on the same timeline as k6 results.
This lets you see, for example, "p95 spiked at minute 2:15 because a Full GC
paused the JVM for 800ms at minute 2:14."

---

## Spike Test Recovery Time Measurement

The "Recovery time: 5-10s" in the expected results table is a target, not a
measured value. To actually measure recovery time, you would need to:

1. Track when the spike phase ends (VUs drop back to baseline)
2. Compute the time until `http_req_duration` p95 returns to the pre-spike
   baseline level (e.g., < 500ms)
3. Report this duration as a custom metric

This is not currently implemented in the spike test. The current test reports
latency and error rate, but doesn't compute "time to return to baseline."
Adding this would require a threshold check that monitors p95 across the
recovery stage — a meaningful improvement for future iterations.

---

## How to Interpret Results

### Good Signs
- p50 ≈ p95 (consistent latency, no outliers)
- Error rate stays flat as VUs increase
- Login/logout durations remain stable across load levels

### Warning Signs
- p95 >> p50 (long tail — some requests are much slower)
- Error rate climbing with VUs (system is saturating)
- Login duration increasing with VUs (DB connection pool exhaustion)

### Critical Signs
- Error rate > 10% at any load level
- p99 > 5000ms (users are waiting 5+ seconds)
- HTTP 500 errors (server crashes, not just overload)
- Connection timeouts (server is completely overloaded)

---

## Architecture Notes

### Test Account Setup
Each test creates a unique account via the API (requires `spring.profiles.active=dev,test`):
1. `POST /check-account-exist` → creates TemporaryUser + OTP
2. `GET /otp-test` → retrieves the OTP (**dev/test only** — `@Profile`-gated)
3. `POST /register` → creates the Account

Account creation happens in `setup()` (once per VU), not in the default
function — so a 200-VU stress test creates 200 accounts, not 200 × iterations.

### Test Flow
Each VU iteration follows a typical user session:
```
login → check-token → check-info → logout
```

### Error Test Coverage
The error test fires both valid AND invalid requests concurrently, with k6
`check()` assertions verifying the **expected** status code for each scenario:

| Scenario | Expected Status | How It's Checked |
|----------|-----------------|------------------|
| Valid login (correct credentials) | 200 | `assertStatus(res, 200)` |
| Wrong password | 401 | `check(res, { 'wrong-pw → 401': r.status === 401 })` |
| Missing phone field | 4xx (400 or 401) | `check(res, { 'missing-phone → 4xx': r.status >= 400 && r.status < 500 })` |
| Invalid JWT token | 401 | `check(res, { 'bad-token → 401': r.status === 401 })` |
| Malformed JSON body | 400 | `check(res, { 'bad-json → 400': r.status === 400 })` |
| Non-existent endpoint | 404 | `check(res, { 'not-found → 404': r.status === 404 })` |

This means a 500 Internal Server Error where a 401 was expected will show up
as a failed check in the k6 report — not just silently counted.

---

## Results Files

After running with `--out json`, results are saved to:

| File | Contents |
|------|----------|
| `results/auth-load.json` | Raw metrics from load test |
| `results/auth-load-summary.json` | Formatted summary |
| `results/auth-stress.json` | Raw metrics from stress test |
| `results/auth-stress-summary.json` | Formatted summary |
| `results/auth-spike.json` | Raw metrics from spike test |
| `results/auth-spike-summary.json` | Formatted summary |
| `results/auth-error.json` | Raw metrics from error test |
| `results/auth-error-summary.json` | Formatted summary |

---

## Expected Results (Estimates)

Based on Spring Boot 4.1.0 + PostgreSQL on typical hardware:

### Load Test (20 VUs)
| Metric | Expected |
|--------|----------|
| Avg latency | 50-150ms |
| p50 latency | 40-120ms |
| p90 latency | 100-300ms |
| p95 latency | 150-400ms |
| p99 latency | 300-800ms |
| Login avg | 80-200ms |
| Error rate | <1% |

### Stress Test (100+ VUs)
| Metric | Expected |
|--------|----------|
| Avg latency | 200-500ms |
| p50 latency | 150-400ms |
| p90 latency | 400-1000ms |
| p95 latency | 500-1500ms |
| p99 latency | 1000-3000ms |
| Error rate | <5% at 100 VUs |
| Breaking point | ~150-200 VUs |

### Spike Test (5→100 VUs)
| Metric | Expected |
|--------|----------|
| Spike p50 | 300-800ms |
| Spike p90 | 400-1200ms |
| Spike p95 | 500-1500ms |
| Recovery time | 5-10s |
| Error rate during spike | <10% |

### Error Test (10 VUs)
| Metric | Expected |
|--------|----------|
| Wrong password → 401 | 100% |
| Invalid token → 401 | 100% |
| Bad JSON → 400 | 100% |
| Valid login → 200 | 100% |

---

## Recommendations

1. **Run against a disposable test database** — tests create real rows, no cleanup
2. **Start backend with `spring.profiles.active=dev`** — required for `otp-test` endpoint
3. **Run load test first** to establish baseline
4. **Run stress test** to find breaking point
5. **Run spike test** if expecting burst traffic (app launches, notifications)
6. **Run error test** to verify error handling is robust
7. **Correlate with JVM metrics** (Actuator + Prometheus) to diagnose *why* latency degrades
8. **Compare results** across runs to detect regressions
9. **Use `--out json`** to save results for trend analysis over time
10. **Document your BCrypt cost factor** — login latency floor depends on it
