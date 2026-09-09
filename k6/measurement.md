# k6 Performance Measurement Guide

## Overview

This document describes the k6 load testing suite for the Hospital Management
backend auth system, how to run each test, what metrics are measured, and how
to interpret results.

---

## Prerequisites

- **k6** installed (`brew install k6` on macOS, or see https://k6.io/docs/get-started/installation/)
- Backend running on `localhost:8080` (or set `BASE_URL` env var)
- PostgreSQL running and accessible

```bash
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
cd k6/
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
Each test creates a unique account via the API:
1. `POST /check-account-exist` → creates TemporaryUser + OTP
2. `GET /otp-test` → retrieves the OTP
3. `POST /register` → creates the Account

This ensures tests work against a fresh database without pre-seeding.

### Test Flow
Each VU iteration follows a typical user session:
```
login → check-token → check-info → logout
```

### Error Test Coverage
The error test fires both valid AND invalid requests concurrently:
- Valid login (correct credentials)
- Wrong password (expect 401)
- Missing phone field (expect 400)
- Invalid JWT token (expect 401)
- Malformed JSON body (expect 400)
- Non-existent endpoint (expect 404)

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
| p95 latency | 150-400ms |
| p99 latency | 300-800ms |
| Login avg | 80-200ms |
| Error rate | <1% |

### Stress Test (100+ VUs)
| Metric | Expected |
|--------|----------|
| Avg latency | 200-500ms |
| p95 latency | 500-1500ms |
| Error rate | <5% at 100 VUs |
| Breaking point | ~150-200 VUs |

### Spike Test (5→100 VUs)
| Metric | Expected |
|--------|----------|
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

1. **Run load test first** to establish baseline
2. **Run stress test** to find breaking point
3. **Run spike test** if expecting burst traffic (app launches, notifications)
4. **Run error test** to verify error handling is robust
5. **Compare results** across runs to detect regressions
6. **Use `--out json`** to save results for trend analysis over time
