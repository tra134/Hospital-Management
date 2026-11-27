// =============================================================================
// ipn-idempotency.js - the same MoMo IPN sent 400 times at once must pay only once.
//
// 20 VUs share 400 iterations (20 x 20), all posting the same validly signed IPN
// (resultCode 0, fixed transId) for the PENDING transaction from seed-load.sql.
// Every call must return 204 (MoMo must not retry), but the booking may be
// activated and the time slot counted only once.
//
// Run:  k6 run tests/load/ipn-idempotency.js
// Env:  BASE_URL     default http://localhost:8080/api
//       TX_ID        default 1d3e0000-0000-4000-8000-000000000001 (seed-load.sql)
//       AMOUNT       default 165000 (amount 150000 + fee 15000)
//       MOMO_SECRET  default MoMo public sandbox secret; must match the backend's
//       MOMO_ACCESS_KEY, MOMO_PARTNER_CODE  defaults F8BBA842ECF85, MOMO
//
// Verify afterwards (expect status 1 = SUCCESS, momo_transaction_id 4200000001,
// booking deleted = false with queue_number 1, current_slot 1):
//   SELECT status, momo_transaction_id FROM transactions
//    WHERE transaction_id = '1d3e0000-0000-4000-8000-000000000001';
//   SELECT deleted, queue_number FROM booking
//    WHERE transaction_transaction_id = '1d3e0000-0000-4000-8000-000000000001';
//   SELECT current_slot FROM time_slot WHERE time_slot_id = '8-5c4e0000-0000-4000-8000-000000000002';
// =============================================================================

import http from 'k6/http';
import crypto from 'k6/crypto';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080/api';
const TX_ID = __ENV.TX_ID || '1d3e0000-0000-4000-8000-000000000001';
const AMOUNT = __ENV.AMOUNT || '165000';
const SECRET = __ENV.MOMO_SECRET || 'K951B6PE1waDMi640xX08PD3vg6EkVlz';
const ACCESS_KEY = __ENV.MOMO_ACCESS_KEY || 'F8BBA842ECF85';
const PARTNER_CODE = __ENV.MOMO_PARTNER_CODE || 'MOMO';

export const options = {
  scenarios: {
    ipn: { executor: 'shared-iterations', vus: 20, iterations: 400, maxDuration: '1m' },
  },
  thresholds: {
    checks: ['rate==1'],
    http_req_failed: ['rate==0'],
  },
};

// Fields in the order PaymentServicesImpl.checkMomoBookingCallback signs them.
function signedIpn() {
  const time = '1764000000000';
  const params = {
    amount: AMOUNT,
    extraData: '',
    message: 'Successful.',
    orderId: `${time}:${TX_ID}`,
    orderInfo: 'Thanh toan phieu kham benh Hospital Management',
    orderType: 'momo_wallet',
    partnerCode: PARTNER_CODE,
    payType: 'qr',
    requestId: `${time}id`,
    responseTime: time,
    resultCode: '0',
    transId: '4200000001',
  };
  const raw = `accessKey=${ACCESS_KEY}&` + Object.keys(params).map((k) => `${k}=${params[k]}`).join('&');
  params.signature = crypto.hmac('sha256', SECRET, raw, 'hex');
  return JSON.stringify(params);
}

export function setup() {
  // All VUs wait for this moment so the first calls really overlap.
  return { startAt: Date.now() + 2000, body: signedIpn() };
}

export default function (data) {
  const wait = (data.startAt - Date.now()) / 1000;
  if (wait > 0) sleep(wait);

  const res = http.post(`${BASE_URL}/booking/callback/momo`, data.body, {
    headers: { 'Content-Type': 'application/json' },
    tags: { name: 'momo-ipn' },
  });
  check(res, { 'IPN accepted (204)': (r) => r.status === 204 });
}

export function teardown() {
  console.log(
    'Verify exactly one payment:\n' +
    `  SELECT status, momo_transaction_id FROM transactions WHERE transaction_id = '${TX_ID}';  -- expect 1\n` +
    `  SELECT deleted, queue_number FROM booking WHERE transaction_transaction_id = '${TX_ID}';  -- expect false, 1\n` +
    '  SELECT current_slot FROM time_slot WHERE time_slot_id = ' +
    "(SELECT time_slot_time_slot_id FROM booking WHERE transaction_transaction_id = '" + TX_ID + "');  -- expect 1"
  );
}
