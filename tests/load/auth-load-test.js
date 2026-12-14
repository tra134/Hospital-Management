// =============================================================================
// auth-load-test.js — Baseline Load Test
//
// Purpose: Establish baseline performance metrics for the auth system under
//          normal expected traffic. Tests login, logout, check-token, check-info.
//
// Scenario: 20 VUs × 30s ramp-up → steady 20 VUs for 60s → 30s ramp-down
// Endpoint: POST /login-password, GET /logout, GET /check-token, GET /check-info
//
// Run:  k6 run --out json=results/auth-load.json tests/load/auth-load-test.js
// =============================================================================

import { sleep, group, check } from 'k6';
import http from 'k6/http';
import {
  loginWithPassword, logout, checkToken, checkInfo,
  extractToken, assertStatus,
  loginSuccess, loginFail, logoutSuccess,
  checkTokenSuccess, checkInfoSuccess,
  loginDuration, logoutDuration, tokenCheckDuration,
  setupAccount,
} from './helpers.js';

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
        { duration: '30s', target: 20 },   // ramp up
        { duration: '60s', target: 20 },   // steady state
        { duration: '30s', target: 0 },    // ramp down
      ],
    },
  },
  thresholds: {
    'http_req_duration{scenario:main}': ['p(95)<500', 'p(99)<1000'],
    'http_req_failed{scenario:main}':   ['rate<0.05'],
    'error_rate{scenario:main}':        ['rate<0.05'],
    'login_duration{scenario:main}':    ['p(95)<400'],
    'logout_duration{scenario:main}':   ['p(95)<300'],
  },
};

// ── Setup: create a load-test account ─────────────────────────────────
let account;

export function setup() {
  account = setupAccount('091');
  return { phone: account.phone, password: account.password };
}

// ── Main Scenario ─────────────────────────────────────────────────────
export default function (data) {
  group('Auth Load Test', () => {
    // ── Login ──
    group('POST /login-password', () => {
      const t0 = Date.now();
      const res = loginWithPassword(data.phone, data.password);
      loginDuration.add(Date.now() - t0);

      if (assertStatus(res, 200, 'login')) {
        loginSuccess.add(1);
      } else {
        loginFail.add(1);
      }
    });

    sleep(1);

    // ── Check Token ──
    group('GET /check-token', () => {
      const token = extractToken(
        loginWithPassword(data.phone, data.password)
      );
      if (!token) return;

      const t0 = Date.now();
      const res = checkToken(token);
      tokenCheckDuration.add(Date.now() - t0);

      assertStatus(res, 200, 'check-token') && checkTokenSuccess.add(1);
    });

    // ── Check Info ──
    group('GET /check-info', () => {
      const token = extractToken(
        loginWithPassword(data.phone, data.password)
      );
      if (!token) return;

      const t0 = Date.now();
      const res = checkInfo(token);

      assertStatus(res, 200, 'check-info') && checkInfoSuccess.add(1);
    });

    sleep(1);

    // ── Logout ──
    group('GET /logout', () => {
      const token = extractToken(
        loginWithPassword(data.phone, data.password)
      );
      if (!token) return;

      const t0 = Date.now();
      const res = logout(token);
      logoutDuration.add(Date.now() - t0);

      assertStatus(res, 200, 'logout') && logoutSuccess.add(1);
    });

    sleep(0.5);
  });
}

// ── Summary ───────────────────────────────────────────────────────────
export function handleSummary(data) {
  return {
    stdout: textSummary(data, { indent: ' ', enableColors: true }),
    'results/auth-load-summary.json': JSON.stringify(data, null, 2),
  };
}

function textSummary(data) {
  const m = data.metrics;
  const p = (name) => (m.http_req_duration?.values?.[name] || 0).toFixed(1);
  const pct = (name) => ((m[name]?.values?.rate || 0) * 100).toFixed(2);
  const c = (name) => m[name]?.values?.count || 0;

  const lines = [
    '',
    '═══════════════════════════════════════════════',
    '  AUTH LOAD TEST — RESULTS',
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
    '  ── Custom Metrics ──',
    `  Login p95:          ${(m.login_duration?.values?.['p(95)'] || 0).toFixed(1)} ms`,
    `  Logout p95:         ${(m.logout_duration?.values?.['p(95)'] || 0).toFixed(1)} ms`,
    `  Token check p95:    ${(m.token_check_duration?.values?.['p(95)'] || 0).toFixed(1)} ms`,
    '',
    `  Login successes:    ${c('login_success')}`,
    `  Login failures:     ${c('login_fail')}`,
    `  Logout successes:   ${c('logout_success')}`,
    `  Check-token OK:     ${c('check_token_success')}`,
    `  Check-info OK:      ${c('check_info_success')}`,
    '',
    '═══════════════════════════════════════════════',
    '',
  ];
  return lines.join('\n');
}
