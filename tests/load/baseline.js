// =============================================================================
// baseline.js - read-only baseline of the booking screens.
//
// 50 VUs for 30s, each iteration loading what the booking flow loads:
//   GET /departments                                (department list screen)
//   GET /doctors?departmentId=1&page=1&limit=10     (doctor list; it carries each doctor's schedules)
//   GET /patients/patient-profiles                  (doctor schedule screen; there is no
//                                                    separate schedule endpoint for patients)
// Token from setup() (login 0900000001 from tests/db/mock-data-accounts.sql). No writes.
//
// Run:  k6 run tests/load/baseline.js
// Env:  BASE_URL       default http://localhost:8080/api
//       DEPARTMENT_ID  default 1
//       PHONE, PASSWORD  default 0900000001, Test@123
// =============================================================================

import http from 'k6/http';
import { check } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080/api';
const DEPARTMENT_ID = __ENV.DEPARTMENT_ID || '1';

export const options = {
  scenarios: {
    baseline: { executor: 'constant-vus', vus: 50, duration: '30s' },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<200'],
  },
};

export function setup() {
  const res = http.post(`${BASE_URL}/auth/login-password`, JSON.stringify({
    emailOrPhoneNumber: __ENV.PHONE || '0900000001',
    passwordOrOTP: __ENV.PASSWORD || 'Test@123',
  }), { headers: { 'Content-Type': 'application/json' }, tags: { name: 'login' } });
  if (res.status !== 200) throw new Error(`login failed: ${res.status} ${res.body}`);
  return { token: res.json('data') };
}

export default function (data) {
  const params = (name) => ({ headers: { Authorization: `Bearer ${data.token}` }, tags: { name } });

  const departments = http.get(`${BASE_URL}/departments`, params('departments'));
  check(departments, { 'departments 200': (r) => r.status === 200 });

  const doctors = http.get(`${BASE_URL}/doctors?departmentId=${DEPARTMENT_ID}&page=1&limit=10`, params('doctors'));
  check(doctors, { 'doctors 200': (r) => r.status === 200 });

  const profiles = http.get(`${BASE_URL}/patients/patient-profiles`, params('patient-profiles'));
  check(profiles, { 'profiles 200': (r) => r.status === 200 });
}
