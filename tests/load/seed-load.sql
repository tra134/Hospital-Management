-- =============================================================================
-- LOAD-TEST SEED FOR LOCAL THROWAWAY DATABASES ONLY.
-- NEVER run this against Supabase, staging or production databases.
--
-- Data for the k6 scripts in tests/load/:
--   * 50 patient logins 0910000001..0910000050, password Test@123, each with one
--     patient + patient profile and an open wallet (PIN 123456, balance 5 000 000).
--   * Race slot (last-slot-race.js), max_slot 1, current_slot 0:
--       doctor_schedule 5c4e0000-0000-4000-8000-000000000001 (EVENING, today + 3)
--       time_slot       8-5c4e0000-0000-4000-8000-000000000001
--   * Idempotency slot (ipn-idempotency.js), max_slot 5, current_slot 0:
--       doctor_schedule 5c4e0000-0000-4000-8000-000000000002 (EVENING, today + 4)
--       time_slot       8-5c4e0000-0000-4000-8000-000000000002
--   * PENDING MoMo booking transaction 1d3e0000-0000-4000-8000-000000000001
--     (amount 150000 + fee 15000, so the IPN amount is 165000) with its unpaid
--     booking 1d3eb000-0000-4000-8000-000000000001 (deleted, queue number -1) for
--     the profile of 0910000001.
-- Both schedules use doctor d0c00000-...-000000000102 (department 1), room 2 and
-- service 1 (150 000) from mock-data.sql. EVENING is used so they never clash with
-- the MORNING/AFTERNOON plan of mock-data.sql.
--
-- Requires tests/db/mock-data.sql and tests/db/mock-data-accounts.sql to be loaded first.
-- Requires the transactions.expires_at column (see the transaction insert below).
--
-- Usage (schema must already exist, e.g. created by Hibernate ddl-auto):
--   docker exec -i <local-pg-container> psql -v ON_ERROR_STOP=1 -U <user> -d <db> < tests/load/seed-load.sql
--
-- Idempotent: explicit ids + ON CONFLICT DO NOTHING; safe to load repeatedly.
-- It does NOT reset rows a test run changed: to repeat a test, load into a fresh
-- throwaway database. Schedule dates are set on the first load only.
--
-- Password: the BCrypt hash from mock-data-accounts.sql (Test@123).
-- Wallet PIN: BCrypt ($2a$, strength 10) of 123456.
-- Ordinal enums: gender 0 MALE 1 FEMALE; transactions.status 0 PENDING;
-- transactions.payment_type 0 BOOKING.
-- =============================================================================

BEGIN;

-- n = 1..50 gives phone 09100000NN and ids with n in the first group.
CREATE TEMP TABLE mock_load_user (
  n int, user_id uuid, patient_id uuid, profile_id uuid, phone text
) ON COMMIT DROP;
INSERT INTO mock_load_user
SELECT n,
       ('acc1' || lpad(n::text, 4, '0') || '-0000-4000-8000-000000000000')::uuid,
       ('9a72' || lpad(n::text, 4, '0') || '-0000-4000-8000-000000000000')::uuid,
       ('9f1f' || lpad(n::text, 4, '0') || '-0000-4000-8000-000000000000')::uuid,
       '09100000' || lpad(n::text, 2, '0')
  FROM generate_series(1, 50) n;

INSERT INTO account (user_id, full_name, email, phone_number, password, avatar, number_of_profile,
                     deleted, otp_count, created_at, last_modified_at, balance, wallet_locked,
                     wallet_pin, wallet_pin_count, wallet_created_at, staff_id)
SELECT u.user_id, 'Load Test ' || lpad(u.n::text, 2, '0'), 'load.patient' || lpad(u.n::text, 2, '0') || '@example.com',
       u.phone, '$2a$10$h9Ny/AmXpJEvKcp6IPkZYegh6AsMv80vu6DWQED8v9NA7ZfPF87s2', NULL, 1,
       false, 0, '2026-11-01 08:00+07', '2026-11-01 08:00+07', 5000000, false,
       '$2a$10$P.uM.MjBcftpMpyrgRsJeuxPraoWLP1EB.gyI/Fk4ZncXTpoB8lEu', 0, '2026-11-01 08:00+07', NULL
  FROM mock_load_user u
ON CONFLICT DO NOTHING;

INSERT INTO patient (patient_id, patient_code, full_name, phone_number, identity_number,
                     date_of_birth, gender, created_at, last_modified_at, deleted)
SELECT u.patient_id, 'BN9A72' || lpad(u.n::text, 4, '0'), 'Load Test ' || lpad(u.n::text, 2, '0'), u.phone,
       '0790950' || lpad(u.n::text, 5, '0'), date '1990-01-01' + u.n, u.n % 2,
       '2026-11-01 08:00+07', '2026-11-01 08:00+07', false
  FROM mock_load_user u
ON CONFLICT DO NOTHING;

INSERT INTO patient_profile (patient_profile_id, full_name, phone_number, email, gender, identity_number,
                             street_name, date_of_birth, created_at, last_modified_at, deleted, otp_count,
                             ward_ward_id, account_user_id, patient_patient_id, nation_nation_id)
SELECT u.profile_id, 'Load Test ' || lpad(u.n::text, 2, '0'), u.phone,
       'load.patient' || lpad(u.n::text, 2, '0') || '@example.com', u.n % 2,
       '0790950' || lpad(u.n::text, 5, '0'), '1 Load Test', date '1990-01-01' + u.n,
       '2026-11-01 08:05+07', '2026-11-01 08:05+07', false, 0,
       1, u.user_id, u.patient_id, 1
  FROM mock_load_user u
ON CONFLICT DO NOTHING;

-- Two EVENING schedules: ...0001 holds the race slot, ...0002 the idempotency slot.
INSERT INTO doctor_schedule (doctor_schedule_id, created_date, updated_date, date, day_of_week, deleted,
                             queue_number, schedule_session, schedule_type, slot,
                             doctor_staff_id, medical_service_service_id, room_room_id)
SELECT s.id, now(), now(), x.d, extract(isodow FROM x.d)::int, false,
       0, 'EVENING', 'EXAMINATION', s.slot,
       'd0c00000-0000-4000-8000-000000000102', 1, 2
  FROM (VALUES
    ('5c4e0000-0000-4000-8000-000000000001'::uuid, 3, 1),
    ('5c4e0000-0000-4000-8000-000000000002'::uuid, 4, 5)
  ) s(id, day_offset, slot)
 CROSS JOIN LATERAL (SELECT (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date + s.day_offset AS d) x
ON CONFLICT DO NOTHING;

-- One slot per schedule, id '<timeId>-<scheduleId>', timeId 8 (no MORNING/AFTERNOON id).
INSERT INTO time_slot (time_slot_id, created_at, updated_at, current_slot, date, deleted, max_slot,
                       start_number, time_id, doctor_schedule_doctor_schedule_id)
SELECT '8-' || ds.doctor_schedule_id, now(), now(), 0, ds.date, false, ds.slot, 1, 8, ds.doctor_schedule_id
  FROM doctor_schedule ds
 WHERE ds.doctor_schedule_id IN ('5c4e0000-0000-4000-8000-000000000001', '5c4e0000-0000-4000-8000-000000000002')
ON CONFLICT DO NOTHING;

-- PENDING MoMo booking transaction, as createBookingAndPayment leaves it before the IPN.
-- expires_at: column added by the payment-expiry change (Transaction.expiresAt). Loading
-- this file fails until that column exists.
INSERT INTO transactions (transaction_id, amount, fee, status, created_at, last_modified_at, deleted,
                          bank_code, payment_method, momo_transaction_id, payment_type,
                          origin, account_user_id, expires_at)
VALUES ('1d3e0000-0000-4000-8000-000000000001', 150000, 15000, 0, now(), now(), false,
        NULL, 'MOMO', NULL, 0,
        NULL, 'acc10001-0000-4000-8000-000000000000', now() + interval '1 day')
ON CONFLICT DO NOTHING;

-- Its unpaid booking: soft-deleted with queue number -1 until the payment succeeds.
INSERT INTO booking (booking_id, booking_code, queue_number, service_price, rated, cancelled, deleted,
                     created_at, updated_at, patient_profile_patient_profile_id, time_slot_time_slot_id,
                     medical_examination_record_id, transaction_transaction_id)
VALUES ('1d3eb000-0000-4000-8000-000000000001', '1D3EB0000000', -1, 150000, false, false, true,
        now(), now(), '9f1f0001-0000-4000-8000-000000000000', '8-5c4e0000-0000-4000-8000-000000000002',
        NULL, '1d3e0000-0000-4000-8000-000000000001')
ON CONFLICT DO NOTHING;

COMMIT;
