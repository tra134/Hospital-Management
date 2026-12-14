import http from 'k6/http';
import { check, sleep, group } from 'k6';
import { Counter, Rate, Trend } from 'k6/metrics';

// ── IMPORTANT ────────────────────────────────────────────────────────
// These tests require the backend to run with spring.profiles.active=dev,test
// because setupAccount() uses GET /otp-test to retrieve OTPs — an endpoint
// that only exists under @Profile({"dev", "test"}).
//
// The /otp-test endpoint exposes OTPs in plaintext and is a security hole
// if reachable in production. It is intentionally NOT in the production
// profile. If you point these tests at staging/prod, setupAccount will fail
// with 401/404.
//
// Run backend locally with:
//   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
//
// Database: these tests CREATE real Account rows. Run against a disposable
// test database (Testcontainers, a separate schema, or a throwaway Supabase
// project) — NOT your personal dev DB. Cleanup is manual otherwise.
// ─────────────────────────────────────────────────────────────────────

// ── Custom Metrics ────────────────────────────────────────────────────
export const loginSuccess      = new Counter('login_success');
export const loginFail         = new Counter('login_fail');
export const logoutSuccess     = new Counter('logout_success');
export const checkTokenSuccess = new Counter('check_token_success');
export const checkInfoSuccess  = new Counter('check_info_success');
export const errorRate         = new Rate('error_rate');
export const loginDuration     = new Trend('login_duration', true);
export const logoutDuration    = new Trend('logout_duration', true);
export const tokenCheckDuration = new Trend('token_check_duration', true);
export const checkInfoDuration  = new Trend('check_info_duration', true);

// ── Config ────────────────────────────────────────────────────────────
const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080/api/auth';

export function getBaseUrl() {
  return BASE_URL;
}

// ── HTTP Helpers ──────────────────────────────────────────────────────
// `expected` lists the statuses that are the correct answer for this request (for example [401] for a
// wrong password). k6 then does not count them in http_req_failed, so that metric only shows real failures.
function expectedCallback(expected) {
  return expected ? { responseCallback: http.expectedStatuses(...expected) } : {};
}

export function postJson(path, body, headers = {}, expected) {
  const url = `${BASE_URL}${path}`;
  const params = {
    headers: { 'Content-Type': 'application/json', ...headers },
    tags: { name: path },
    ...expectedCallback(expected),
  };
  return http.post(url, JSON.stringify(body), params);
}

export function getJson(path, headers = {}, expected) {
  const url = `${BASE_URL}${path}`;
  const params = {
    headers: { Authorization: `Bearer ${headers.token || ''}`, ...headers },
    tags: { name: path },
    ...expectedCallback(expected),
  };
  return http.get(url, params);
}

// ── Auth Helpers ──────────────────────────────────────────────────────
export function registerAccount(phone, fullName, password, otp) {
  return postJson('/register', {
    phoneNumber: phone,
    fullName,
    password,
    otp,
  });
}

export function loginWithPassword(phone, password, expected) {
  return postJson('/login-password', {
    emailOrPhoneNumber: phone,
    passwordOrOTP: password,
  }, {}, expected);
}

export function checkAccountExist(phone) {
  return postJson('/check-account-exist', {
    emailOrPhoneNumber: phone,
  });
}

export function getOtp(phone) {
  return http.get(`${BASE_URL}/otp-test?phone=${phone}`, {
    tags: { name: '/otp-test' },
  });
}

export function logout(token) {
  return getJson('/logout', { token });
}

export function checkToken(token) {
  return getJson('/check-token', { token });
}

export function checkInfo(token) {
  return getJson('/check-info', { token });
}

// ── Assertion Helpers ─────────────────────────────────────────────────
export function assertStatus(res, expected, name) {
  const ok = res.status === expected;
  check(res, { [`${name} status=${expected}`]: ok });
  errorRate.add(!ok);
  return ok;
}

export function extractToken(res) {
  try {
    const body = JSON.parse(res.body);
    return body.data || null;
  } catch {
    return null;
  }
}

// ── Setup Helper: Create a load-test account ──────────────────────────
// Registers a unique account and returns { phone, password, token }.
// Flow: check-account-exist → otp-test → register.
//
// REQUIRES: backend running with spring.profiles.active=dev,test
// (the otp-test endpoint is @Profile("dev","test") only).
//
// Each VU iteration in the calling test should call this once in setup(),
// NOT in the default function — otherwise you create thousands of accounts.
export function setupAccount(prefix) {
  const phone = `${prefix}${Date.now().toString().slice(-7)}`;
  const password = 'LoadTest@123';

  const existRes = checkAccountExist(phone);
  if (existRes.status !== 200) {
    throw new Error(`check-account-exist failed: ${existRes.status}`);
  }

  sleep(0.5);

  const otpRes = getOtp(phone);
  if (otpRes.status !== 200) {
    throw new Error(
      `otp-test failed (${otpRes.status}). Is the backend running with ` +
      `spring.profiles.active=dev,test? The endpoint is @Profile-gated.`
    );
  }
  const otp = JSON.parse(otpRes.body).data;

  const regRes = registerAccount(phone, `Load User ${phone}`, password, otp);
  if (regRes.status !== 200) {
    throw new Error(`register failed: ${regRes.status}`);
  }

  const token = extractToken(regRes);
  return { phone, password, token };
}
