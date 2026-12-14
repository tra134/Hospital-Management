// =============================================================================
// auth-spike-test.js — Spike / Burst Traffic Test
//
// Purpose: Simulate sudden traffic bursts (e.g., app launch notification,
//          viral marketing push) and measure how quickly the system recovers.
//
// Scenario: Normal 5 VUs → spike to 100 VUs for 10s → back to 5 VUs →
//          repeat spike → recovery.
//
// Run:  k6 run --out json=results/auth-spike.json tests/load/auth-spike-test.js
// =============================================================================

import { sleep, group } from 'k6';
import http from 'k6/http';
import {
  loginWithPassword, logout, checkToken, checkInfo,
  extractToken, assertStatus,
  loginSuccess, loginFail,
  loginDuration, logoutDuration, checkInfoDuration,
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
        { duration: '15s', target: 5 },    // warm up
        { duration: '5s',  target: 100 },  // SPIKE #1
        { duration: '15s', target: 5 },    // recovery
        { duration: '5s',  target: 100 },  // SPIKE #2
        { duration: '20s', target: 5 },    // recovery
        { duration: '15s', target: 0 },    // cool down
      ],
    },
  },
  thresholds: {
    'http_req_duration{scenario:main}': ['p(95)<1500'],
    'http_req_failed{scenario:main}':   ['rate<0.10'],
  },
};

// ── Setup ─────────────────────────────────────────────────────────────
let account;

export function setup() {
  account = setupAccount('093');
  return { phone: account.phone, password: account.password };
}

// ── Main ──────────────────────────────────────────────────────────────
export default function (data) {
  group('Auth Spike Test', () => {
    // Login
    const t0 = Date.now();
    const loginRes = loginWithPassword(data.phone, data.password);
    loginDuration.add(Date.now() - t0);

    if (assertStatus(loginRes, 200, 'login-spike')) {
      loginSuccess.add(1);
    } else {
      loginFail.add(1);
      return;
    }

    const token = extractToken(loginRes);
    if (!token) return;

    sleep(0.3);

    // Check token (quick validation)
    const tokenRes = checkToken(token);
    assertStatus(tokenRes, 200, 'check-token-spike');

    // Check info
    const t2 = Date.now();
    const infoRes = checkInfo(token);
    checkInfoDuration.add(Date.now() - t2);
    assertStatus(infoRes, 200, 'check-info-spike');

    // Logout
    const t1 = Date.now();
    const logoutRes = logout(token);
    logoutDuration.add(Date.now() - t1);
    assertStatus(logoutRes, 200, 'logout-spike');

    sleep(0.2);
  });
}

// ── Summary ───────────────────────────────────────────────────────────
export function handleSummary(data) {
  return {
    stdout: textSummary(data),
    'results/auth-spike-summary.json': JSON.stringify(data, null, 2),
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
    '  AUTH SPIKE TEST — RESULTS',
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
    `  Check info p95:     ${(m.check_info_duration?.values?.['p(95)'] || 0).toFixed(1)} ms`,
    `  Login successes:    ${c('login_success')}`,
    `  Login failures:     ${c('login_fail')}`,
    '',
    '═══════════════════════════════════════════════',
    '',
  ];
  return lines.join('\n');
}
