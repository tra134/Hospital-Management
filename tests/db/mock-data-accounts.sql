-- =============================================================================
-- TEST ACCOUNTS MOCK DATA FOR LOCAL THROWAWAY DATABASES ONLY.
-- NEVER run this against Supabase, staging or production databases.
--
-- One login per role, all with the password Test@123:
--   0900000001  test.patient@example.com      USER (patient, 2 profiles)
--   0900000002  test.admin@example.com        ADMIN
--   0900000003  test.doctor@example.com       DOCTOR      (mock doctor ...0102)
--   0900000004  test.headdoctor@example.com   HEAD_DOCTOR (doctor 11111111-...)
--   0900000005  test.nurse@example.com        NURSE (clinical, department 1)
--   0900000006  test.cashier@example.com      CASHIER
--   0900000007  test.lab@example.com          LABORATORY_TECHNICIAN
--   0900000008  test.pharmacist@example.com   PHARMACIST
--   0900000009  test.support@example.com      SUPPORT_AGENT
-- The patient also gets 6 finished examinations (June-November 2026) with bookings
-- and 5 prescriptions, so the medical records screens have data.
-- All names, phone and identity numbers are invented.
--
-- Requires tests/db/mock-data.sql to be loaded first (departments, services, rooms,
-- doctors, wards, nations).
--
-- Usage (schema must already exist, e.g. created by Hibernate ddl-auto):
--   docker exec -i <local-pg-container> psql -v ON_ERROR_STOP=1 -U <user> -d <db> < tests/db/mock-data.sql
--   docker exec -i <local-pg-container> psql -v ON_ERROR_STOP=1 -U <user> -d <db> < tests/db/mock-data-accounts.sql
--
-- Idempotent: explicit ids + ON CONFLICT DO NOTHING; safe to load repeatedly.
-- Examination dates are fixed. Schedules use the id scheme of mock-data.sql and
-- mock-data-statistics.sql, so a schedule that file already made is reused.
--
-- The password is a precomputed BCrypt hash ($2a$, strength 10, as BCryptPasswordEncoder).
-- Accounts are left as the app creates them: wallet locked, no PIN, no balance.
-- Ordinal enums: gender 0 MALE 1 FEMALE; medical_examination_record.state 2 DONE;
-- staff.nurse_type 0 CLINICAL_NURSE; medicine.unit 4 PIECE 5 CAPSULE.
-- =============================================================================

BEGIN;

-- New staff (the two doctor logins reuse doctors from mock-data.sql).
INSERT INTO staff (staff_id, dtype, full_name, phone_number, identity_number, gender, date_of_birth,
                   created_at, last_modified_at, avatar, deleted, head_of_department, nurse_type,
                   department_department_id) VALUES
  ('5aff0000-0000-4000-8000-000000000002', 'Admin', 'Quản Trị Viên', '0900000002', '079085000002', 0,
   '1985-03-12', '2026-05-01 08:00+07', '2026-05-01 08:00+07', NULL, false, NULL, NULL, NULL),
  ('5aff0000-0000-4000-8000-000000000005', 'Nurse', 'Lê Thị Hồng Nhung', '0900000005', '079192000005', 1,
   '1992-07-08', '2026-05-01 08:00+07', '2026-05-01 08:00+07', NULL, false, false, 0, 1),
  ('5aff0000-0000-4000-8000-000000000006', 'Cashier', 'Phạm Thị Thanh Hương', '0900000006', '079190000006', 1,
   '1990-11-21', '2026-05-01 08:00+07', '2026-05-01 08:00+07', NULL, false, NULL, NULL, NULL),
  ('5aff0000-0000-4000-8000-000000000007', 'LaboratoryTechnician', 'Trần Quốc Việt', '0900000007', '079088000007', 0,
   '1988-02-14', '2026-05-01 08:00+07', '2026-05-01 08:00+07', NULL, false, NULL, NULL, NULL),
  ('5aff0000-0000-4000-8000-000000000008', 'Pharmacist', 'Võ Thị Mỹ Linh', '0900000008', '079191000008', 1,
   '1991-09-30', '2026-05-01 08:00+07', '2026-05-01 08:00+07', NULL, false, NULL, NULL, NULL),
  ('5aff0000-0000-4000-8000-000000000009', 'SupportAgent', 'Đinh Hoàng Phúc', '0900000009', '079095000009', 0,
   '1995-05-17', '2026-05-01 08:00+07', '2026-05-01 08:00+07', NULL, false, NULL, NULL, NULL)
ON CONFLICT DO NOTHING;

-- Accounts. Password: Test@123.
INSERT INTO account (user_id, full_name, email, phone_number, password, avatar, number_of_profile,
                     deleted, otp_count, created_at, last_modified_at, balance, wallet_locked,
                     wallet_pin_count, staff_id)
SELECT a.user_id, a.full_name, a.email, a.phone_number,
       '$2a$10$h9Ny/AmXpJEvKcp6IPkZYegh6AsMv80vu6DWQED8v9NA7ZfPF87s2', NULL, a.number_of_profile,
       false, 0, '2026-05-01 08:00+07', '2026-05-01 08:00+07', NULL, true, 0, a.staff_id
  FROM (VALUES
    ('acc00000-0000-4000-8000-000000000001'::uuid, 'Nguyễn Văn An', 'test.patient@example.com', '0900000001', 2, NULL::uuid),
    ('acc00000-0000-4000-8000-000000000002'::uuid, 'Quản Trị Viên', 'test.admin@example.com', '0900000002', 0, '5aff0000-0000-4000-8000-000000000002'::uuid),
    ('acc00000-0000-4000-8000-000000000003'::uuid, 'Nguyễn Thị Thu Hà', 'test.doctor@example.com', '0900000003', 0, 'd0c00000-0000-4000-8000-000000000102'::uuid),
    ('acc00000-0000-4000-8000-000000000004'::uuid, 'Trần Văn An', 'test.headdoctor@example.com', '0900000004', 0, '11111111-1111-1111-1111-111111111111'::uuid),
    ('acc00000-0000-4000-8000-000000000005'::uuid, 'Lê Thị Hồng Nhung', 'test.nurse@example.com', '0900000005', 0, '5aff0000-0000-4000-8000-000000000005'::uuid),
    ('acc00000-0000-4000-8000-000000000006'::uuid, 'Phạm Thị Thanh Hương', 'test.cashier@example.com', '0900000006', 0, '5aff0000-0000-4000-8000-000000000006'::uuid),
    ('acc00000-0000-4000-8000-000000000007'::uuid, 'Trần Quốc Việt', 'test.lab@example.com', '0900000007', 0, '5aff0000-0000-4000-8000-000000000007'::uuid),
    ('acc00000-0000-4000-8000-000000000008'::uuid, 'Võ Thị Mỹ Linh', 'test.pharmacist@example.com', '0900000008', 0, '5aff0000-0000-4000-8000-000000000008'::uuid),
    ('acc00000-0000-4000-8000-000000000009'::uuid, 'Đinh Hoàng Phúc', 'test.support@example.com', '0900000009', 0, '5aff0000-0000-4000-8000-000000000009'::uuid)
  ) a(user_id, full_name, email, phone_number, number_of_profile, staff_id)
ON CONFLICT DO NOTHING;

-- The patient account's two people: the owner and his son. Each person is a patient
-- of their own (the app keys patients by person), with one profile on the account.
INSERT INTO patient (patient_id, patient_code, full_name, phone_number, identity_number,
                     date_of_birth, gender, created_at, last_modified_at, deleted) VALUES
  ('9a710001-0000-4000-8000-000000000001', 'BN9A710001', 'Nguyễn Văn An', '0900000001', '079088123456',
   '1988-04-12', 0, '2026-05-01 08:00+07', '2026-05-01 08:00+07', false),
  ('9a710002-0000-4000-8000-000000000002', 'BN9A710002', 'Nguyễn Minh Khôi', '0900000001', NULL,
   '2019-09-03', 0, '2026-05-01 08:00+07', '2026-05-01 08:00+07', false)
ON CONFLICT DO NOTHING;

INSERT INTO patient_profile (patient_profile_id, full_name, phone_number, email, gender, identity_number,
                             street_name, date_of_birth, created_at, last_modified_at, deleted, otp_count,
                             ward_ward_id, account_user_id, patient_patient_id, nation_nation_id) VALUES
  ('9f0f0001-0000-4000-8000-000000000001', 'Nguyễn Văn An', '0900000001', 'test.patient@example.com', 0,
   '079088123456', '45 Nguyễn Thị Minh Khai', '1988-04-12', '2026-05-01 08:05+07', '2026-05-01 08:05+07',
   false, 0, 1, 'acc00000-0000-4000-8000-000000000001', '9a710001-0000-4000-8000-000000000001', 1),
  ('9f0f0002-0000-4000-8000-000000000002', 'Nguyễn Minh Khôi', '0900000001', NULL, 0,
   NULL, '45 Nguyễn Thị Minh Khai', '2019-09-03', '2026-05-01 08:10+07', '2026-05-01 08:10+07',
   false, 0, 1, 'acc00000-0000-4000-8000-000000000001', '9a710002-0000-4000-8000-000000000002', 1)
ON CONFLICT DO NOTHING;

-- Medicines
INSERT INTO medicine (medicine_id, medicine_name, price, quantity, unit, created_at, last_modified_at, deleted) VALUES
  (1, 'Paracetamol 500mg', 1000, 5000, 4, '2026-05-01 08:00+07', '2026-05-01 08:00+07', false),
  (2, 'Amoxicillin 500mg', 2500, 3000, 5, '2026-05-01 08:00+07', '2026-05-01 08:00+07', false),
  (3, 'Loratadin 10mg', 1500, 2000, 4, '2026-05-01 08:00+07', '2026-05-01 08:00+07', false),
  (4, 'Omeprazol 20mg', 3000, 2000, 5, '2026-05-01 08:00+07', '2026-05-01 08:00+07', false),
  (5, 'Vitamin C 500mg', 800, 4000, 4, '2026-05-01 08:00+07', '2026-05-01 08:00+07', false)
ON CONFLICT DO NOTHING;

-- Visit plan: one past examination per row. Doctor, room and session follow the room
-- plan of mock-data-statistics.sql so the schedules never clash with it.
CREATE TEMP TABLE mock_acc_visit (
  n int, record_id uuid, booking_id uuid, profile_id uuid, patient_id uuid,
  doctor_id uuid, room_id int, service_id int, d date, session text, time_id int,
  symptom text, diagnosis text, re_examination_date date
) ON COMMIT DROP;
INSERT INTO mock_acc_visit VALUES
  (1, '3ec00000-0000-4000-8000-000000000001', 'b00c0001-0000-4000-8000-000000000001',
   '9f0f0001-0000-4000-8000-000000000001', '9a710001-0000-4000-8000-000000000001',
   'd0c00000-0000-4000-8000-000000000102', 2, 1, '2026-06-15', 'MORNING', 1,
   'Sốt, ho, đau họng 2 ngày', 'Viêm họng cấp', NULL),
  (2, '3ec00000-0000-4000-8000-000000000002', 'b00c0002-0000-4000-8000-000000000002',
   '9f0f0002-0000-4000-8000-000000000002', '9a710002-0000-4000-8000-000000000002',
   'd0c00000-0000-4000-8000-000000000202', 4, 2, '2026-07-21', 'MORNING', 2,
   'Sốt nhẹ, ho, sổ mũi 3 ngày', 'Viêm mũi họng cấp', NULL),
  (3, '3ec00000-0000-4000-8000-000000000003', 'b00c0003-0000-4000-8000-000000000003',
   '9f0f0001-0000-4000-8000-000000000001', '9a710001-0000-4000-8000-000000000001',
   'd0c00000-0000-4000-8000-000000000301', 5, 3, '2026-08-19', 'AFTERNOON', 5,
   'Đau đầu, hồi hộp khi gắng sức', 'Tăng huyết áp độ 1', '2026-09-19'),
  (4, '3ec00000-0000-4000-8000-000000000004', 'b00c0004-0000-4000-8000-000000000004',
   '9f0f0001-0000-4000-8000-000000000001', '9a710001-0000-4000-8000-000000000001',
   'd0c00000-0000-4000-8000-000000000401', 7, 4, '2026-09-24', 'MORNING', 0,
   'Ngứa, nổi mẩn đỏ hai cánh tay', 'Viêm da dị ứng', '2026-10-08'),
  (5, '3ec00000-0000-4000-8000-000000000005', 'b00c0005-0000-4000-8000-000000000005',
   '9f0f0002-0000-4000-8000-000000000002', '9a710002-0000-4000-8000-000000000002',
   'd0c00000-0000-4000-8000-000000000502', 9, 5, '2026-10-16', 'MORNING', 3,
   'Đau tai phải, sốt nhẹ', 'Viêm tai giữa cấp', '2026-10-23'),
  (6, '3ec00000-0000-4000-8000-000000000006', 'b00c0006-0000-4000-8000-000000000006',
   '9f0f0001-0000-4000-8000-000000000001', '9a710001-0000-4000-8000-000000000001',
   'd0c00000-0000-4000-8000-000000000102', 2, 1, '2026-11-10', 'AFTERNOON', 6,
   'Đau thượng vị, ợ chua sau ăn', 'Viêm dạ dày', '2026-12-10');

ALTER TABLE mock_acc_visit
  ADD COLUMN schedule_id uuid, ADD COLUMN slot_id text, ADD COLUMN exam_at timestamptz;
UPDATE mock_acc_visit
   SET schedule_id = md5('mock-ds|' || doctor_id || '|' || d || '|' || session)::uuid,
       exam_at = ((d + CASE WHEN session = 'MORNING' THEN time '07:30' ELSE time '13:30' END)
                  + (time_id % 4) * interval '30 minutes') AT TIME ZONE 'Asia/Ho_Chi_Minh';
UPDATE mock_acc_visit SET slot_id = time_id || '-' || schedule_id;

INSERT INTO doctor_schedule (doctor_schedule_id, created_date, updated_date, date, day_of_week, deleted,
                             queue_number, schedule_session, schedule_type, slot,
                             doctor_staff_id, medical_service_service_id, room_room_id)
SELECT v.schedule_id, ((v.d - 7) + time '08:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
       ((v.d - 7) + time '08:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
       v.d, extract(isodow FROM v.d)::int, false,
       0, v.session, 'EXAMINATION', 20,
       v.doctor_id, v.service_id, v.room_id
  FROM mock_acc_visit v
ON CONFLICT DO NOTHING;

INSERT INTO time_slot (time_slot_id, created_at, updated_at, current_slot, date, deleted, max_slot,
                       start_number, time_id, doctor_schedule_doctor_schedule_id)
SELECT v.slot_id, ((v.d - 7) + time '08:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
       ((v.d - 7) + time '08:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
       1, v.d, false, 5, (v.time_id % 4) * 5 + 1, v.time_id, v.schedule_id
  FROM mock_acc_visit v
ON CONFLICT DO NOTHING;

INSERT INTO medical_examination_record (medical_examination_record_id, symptom, diagnosis, state, deleted,
                                        created_date, updated_date, re_examination_date,
                                        doctor_schedule_doctor_schedule_id,
                                        patient_patient_id, patient_profile_patient_profile_id)
SELECT v.record_id, v.symptom, v.diagnosis, 2, false,
       v.exam_at, v.exam_at + interval '20 minutes', v.re_examination_date,
       v.schedule_id, v.patient_id, v.profile_id
  FROM mock_acc_visit v
ON CONFLICT DO NOTHING;

-- Bookings made 3 days ahead. Code as the app makes it (first 12 hex digits of the id).
-- No transaction row: neither the bookings list nor the record detail reads one.
INSERT INTO booking (booking_id, booking_code, queue_number, service_price, rated, cancelled, deleted,
                     created_at, updated_at, patient_profile_patient_profile_id, time_slot_time_slot_id,
                     medical_examination_record_id, transaction_transaction_id)
SELECT v.booking_id, upper(left(replace(v.booking_id::text, '-', ''), 12)),
       (v.time_id % 4) * 5 + 1
         + (SELECT count(*) FROM booking b WHERE b.time_slot_time_slot_id = v.slot_id AND b.deleted = false),
       ms.price, false, false, false,
       v.exam_at - interval '3 days', v.exam_at - interval '3 days', v.profile_id, v.slot_id,
       v.record_id, NULL
  FROM mock_acc_visit v
  JOIN medical_service ms ON ms.service_id = v.service_id
ON CONFLICT DO NOTHING;

-- Prescriptions for every visit except the blood pressure check (visit 3).
INSERT INTO prescription (prescription_id, prescription_code, total_cost, created_at, last_modified_at,
                          deleted, medical_examination_record_id)
SELECT p.prescription_id, upper(replace(left(p.prescription_id::text, 13), '-', '')), 0,
       v.exam_at + interval '15 minutes', v.exam_at + interval '15 minutes', false, v.record_id
  FROM (VALUES
    (1, '9e5c0001-0000-4000-8000-000000000001'::uuid),
    (2, '9e5c0002-0000-4000-8000-000000000002'::uuid),
    (4, '9e5c0004-0000-4000-8000-000000000004'::uuid),
    (5, '9e5c0005-0000-4000-8000-000000000005'::uuid),
    (6, '9e5c0006-0000-4000-8000-000000000006'::uuid)
  ) p(n, prescription_id)
  JOIN mock_acc_visit v ON v.n = p.n
ON CONFLICT DO NOTHING;

INSERT INTO prescription_item (prescription_item_id, prescription_code, quantity, price, total_cost,
                               times_per_day, days, quantity_per_time, morning, noon, afternoon, evening,
                               dosage_instruction, created_at, last_modified_at, deleted,
                               medicine_medicine_id, prescription_prescription_id)
SELECT i.item_id, pr.prescription_code, i.quantity, m.price, m.price * i.quantity,
       i.times_per_day, i.days, i.quantity_per_time, i.morning, false, false, i.evening,
       i.note, pr.created_at, pr.created_at, false, i.medicine_id, pr.prescription_id
  FROM (VALUES
    ('17e00000-0000-4000-8000-000000000011'::uuid, '9e5c0001-0000-4000-8000-000000000001'::uuid, 1, 10, 2, 5, 1.0, true, true,
     'Uống sau ăn khi sốt trên 38,5 độ, cách nhau ít nhất 6 giờ'),
    ('17e00000-0000-4000-8000-000000000012'::uuid, '9e5c0001-0000-4000-8000-000000000001'::uuid, 2, 14, 2, 7, 1.0, true, true,
     'Uống sau ăn, dùng đủ 7 ngày'),
    ('17e00000-0000-4000-8000-000000000021'::uuid, '9e5c0002-0000-4000-8000-000000000002'::uuid, 1, 3, 2, 3, 0.5, true, true,
     'Uống nửa viên khi sốt, cách nhau ít nhất 6 giờ'),
    ('17e00000-0000-4000-8000-000000000022'::uuid, '9e5c0002-0000-4000-8000-000000000002'::uuid, 5, 10, 1, 10, 1.0, true, false,
     'Uống sau bữa sáng'),
    ('17e00000-0000-4000-8000-000000000041'::uuid, '9e5c0004-0000-4000-8000-000000000004'::uuid, 3, 7, 1, 7, 1.0, false, true,
     'Uống buổi tối, có thể gây buồn ngủ nhẹ'),
    ('17e00000-0000-4000-8000-000000000051'::uuid, '9e5c0005-0000-4000-8000-000000000005'::uuid, 2, 14, 2, 7, 1.0, true, true,
     'Uống sau ăn, dùng đủ 7 ngày'),
    ('17e00000-0000-4000-8000-000000000052'::uuid, '9e5c0005-0000-4000-8000-000000000005'::uuid, 1, 3, 2, 3, 0.5, true, true,
     'Uống nửa viên khi sốt hoặc đau tai'),
    ('17e00000-0000-4000-8000-000000000061'::uuid, '9e5c0006-0000-4000-8000-000000000006'::uuid, 4, 28, 2, 14, 1.0, true, true,
     'Uống trước ăn sáng và tối 30 phút')
  ) i(item_id, prescription_id, medicine_id, quantity, times_per_day, days, quantity_per_time, morning, evening, note)
  JOIN prescription pr ON pr.prescription_id = i.prescription_id
  JOIN medicine m ON m.medicine_id = i.medicine_id
ON CONFLICT DO NOTHING;

-- Prescription totals from their items, as the app keeps them.
UPDATE prescription pr
   SET total_cost = t.total
  FROM (SELECT prescription_prescription_id AS id, sum(total_cost)::float8 AS total
          FROM prescription_item WHERE deleted = false GROUP BY prescription_prescription_id) t
 WHERE t.id = pr.prescription_id
   AND pr.prescription_id::text LIKE '9e5c000_-0000-4000-8000-00000000000_'
   AND pr.total_cost <> t.total;

-- Bump the medicine sequence past the explicit ids so the app can keep inserting.
SELECT setval(pg_get_serial_sequence('medicine', 'medicine_id'), (SELECT max(medicine_id) FROM medicine));

COMMIT;
