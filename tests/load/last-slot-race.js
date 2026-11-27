// =============================================================================
// last-slot-race.js - 50 patients book the last free place of one time slot at once.
//
// setup() logs in the 50 seeded accounts (0910000001..0910000050) and reads each
// account's patient profile. Then 50 VUs each send ONE wallet booking for the
// max_slot = 1 time slot from seed-load.sql at the same moment.
// Exactly one booking may succeed; the others must be rejected with a 4xx
// ("Doctor schedule is full"); no request may fail with a 5xx.
//
// Run:  k6 run tests/load/last-slot-race.js
// Env:  BASE_URL  default http://localhost:8080/api
//       SLOT_ID   default 8-5c4e0000-0000-4000-8000-000000000001 (seed-load.sql)
//       USERS     default 50 (accounts 0910000001.. used, at most 50 are seeded)
//       PIN       default 123456
//
// Verify afterwards (expect current_slot 1 and exactly one row):
//   SELECT current_slot, max_slot FROM time_slot WHERE time_slot_id = '8-5c4e0000-0000-4000-8000-000000000001';
//   SELECT booking_id, patient_profile_patient_profile_id, queue_number FROM booking
//    WHERE time_slot_time_slot_id = '8-5c4e0000-0000-4000-8000-000000000001' AND deleted = false;
// Wallet charges should match (expect exactly one SUCCESS transaction for these accounts):
//   SELECT count(*) FROM transactions t JOIN booking b ON b.transaction_transaction_id = t.transaction_id
//    WHERE b.time_slot_time_slot_id = '8-5c4e0000-0000-4000-8000-000000000001' AND t.status = 1;
// =============================================================================

import http from 'k6/http';
import exec from 'k6/execution';
import { check, sleep } from 'k6';
import { Counter } from 'k6/metrics';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080/api';
const SLOT_ID = __ENV.SLOT_ID || '8-5c4e0000-0000-4000-8000-000000000001';
const USERS = Math.min(parseInt(__ENV.USERS || '50', 10), 50);
const PIN = __ENV.PIN || '123456';
const JSON_HEADERS = { 'Content-Type': 'application/json' };

const bookingSuccess = new Counter('booking_success');
const bookingFull = new Counter('booking_full');
const bookingOtherRejected = new Counter('booking_other_rejected');
const serverErrors = new Counter('server_errors');

// A 400 rejection is an expected answer here, not a failed request.
http.setResponseCallback(http.expectedStatuses(200, 400));

export const options = {
  setupTimeout: '120s',
  scenarios: {
    race: { executor: 'shared-iterations', vus: USERS, iterations: USERS, maxDuration: '1m' },
  },
  thresholds: {
    booking_success: ['count==1'],
    server_errors: ['count==0'],
    http_req_failed: ['rate==0'],
  },
};

const phone = (i) => `09100000${String(i + 1).padStart(2, '0')}`;

export function setup() {
  const logins = http.batch(Array.from({ length: USERS }, (_, i) => ['POST', `${BASE_URL}/auth/login-password`,
    JSON.stringify({ emailOrPhoneNumber: phone(i), passwordOrOTP: 'Test@123' }),
    { headers: JSON_HEADERS, tags: { name: 'login' } }]));
  const tokens = logins.map((res, i) => {
    if (res.status !== 200) throw new Error(`login ${phone(i)} failed: ${res.status} ${res.body}`);
    return res.json('data');
  });

  const profiles = http.batch(tokens.map((token) => ['GET', `${BASE_URL}/patients/patient-profiles`, null,
    { headers: { Authorization: `Bearer ${token}` }, tags: { name: 'profiles' } }]));
  const users = profiles.map((res, i) => {
    const id = res.status === 200 ? res.json('data.0.patientProfileId') : null;
    if (!id) throw new Error(`no patient profile for ${phone(i)}: ${res.status} ${res.body}`);
    return { token: tokens[i], patientProfileId: id };
  });

  // All VUs wait for this moment so the bookings really overlap.
  return { users, startAt: Date.now() + 3000 };
}

export default function (data) {
  const user = data.users[exec.scenario.iterationInTest];
  const wait = (data.startAt - Date.now()) / 1000;
  if (wait > 0) sleep(wait);

  const res = http.post(`${BASE_URL}/booking`, JSON.stringify({
    patientProfileId: user.patientProfileId,
    timeSlotIds: [SLOT_ID],
    paymentMethod: 'WALLET',
    mobile: true,
    pinCode: PIN,
  }), { headers: { ...JSON_HEADERS, Authorization: `Bearer ${user.token}` }, tags: { name: 'booking' } });

  let body = {};
  try { body = res.json(); } catch (e) { /* non-JSON body */ }
  const message = String(body.message || '');

  serverErrors.add(res.status >= 500 ? 1 : 0);
  bookingSuccess.add(res.status === 200 && body.success === true ? 1 : 0);
  if (res.status >= 400 && res.status < 500) {
    if (/full/i.test(message)) {
      bookingFull.add(1);
    } else {
      bookingOtherRejected.add(1);
      console.warn(`unexpected rejection ${res.status}: ${message}`);
    }
  }

  check(res, {
    'booked or rejected as full': (r) => (r.status === 200 && body.success === true)
      || (r.status >= 400 && r.status < 500 && /full/i.test(message)),
  });
}

export function teardown() {
  console.log(
    'Verify one booking:\n' +
    `  SELECT current_slot FROM time_slot WHERE time_slot_id = '${SLOT_ID}';  -- expect 1\n` +
    `  SELECT count(*) FROM booking WHERE time_slot_time_slot_id = '${SLOT_ID}' AND deleted = false;  -- expect 1`
  );
}
