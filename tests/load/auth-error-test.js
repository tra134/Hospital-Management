// =============================================================================
// auth-error-test.js — Error Rate & Edge Case Test
//
// Purpose: Verify that the API returns the *correct* error codes under
//          concurrent load. Each invalid-input scenario is checked with k6
//          `check()` assertions so a wrong status (e.g. 500 instead of 401)
//          is immediately visible in the report.
//
// Scenario: 10 VUs × 60s. Each iteration fires both valid login AND invalid
//          requests (wrong password, missing fields, invalid token, etc.).
//
// Run:  k6 run --out json=results/auth-error.json tests/load/auth-error-test.js
// =============================================================================

import { sleep, group, check } from 'k6';
import http from 'k6/http';
import {
  postJson, getJson, loginWithPassword,
  extractToken, assertStatus,
  setupAccount,
} from './helpers.js';

// ── Counters ──────────────────────────────────────────────────────────
import { Counter, Rate } from 'k6/metrics';
const validLoginOk    = new Counter('valid_login_ok');
const validLoginErr   = new Counter('valid_login_err');
const wrongPwOk       = new Counter('wrong_pw_ok');
const wrongPwBad      = new Counter('wrong_pw_bad');
const noPhoneOk       = new Counter('no_phone_ok');
const noPhoneBad      = new Counter('no_phone_bad');
const badTokenOk      = new Counter('bad_token_ok');
const badTokenBad     = new Counter('bad_token_bad');
const badJsonOk       = new Counter('bad_json_ok');
const badJsonBad      = new Counter('bad_json_bad');
const notFoundOk      = new Counter('not_found_ok');
const notFoundBad     = new Counter('not_found_bad');
const errorRateMetric = new Rate('error_rate');

// ── Options ───────────────────────────────────────────────────────────
export const options = {
  scenarios: {
    // Cold start (JVM, first database connections) is measured here but no threshold applies to it.
    warmup: { executor: 'constant-vus', vus: 5, duration: '15s', exec: 'default' },
    main: {
      executor: 'ramping-vus',
      startTime: '15s',
      startVUs: 0,
      stages: [
        { duration: '15s', target: 10 },
        { duration: '60s', target: 10 },
        { duration: '15s', target: 0 },
      ],
    },
  },
  thresholds: {
    'http_req_duration{scenario:main}': ['p(95)<800'],
  },
};

// ── Setup ─────────────────────────────────────────────────────────────
let account;

export function setup() {
  account = setupAccount('094');
  return { phone: account.phone, password: account.password };
}

// ── Main ──────────────────────────────────────────────────────────────
export default function (data) {
  // ── 1. Valid Login (baseline) ──
  group('Valid Login', () => {
    const res = loginWithPassword(data.phone, data.password);
    const ok = assertStatus(res, 200, 'valid-login');
    if (ok) {
      validLoginOk.add(1);
    } else {
      validLoginErr.add(1);
      errorRateMetric.add(true);
    }
  });

  sleep(0.3);

  // ── 2. Wrong Password → expect 401 ──
  group('Wrong Password', () => {
    const res = loginWithPassword(data.phone, 'WrongPassword!!!', [401]);
    const is401 = check(res, { 'wrong-pw → 401': (r) => r.status === 401 });
    if (is401) {
      wrongPwOk.add(1);
      errorRateMetric.add(false);
    } else {
      wrongPwBad.add(1);
      errorRateMetric.add(true);
    }
  });

  sleep(0.2);

  // ── 3. Missing phone → expect 400 or 401 ──
  group('Missing Phone', () => {
    const res = postJson('/login-password', {
      emailOrPhoneNumber: '',
      passwordOrOTP: 'test',
    }, {}, [400, 401]);
    const isClientErr = check(res, {
      'missing-phone → 4xx': (r) => r.status >= 400 && r.status < 500,
    });
    if (isClientErr) {
      noPhoneOk.add(1);
      errorRateMetric.add(false);
    } else {
      noPhoneBad.add(1);
      errorRateMetric.add(true);
    }
  });

  sleep(0.2);

  // ── 4. Invalid JWT token → expect 401 ──
  group('Invalid Token', () => {
    const res = getJson('/check-token', {
      token: 'invalid.jwt.token.12345',
    }, [401]);
    const is401 = check(res, { 'bad-token → 401': (r) => r.status === 401 });
    if (is401) {
      badTokenOk.add(1);
      errorRateMetric.add(false);
    } else {
      badTokenBad.add(1);
      errorRateMetric.add(true);
    }
  });

  sleep(0.2);

  // ── 5. Malformed JSON body → expect 400 ──
  group('Malformed JSON', () => {
    const res = http.post(
      `${__ENV.BASE_URL || 'http://localhost:8080/api/auth'}/login-password`,
      '{bad json',
      {
        headers: { 'Content-Type': 'application/json' },
        tags: { name: '/login-password-malformed' },
        responseCallback: http.expectedStatuses(400),
      }
    );
    const is400 = check(res, { 'bad-json → 400': (r) => r.status === 400 });
    if (is400) {
      badJsonOk.add(1);
      errorRateMetric.add(false);
    } else {
      badJsonBad.add(1);
      errorRateMetric.add(true);
    }
  });

  sleep(0.2);

  // ── 6. Non-existent endpoint → expect 401 (no valid token) or 404 (MVC) ──
  group('Not Found', () => {
    const res = getJson('/nonexistent-endpoint', {}, [401, 404]);
    const isClientErr = check(res, {
      'not-found → 4xx': (r) => r.status >= 400 && r.status < 500,
    });
    if (isClientErr) {
      notFoundOk.add(1);
      errorRateMetric.add(false);
    } else {
      notFoundBad.add(1);
      errorRateMetric.add(true);
    }
  });

  sleep(0.5);
}

// ── Summary ───────────────────────────────────────────────────────────
export function handleSummary(data) {
  return {
    stdout: textSummary(data),
    'results/auth-error-summary.json': JSON.stringify(data, null, 2),
  };
}

function textSummary(data) {
  const m = data.metrics;
  const p = (name) => (m.http_req_duration?.values?.[name] || 0).toFixed(1);
  const c = (name) => m[name]?.values?.count || 0;
  const pct = (name) => ((m[name]?.values?.rate || 0) * 100).toFixed(2);

  const lines = [
    '',
    '═══════════════════════════════════════════════',
    '  AUTH ERROR TEST — RESULTS',
    '═══════════════════════════════════════════════',
    '',
    `  VUs (max):          ${data.state?.vusMaxSet || 'N/A'}`,
    `  Iterations:         ${m.iterations?.values?.count || 0}`,
    `  HTTP requests:      ${c('http_reqs')}`,
    `  HTTP failures:      ${pct('http_req_failed')}%`,
    '',
    '  ── Latency (http_req_duration) ──',
    `  Avg:                ${p('avg')} ms`,
    `  p50:                ${p('med')} ms`,
    `  p90:                ${p('p(90)')} ms`,
    `  p95:                ${p('p(95)')} ms`,
    `  p99:                ${p('p(99)')} ms`,
    `  Max:                ${p('max')} ms`,
    '',
    '  ── Error Breakdown (expected vs actual) ──',
    `  Valid login → 200:  ${c('valid_login_ok')} ok / ${c('valid_login_err')} bad`,
    `  Wrong pw → 401:     ${c('wrong_pw_ok')} ok / ${c('wrong_pw_bad')} bad`,
    `  Missing phone → 4xx: ${c('no_phone_ok')} ok / ${c('no_phone_bad')} bad`,
    `  Bad token → 401:    ${c('bad_token_ok')} ok / ${c('bad_token_bad')} bad`,
    `  Bad JSON → 400:     ${c('bad_json_ok')} ok / ${c('bad_json_bad')} bad`,
    `  Not found → 404:    ${c('not_found_ok')} ok / ${c('not_found_bad')} bad`,
    `  Error rate:         ${pct('error_rate')}%`,
    '',
    '═══════════════════════════════════════════════',
    '',
  ];
  return lines.join('\n');
}
