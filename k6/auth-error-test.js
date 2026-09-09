// =============================================================================
// auth-error-test.js — Error Rate & Edge Case Test
//
// Purpose: Measure error rates under concurrent load with a mix of valid and
//          invalid requests. Tests that the system handles bad input gracefully
//          under pressure without crashing or returning 500s.
//
// Scenario: 10 VUs × 60s. Each iteration fires both valid login AND invalid
//          requests (wrong password, missing fields, invalid token).
//
// Run:  k6 run --out json=results/auth-error.json k6/auth-error-test.js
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
const wrongPwErr401   = new Counter('wrong_pw_401');
const wrongPwErr500   = new Counter('wrong_pw_500');
const noPhoneErr400   = new Counter('no_phone_400');
const noPhoneErr500   = new Counter('no_phone_500');
const badTokenErr401  = new Counter('bad_token_401');
const badTokenErr500  = new Counter('bad_token_500');
const badJsonErr      = new Counter('bad_json_err');
const notFoundErr404  = new Counter('not_found_404');
const errorRateMetric = new Rate('error_rate');

// ── Options ───────────────────────────────────────────────────────────
export const options = {
  stages: [
    { duration: '15s', target: 10 },
    { duration: '60s', target: 10 },
    { duration: '15s', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<800'],
  },
};

// ── Setup ─────────────────────────────────────────────────────────────
let account;

export function setup() {
  account = setupAccount('940');
  return { phone: account.phone, password: account.password };
}

// ── Main ──────────────────────────────────────────────────────────────
export default function (data) {
  // ── 1. Valid Login (baseline) ──
  group('Valid Login', () => {
    const res = loginWithPassword(data.phone, data.password);
    if (assertStatus(res, 200, 'valid-login')) {
      validLoginOk.add(1);
    } else {
      validLoginErr.add(1);
      errorRateMetric.add(true);
    }
  });

  sleep(0.3);

  // ── 2. Wrong Password → expect 401 ──
  group('Wrong Password', () => {
    const res = loginWithPassword(data.phone, 'WrongPassword!!!');
    if (res.status === 401) {
      wrongPwErr401.add(1);
      errorRateMetric.add(false);
    } else {
      wrongPwErr500.add(1);
      errorRateMetric.add(true);
    }
    check(res, { 'wrong-pw returns 401': (r) => r.status === 401 });
  });

  sleep(0.2);

  // ── 3. Missing phone → expect 400 ──
  group('Missing Phone', () => {
    const res = postJson('/login-password', {
      emailOrPhoneNumber: '',
      passwordOrOTP: 'test',
    });
    if (res.status === 400 || res.status === 401) {
      noPhoneErr400.add(1);
      errorRateMetric.add(false);
    } else {
      noPhoneErr500.add(1);
      errorRateMetric.add(true);
    }
  });

  sleep(0.2);

  // ── 4. Invalid JWT token → expect 401 ──
  group('Invalid Token', () => {
    const res = getJson('/check-token', {
      token: 'invalid.jwt.token.12345',
    });
    if (res.status === 401) {
      badTokenErr401.add(1);
      errorRateMetric.add(false);
    } else {
      badTokenErr500.add(1);
      errorRateMetric.add(true);
    }
    check(res, { 'bad-token returns 401': (r) => r.status === 401 });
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
      }
    );
    if (res.status >= 400 && res.status < 500) {
      badJsonErr.add(1);
      errorRateMetric.add(false);
    } else {
      errorRateMetric.add(true);
    }
  });

  sleep(0.2);

  // ── 6. Non-existent endpoint → expect 404 ──
  group('Not Found', () => {
    const res = getJson('/nonexistent-endpoint');
    if (res.status === 404 || res.status === 403) {
      notFoundErr404.add(1);
      errorRateMetric.add(false);
    } else {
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
  const lines = [
    '',
    '═══════════════════════════════════════════════',
    '  AUTH ERROR TEST — RESULTS',
    '═══════════════════════════════════════════════',
    '',
    `  Iterations:         ${m.http_reqs?.values?.count || 0}`,
    `  HTTP failures:      ${((m.http_req_failed?.values?.rate || 0) * 100).toFixed(2)}%`,
    '',
    '  ── Latency ──',
    `  Avg:                ${(m.http_req_duration?.values?.avg || 0).toFixed(1)} ms`,
    `  p95:                ${(m.http_req_duration?.values?.['p(95)'] || 0).toFixed(1)} ms`,
    `  Max:                ${(m.http_req_duration?.values?.max || 0).toFixed(1)} ms`,
    '',
    '  ── Error Breakdown ──',
    `  Valid login OK:     ${m.valid_login_ok?.values?.count || 0}`,
    `  Valid login ERR:    ${m.valid_login_err?.values?.count || 0}`,
    `  Wrong pw → 401:     ${m.wrong_pw_401?.values?.count || 0}`,
    `  Wrong pw → 500:     ${m.wrong_pw_500?.values?.count || 0} (unexpected)`,
    `  No phone → 400:     ${m.no_phone_400?.values?.count || 0}`,
    `  No phone → 500:     ${m.no_phone_500?.values?.count || 0} (unexpected)`,
    `  Bad token → 401:    ${m.bad_token_401?.values?.count || 0}`,
    `  Bad token → 500:    ${m.bad_token_500?.values?.count || 0} (unexpected)`,
    `  Bad JSON → 4xx:     ${m.bad_json_err?.values?.count || 0}`,
    `  Not found → 404:    ${m.not_found_404?.values?.count || 0}`,
    `  Error rate:         ${((m.error_rate?.values?.rate || 0) * 100).toFixed(2)}%`,
    '',
    '═══════════════════════════════════════════════',
    '',
  ];
  return lines.join('\n');
}
