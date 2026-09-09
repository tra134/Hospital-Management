// =============================================================================
// auth-load-test.js — Baseline Load Test
//
// Purpose: Establish baseline performance metrics for the auth system under
//          normal expected traffic. Tests login, logout, check-token, check-info.
//
// Scenario: 20 VUs × 30s ramp-up → steady 20 VUs for 60s → 30s ramp-down
// Endpoint: POST /login-password, GET /logout, GET /check-token, GET /check-info
//
// Run:  k6 run --out json=results/auth-load.json k6/auth-load-test.js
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
  stages: [
    { duration: '30s', target: 20 },   // ramp up
    { duration: '60s', target: 20 },   // steady state
    { duration: '30s', target: 0 },    // ramp down
  ],
  thresholds: {
    http_req_duration: ['p(95)<500', 'p(99)<1000'],
    http_req_failed:   ['rate<0.05'],
    error_rate:        ['rate<0.05'],
    login_duration:    ['p(95)<400'],
    logout_duration:   ['p(95)<300'],
  },
};

// ── Setup: create a load-test account ─────────────────────────────────
let account;

export function setup() {
  account = setupAccount('910');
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
  const lines = [
    '',
    '═══════════════════════════════════════════════',
    '  AUTH LOAD TEST — RESULTS',
    '═══════════════════════════════════════════════',
    '',
    `  VUs (max):          ${data.state?.vusMaxSet || 'N/A'}`,
    `  Iterations:         ${m.http_reqs?.values?.count || 0}`,
    `  HTTP failures:      ${((m.http_req_failed?.values?.rate || 0) * 100).toFixed(2)}%`,
    '',
    '  ── Latency ──',
    `  Avg response time:  ${(m.http_req_duration?.values?.avg || 0).toFixed(1)} ms`,
    `  p50:                ${(m.http_req_duration?.values?.med || 0).toFixed(1)} ms`,
    `  p95:                ${(m.http_req_duration?.values?.['p(95)'] || 0).toFixed(1)} ms`,
    `  p99:                ${(m.http_req_duration?.values?.['p(99)'] || 0).toFixed(1)} ms`,
    `  Max:                ${(m.http_req_duration?.values?.max || 0).toFixed(1)} ms`,
    '',
    '  ── Custom Metrics ──',
    `  Login avg (p95):    ${(m.login_duration?.values?.['p(95)'] || 0).toFixed(1)} ms`,
    `  Logout avg (p95):   ${(m.logout_duration?.values?.['p(95)'] || 0).toFixed(1)} ms`,
    `  Token check (p95):  ${(m.token_check_duration?.values?.['p(95)'] || 0).toFixed(1)} ms`,
    '',
    `  Login successes:    ${m.login_success?.values?.count || 0}`,
    `  Login failures:     ${m.login_fail?.values?.count || 0}`,
    `  Logout successes:   ${m.logout_success?.values?.count || 0}`,
    `  Check-token OK:     ${m.check_token_success?.values?.count || 0}`,
    `  Check-info OK:      ${m.check_info_success?.values?.count || 0}`,
    '',
    '═══════════════════════════════════════════════',
    '',
  ];
  return lines.join('\n');
}
