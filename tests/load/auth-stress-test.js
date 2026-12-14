// =============================================================================
// auth-stress-test.js — Scalability / Stress Test
//
// Purpose: Find the breaking point of the auth system by gradually increasing
//          virtual users beyond expected capacity.
//
// Scenario:阶梯式 ramp from 10 → 50 → 100 → 150 → 200 VUs, each level held
//          for 30s. Identifies at what point latency degrades or errors spike.
//
// Run:  k6 run --out json=results/auth-stress.json tests/load/auth-stress-test.js
// =============================================================================

import { sleep, group, check } from 'k6';
import http from 'k6/http';
import {
  loginWithPassword, logout, checkToken, checkInfo,
  extractToken, assertStatus,
  loginSuccess, loginFail,
  loginDuration, logoutDuration, tokenCheckDuration, checkInfoDuration,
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
        { duration: '30s', target: 10 },   // baseline
        { duration: '30s', target: 50 },   // moderate load
        { duration: '30s', target: 100 },  // heavy load
        { duration: '30s', target: 150 },  // stress
        { duration: '30s', target: 200 },  // extreme stress
        { duration: '30s', target: 0 },    // cool down
      ],
    },
  },
  thresholds: {
    'http_req_duration{scenario:main}': ['p(95)<2000', 'p(99)<5000'],
    'http_req_failed{scenario:main}':   ['rate<0.10'],
  },
};

// ── Setup ─────────────────────────────────────────────────────────────
let account;

export function setup() {
  account = setupAccount('092');
  return { phone: account.phone, password: account.password };
}

// ── Main ──────────────────────────────────────────────────────────────
export default function (data) {
  group('Auth Stress Test', () => {
    // ── Login ──
    const t0 = Date.now();
    const loginRes = loginWithPassword(data.phone, data.password);
    loginDuration.add(Date.now() - t0);

    if (assertStatus(loginRes, 200, 'login-stress')) {
      loginSuccess.add(1);
    } else {
      loginFail.add(1);
      return; // can't continue without token
    }

    const token = extractToken(loginRes);
    if (!token) return;

    sleep(0.5);

    // ── Check Token ──
    const t1 = Date.now();
    const tokenRes = checkToken(token);
    tokenCheckDuration.add(Date.now() - t1);
    assertStatus(tokenRes, 200, 'check-token-stress');

    // ── Check Info ──
    const t3 = Date.now();
    const infoRes = checkInfo(token);
    checkInfoDuration.add(Date.now() - t3);
    assertStatus(infoRes, 200, 'check-info-stress');

    // ── Logout ──
    const t2 = Date.now();
    const logoutRes = logout(token);
    logoutDuration.add(Date.now() - t2);
    assertStatus(logoutRes, 200, 'logout-stress');

    sleep(0.3);
  });
}

// ── Summary ───────────────────────────────────────────────────────────
export function handleSummary(data) {
  return {
    stdout: textSummary(data),
    'results/auth-stress-summary.json': JSON.stringify(data, null, 2),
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
    '  AUTH STRESS TEST — RESULTS',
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
    `  Check info p95:     ${(m.check_info_duration?.values?.['p(95)'] || 0).toFixed(1)} ms`,
    `  Login successes:    ${c('login_success')}`,
    `  Login failures:     ${c('login_fail')}`,
    '',
    '═══════════════════════════════════════════════',
    '',
  ];
  return lines.join('\n');
}
