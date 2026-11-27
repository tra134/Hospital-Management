# Load tests (k6)

Run these only against a local throwaway database, such as the `hm-momo-pg` Docker container. Never
point them at Supabase, a shared database or production: the seed and the tests write bookings,
transactions and wallet balances.

None of these scripts calls MoMo's create-payment API. Never send load to the MoMo or VNPay
sandbox. `ipn-idempotency.js` only posts to our own IPN endpoint.

This README covers `seed-load.sql`, `baseline.js`, `last-slot-race.js` and `ipn-idempotency.js`.
The older `auth-*.js` scripts are separate; see the notes in `helpers.js`.

## 1. Load the seeds

Load them in this order, into a database whose schema Hibernate has already created.
`seed-load.sql` also needs the `transactions.expires_at` column.

```bash
docker exec -i hm-momo-pg psql -v ON_ERROR_STOP=1 -U postgres -d hospital_local < tests/db/mock-data.sql
docker exec -i hm-momo-pg psql -v ON_ERROR_STOP=1 -U postgres -d hospital_local < tests/db/mock-data-accounts.sql
docker exec -i hm-momo-pg psql -v ON_ERROR_STOP=1 -U postgres -d hospital_local < tests/load/seed-load.sql
```

The seed creates:

- 50 patient logins, `0910000001` to `0910000050`. Each has the password `Test@123`, one profile
  and an open wallet with PIN `123456` and a balance of 5,000,000.
- The race slot `8-5c4e0000-0000-4000-8000-000000000001`, which has `max_slot` 1.
- The PENDING MoMo transaction `1d3e0000-0000-4000-8000-000000000001`. Its amount is 150,000 plus
  a 15,000 fee. Its unpaid booking is on slot `8-5c4e0000-0000-4000-8000-000000000002`.

Each test can run only once per seed. Reloading the seed does not reset rows that a test has
changed, so load into a fresh throwaway database before repeating a test.

## 2. Run

The backend must be running on the throwaway database. Run each script with:

```bash
k6 run tests/load/baseline.js
k6 run tests/load/last-slot-race.js
k6 run tests/load/ipn-idempotency.js
```

| Variable | Default | Used by |
| --- | --- | --- |
| `BASE_URL` | `http://localhost:8080/api` | all |
| `SLOT_ID` | `8-5c4e0000-0000-4000-8000-000000000001` | last-slot-race |
| `USERS` | `50` (at most 50) | last-slot-race |
| `PIN` | `123456` | last-slot-race |
| `TX_ID` | `1d3e0000-0000-4000-8000-000000000001` | ipn-idempotency |
| `AMOUNT` | `165000` | ipn-idempotency |
| `MOMO_SECRET`, `MOMO_ACCESS_KEY`, `MOMO_PARTNER_CODE` | MoMo public sandbox values | ipn-idempotency |
| `DEPARTMENT_ID`, `PHONE`, `PASSWORD` | `1`, `0900000001`, `Test@123` | baseline |

Example: `k6 run -e BASE_URL=http://localhost:8080/api tests/load/baseline.js`.

The MoMo variables must match the backend's `payment.momo` settings, or the IPN signature check
fails and every call returns 400.

## 3. What each test checks

- **baseline.js** runs 50 VUs for 30 seconds against the read endpoints of the booking screens.
  It passes when `http_req_failed` is below 1% and the p95 duration is below 200 ms.
- **last-slot-race.js** sends 50 wallet bookings for one free place at the same moment. Exactly
  one must succeed (`booking_success` count == 1). The rest must be 4xx with "full", and there
  must be no 5xx (`server_errors` count == 0).
- **ipn-idempotency.js** sends the same signed IPN 400 times through 20 VUs. Every call must
  return 204, and the payment may be applied only once.

## 4. Verify in the database

```bash
docker exec -i hm-momo-pg psql -U postgres -d hospital_local <<'SQL'
-- last-slot-race: expect current_slot 1 and exactly one active booking
SELECT current_slot, max_slot FROM time_slot WHERE time_slot_id = '8-5c4e0000-0000-4000-8000-000000000001';
SELECT count(*) FROM booking
 WHERE time_slot_time_slot_id = '8-5c4e0000-0000-4000-8000-000000000001' AND deleted = false;

-- ipn-idempotency: expect status 1 (SUCCESS), booking active with queue_number 1, current_slot 1
SELECT status, momo_transaction_id FROM transactions
 WHERE transaction_id = '1d3e0000-0000-4000-8000-000000000001';
SELECT deleted, queue_number FROM booking
 WHERE transaction_transaction_id = '1d3e0000-0000-4000-8000-000000000001';
SELECT current_slot FROM time_slot WHERE time_slot_id = '8-5c4e0000-0000-4000-8000-000000000002';
SQL
```
