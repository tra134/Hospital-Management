-- =============================================================================
-- STATISTICS MOCK DATA FOR LOCAL THROWAWAY DATABASES ONLY.
-- NEVER run this against Supabase, staging or production databases.
--
-- Fills the admin statistics screen (/api/admin/statistics/**) with bookings,
-- payments, examination records, ratings and a few inpatient advance fees over
-- the last 90 days. All patient names, phone and identity numbers are invented.
--
-- Requires tests/db/mock-data.sql to be loaded first (departments 1-8, their
-- examination services, rooms 1-13 and the 20 mock doctors).
--
-- Usage (schema must already exist, e.g. created by Hibernate ddl-auto):
--   docker exec -i <local-pg-container> psql -v ON_ERROR_STOP=1 -U <user> -d <db> < tests/db/mock-data.sql
--   docker exec -i <local-pg-container> psql -v ON_ERROR_STOP=1 -U <user> -d <db> < tests/db/mock-data-statistics.sql
--
-- Dates are relative to the current date in Asia/Ho_Chi_Minh, so the data stays
-- "recent". Every booking is keyed by (created date, n) and every id is the md5 of
-- a stable key, so re-running is idempotent (ON CONFLICT DO NOTHING plus skipping
-- bookings that already exist); re-running on a later day only adds the new days.
-- Bookings whose creation time is still later today are left for a later run.
--
-- Ordinal enums (no @Enumerated): transactions.status 0 PENDING 1 SUCCESS 2 FAILED;
-- transactions.payment_type 0 BOOKING 1 MEDICAL_TEST 4 ADVANCE_FEE;
-- medical_examination_record.state 0 WAITING 1 PROCESSING 2 DONE; gender 0 MALE 1 FEMALE.
-- payment_method is a plain string; the app stores 'VNPAY', 'MOMO', 'WALLET', 'CASH'.
-- =============================================================================

BEGIN;

-- Patients (40) with one profile each. Even numbers male, odd numbers female.
INSERT INTO patient (patient_id, patient_code, full_name, phone_number, identity_number,
                     date_of_birth, gender, created_at, last_modified_at, deleted)
SELECT x.id, 'BN' || upper(left(x.id::text, 8)),
       (ARRAY['Nguyễn','Trần','Lê','Phạm','Hoàng','Huỳnh','Phan','Vũ',
              'Võ','Đặng','Bùi','Đỗ','Hồ','Ngô','Dương','Lý'])[g % 16 + 1] || ' ' ||
       CASE WHEN g % 2 = 0
            THEN (ARRAY['Văn Hùng','Minh Tuấn','Quốc Khánh','Đức Anh','Hoàng Long',
                        'Thanh Sơn','Văn Đạt','Gia Bảo','Hữu Phước','Công Thành'])[(g / 2) % 10 + 1]
            ELSE (ARRAY['Thị Mai','Ngọc Ánh','Thu Trang','Thị Hồng','Phương Linh',
                        'Bảo Ngọc','Thị Yến','Khánh Vy','Minh Thư','Thị Lan'])[(g / 2) % 10 + 1] END,
       '0938' || lpad(g::text, 6, '0'),
       '0790' || lpad((10000000 + g * 104729)::text, 8, '0'),
       date '1950-01-01' + (g * 2903) % 25500,
       g % 2, now() - interval '120 days', now() - interval '120 days', false
  FROM generate_series(1, 40) g
 CROSS JOIN LATERAL (SELECT md5('mock-stat-patient|' || g)::uuid AS id) x
ON CONFLICT DO NOTHING;

INSERT INTO patient_profile (patient_profile_id, full_name, phone_number, gender, identity_number,
                             street_name, date_of_birth, created_at, last_modified_at, deleted,
                             ward_ward_id, patient_patient_id, nation_nation_id)
SELECT md5('mock-stat-profile|' || g)::uuid, p.full_name, p.phone_number, p.gender, p.identity_number,
       (g * 7 % 200 + 1) || ' ' || (ARRAY['Nguyễn Trãi','Lê Lợi','Trần Hưng Đạo','Cách Mạng Tháng Tám',
                                          'Hai Bà Trưng','Điện Biên Phủ'])[g % 6 + 1],
       p.date_of_birth, p.created_at, p.created_at, false,
       g * 5 % 237 + 1, p.patient_id, (ARRAY[1,1,1,1,1,1,2,4,5,6])[g % 10 + 1]
  FROM generate_series(1, 40) g
  JOIN patient p ON p.patient_id = md5('mock-stat-patient|' || g)::uuid
ON CONFLICT DO NOTHING;

-- Which doctor works in which room. Doctors sharing a room have a fixed session,
-- so generated schedules never clash on room or doctor per (date, session).
CREATE TEMP TABLE mock_stat_doctor (
  department_id int, idx int, doctor_id uuid, room_id int, service_id int, price numeric, fixed_session text
) ON COMMIT DROP;
INSERT INTO mock_stat_doctor
SELECT v.department_id, v.idx, v.doctor_id, v.room_id, ms.service_id, ms.price::numeric, v.fixed_session
  FROM (VALUES
    (1, 0, '11111111-1111-1111-1111-111111111111'::uuid,  1, 'MORNING'),
    (1, 1, 'd0c00000-0000-4000-8000-000000000102'::uuid,  2, NULL),
    (1, 2, 'd0c00000-0000-4000-8000-000000000103'::uuid,  1, 'AFTERNOON'),
    (2, 0, 'd0c00000-0000-4000-8000-000000000201'::uuid,  3, 'MORNING'),
    (2, 1, 'd0c00000-0000-4000-8000-000000000202'::uuid,  4, NULL),
    (2, 2, 'd0c00000-0000-4000-8000-000000000203'::uuid,  3, 'AFTERNOON'),
    (3, 0, 'd0c00000-0000-4000-8000-000000000301'::uuid,  5, NULL),
    (3, 1, 'd0c00000-0000-4000-8000-000000000302'::uuid,  6, NULL),
    (4, 0, 'd0c00000-0000-4000-8000-000000000401'::uuid,  7, 'MORNING'),
    (4, 1, 'd0c00000-0000-4000-8000-000000000402'::uuid,  7, 'AFTERNOON'),
    (5, 0, 'd0c00000-0000-4000-8000-000000000501'::uuid,  8, 'MORNING'),
    (5, 1, 'd0c00000-0000-4000-8000-000000000502'::uuid,  9, NULL),
    (5, 2, 'd0c00000-0000-4000-8000-000000000503'::uuid,  8, 'AFTERNOON'),
    (6, 0, 'd0c00000-0000-4000-8000-000000000601'::uuid, 10, 'MORNING'),
    (6, 1, 'd0c00000-0000-4000-8000-000000000602'::uuid, 10, 'AFTERNOON'),
    (7, 0, 'd0c00000-0000-4000-8000-000000000701'::uuid, 11, 'MORNING'),
    (7, 1, 'd0c00000-0000-4000-8000-000000000702'::uuid, 12, NULL),
    (7, 2, 'd0c00000-0000-4000-8000-000000000703'::uuid, 11, 'AFTERNOON'),
    (8, 0, 'd0c00000-0000-4000-8000-000000000801'::uuid, 13, 'MORNING'),
    (8, 1, 'd0c00000-0000-4000-8000-000000000802'::uuid, 13, 'AFTERNOON')
  ) v(department_id, idx, doctor_id, room_id, fixed_session)
  JOIN staff s ON s.staff_id = v.doctor_id AND s.deleted = false AND s.department_department_id = v.department_id
  JOIN room r ON r.room_id = v.room_id AND r.department_department_id = v.department_id
  JOIN medical_service ms ON ms.service_id = r.medical_service_service_id;

-- Booking plan: 2-4 bookings per day (1 on Sundays) created over the last 90 days.
-- Each md5 byte drives one choice:
--   0 department (weighted)  1 payment method   2 days booked ahead   3 outcome
--   4,5 time of day          6 doctor           7 session             8 time slot
--   9 bank / MoMo id         10 exam state today, symptom   11 rated   12 rating point
--   13 review                14 has a medical test           15 test price and method
-- Outcomes: ~4% FAILED and ~2% PENDING online payments (booking soft-deleted, as the app
-- does), ~2% cancelled after payment, the rest examined. CASH is paid at the counter on
-- the day, so it never fails.
CREATE TEMP TABLE mock_stat_booking ON COMMIT DROP AS
WITH keys AS (
  SELECT t.today, t.today - 89 + i AS c, n
    FROM (SELECT (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS today) t
   CROSS JOIN generate_series(0, 89) i
   CROSS JOIN generate_series(1, 4) n
   WHERE n <= CASE WHEN extract(isodow FROM t.today - 89 + i) = 7 THEN 1
                   ELSE 2 + get_byte(decode(md5('mock-stat-day|' || to_char(t.today - 89 + i, 'YYYY-MM-DD')), 'hex'), 0) % 3 END
), hashed AS (
  SELECT k.*, to_char(k.c, 'YYYY-MM-DD') || '|' || k.n AS key,
         decode(md5('mock-stat|' || to_char(k.c, 'YYYY-MM-DD') || '|' || k.n), 'hex') AS h
    FROM keys k
), picked AS (
  SELECT x.*,
         CASE WHEN get_byte(x.h, 0) % 100 < 25 THEN 1
              WHEN get_byte(x.h, 0) % 100 < 45 THEN 2
              WHEN get_byte(x.h, 0) % 100 < 60 THEN 3
              WHEN get_byte(x.h, 0) % 100 < 72 THEN 7
              WHEN get_byte(x.h, 0) % 100 < 82 THEN 5
              WHEN get_byte(x.h, 0) % 100 < 90 THEN 4
              WHEN get_byte(x.h, 0) % 100 < 96 THEN 6
              ELSE 8 END AS department_id,
         CASE WHEN get_byte(x.h, 1) % 100 < 35 THEN 'VNPAY'
              WHEN get_byte(x.h, 1) % 100 < 60 THEN 'MOMO'
              WHEN get_byte(x.h, 1) % 100 < 75 THEN 'WALLET'
              ELSE 'CASH' END AS payment_method
    FROM hashed x
), dated AS (
  SELECT p.*,
         least(p.c + CASE WHEN p.payment_method = 'CASH' THEN 0 ELSE get_byte(p.h, 2) % 4 END, p.today) AS a,
         CASE WHEN p.payment_method <> 'CASH' AND get_byte(p.h, 3) % 100 < 4 THEN 'FAILED'
              WHEN p.payment_method <> 'CASH' AND get_byte(p.h, 3) % 100 < 6 THEN 'PENDING'
              WHEN get_byte(p.h, 3) % 100 < 8 THEN 'CANCELLED'
              ELSE 'NORMAL' END AS outcome
    FROM picked p
), doctor_pick AS (
  SELECT d.key, md.doctor_id, md.room_id, md.service_id, md.price, md.fixed_session,
         row_number() OVER (PARTITION BY d.key ORDER BY md.idx) - 1 AS rn,
         count(*) OVER (PARTITION BY d.key) AS cnt
    FROM dated d
    JOIN mock_stat_doctor md ON md.department_id = d.department_id
     AND (extract(isodow FROM d.a) <> 7 OR md.fixed_session IS DISTINCT FROM 'AFTERNOON')
), doctored AS (
  SELECT d.*, dp.doctor_id, dp.room_id, dp.service_id, dp.price,
         coalesce(dp.fixed_session,
                  CASE WHEN extract(isodow FROM d.a) = 7 OR get_byte(d.h, 7) % 2 = 0
                       THEN 'MORNING' ELSE 'AFTERNOON' END) AS session
    FROM dated d
    JOIN doctor_pick dp ON dp.key = d.key AND dp.rn = get_byte(d.h, 6) % dp.cnt
), timed AS (
  SELECT d.*,
         md5('mock-ds|' || d.doctor_id || '|' || d.a || '|' || d.session)::uuid AS schedule_id,
         CASE WHEN d.session = 'MORNING' THEN 0 ELSE 4 END + get_byte(d.h, 8) % 4 AS time_id,
         (((d.c - date '2000-01-01') * 5 + d.n) % 40 + 1) AS patient_no,
         -- Local 07:00-21:59 when booked ahead, shortly before the session when booked on the day.
         ((d.c + CASE WHEN d.a > d.c THEN time '07:00' + ((get_byte(d.h, 4) * 256 + get_byte(d.h, 5)) % 900) * interval '1 minute'
                      WHEN d.session = 'MORNING' THEN time '07:00' + (get_byte(d.h, 4) % 120) * interval '1 minute'
                      ELSE time '12:00' + (get_byte(d.h, 4) % 120) * interval '1 minute' END)
          AT TIME ZONE 'Asia/Ho_Chi_Minh') AS created_at
    FROM doctored d
)
SELECT t.*,
       t.time_id || '-' || t.schedule_id AS slot_id,
       md5('mock-stat-profile|' || t.patient_no)::uuid AS patient_profile_id,
       md5('mock-stat-patient|' || t.patient_no)::uuid AS patient_id,
       md5('mock-stat-booking|' || t.key)::uuid AS booking_id,
       md5('mock-stat-tx|' || t.key)::uuid AS transaction_id,
       md5('mock-stat-mer|' || t.key)::uuid AS record_id,
       md5('mock-stat-test|' || t.key)::uuid AS test_transaction_id,
       md5('mock-stat-rating|' || t.key)::uuid AS rating_id,
       least(((t.a + CASE WHEN t.session = 'MORNING' THEN time '07:30' ELSE time '13:30' END)
               + (t.time_id % 4) * interval '30 minutes') AT TIME ZONE 'Asia/Ho_Chi_Minh', now()) AS exam_at,
       (t.outcome = 'NORMAL' AND t.a < t.today AND get_byte(t.h, 11) % 100 < 40) AS rated,
       (t.outcome = 'NORMAL' AND t.a < t.today AND get_byte(t.h, 14) % 100 < 30) AS has_test,
       -1 AS queue_number
  FROM timed t
 WHERE t.created_at <= now();

-- Skip bookings loaded by an earlier run.
DELETE FROM mock_stat_booking p WHERE EXISTS (SELECT 1 FROM booking b WHERE b.booking_id = p.booking_id);

-- Past (and today's) examination schedules, same id scheme as tests/db/mock-data.sql.
-- Schedules that would clash with an existing one are skipped, with their bookings.
INSERT INTO doctor_schedule (doctor_schedule_id, created_date, updated_date, date, day_of_week, deleted,
                             queue_number, schedule_session, schedule_type, slot,
                             doctor_staff_id, medical_service_service_id, room_room_id)
SELECT DISTINCT ON (p.schedule_id)
       p.schedule_id, ((p.a - 7) + time '08:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
       ((p.a - 7) + time '08:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
       p.a, extract(isodow FROM p.a)::int, false,
       0, p.session, 'EXAMINATION', 20,
       p.doctor_id, p.service_id, p.room_id
  FROM mock_stat_booking p
 WHERE NOT EXISTS (SELECT 1 FROM doctor_schedule ds
                    WHERE ds.deleted = false AND ds.date = p.a AND ds.schedule_session = p.session
                      AND ds.doctor_schedule_id <> p.schedule_id
                      AND (ds.room_room_id = p.room_id OR ds.doctor_staff_id = p.doctor_id))
 ORDER BY p.schedule_id
ON CONFLICT DO NOTHING;

DELETE FROM mock_stat_booking p
 WHERE NOT EXISTS (SELECT 1 FROM doctor_schedule ds WHERE ds.doctor_schedule_id = p.schedule_id);

-- Time slots with the id scheme of tests/db/mock-data.sql. Today's schedules get all 4
-- slots (the counter can still book them); past schedules only the slots that were booked,
-- to keep the row count down. current_slot is set at the end.
INSERT INTO time_slot (time_slot_id, created_at, updated_at, current_slot, date, deleted, max_slot,
                       start_number, time_id, doctor_schedule_doctor_schedule_id)
SELECT g || '-' || s.schedule_id,
       ((s.a - 7) + time '08:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
       ((s.a - 7) + time '08:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
       0, s.a, false, 5, (g % 4) * 5 + 1, g, s.schedule_id
  FROM (SELECT DISTINCT schedule_id, a, session, today FROM mock_stat_booking) s
 CROSS JOIN LATERAL generate_series(CASE WHEN s.session = 'MORNING' THEN 0 ELSE 4 END,
                                    CASE WHEN s.session = 'MORNING' THEN 3 ELSE 7 END) g
 WHERE s.a = s.today
    OR EXISTS (SELECT 1 FROM mock_stat_booking p WHERE p.slot_id = g || '-' || s.schedule_id)
ON CONFLICT DO NOTHING;

-- Queue numbers for paid bookings: slot start + bookings already in the slot + order of creation.
UPDATE mock_stat_booking b
   SET queue_number = q.queue_number
  FROM (SELECT p.key,
               (p.time_id % 4) * 5 + 1 + coalesce(e.cnt, 0)
                 + row_number() OVER (PARTITION BY p.slot_id ORDER BY p.created_at, p.key) - 1 AS queue_number
          FROM mock_stat_booking p
          LEFT JOIN (SELECT time_slot_time_slot_id, count(*) AS cnt FROM booking
                      WHERE deleted = false GROUP BY time_slot_time_slot_id) e
            ON e.time_slot_time_slot_id = p.slot_id
         WHERE p.outcome IN ('NORMAL', 'CANCELLED')) q
 WHERE q.key = b.key;

-- Examination records: DONE for past days, WAITING or PROCESSING for today.
INSERT INTO medical_examination_record (medical_examination_record_id, symptom, diagnosis, state, deleted,
                                        created_date, updated_date, doctor_schedule_doctor_schedule_id,
                                        patient_patient_id, patient_profile_patient_profile_id)
SELECT p.record_id,
       (ARRAY['Đau thượng vị, ợ chua sau ăn', 'Mệt mỏi, khát nước, tiểu nhiều',
              'Sốt, ho, chảy nước mũi 3 ngày', 'Tiêu chảy, nôn',
              'Hồi hộp, đánh trống ngực', 'Đau đầu, huyết áp cao',
              'Nổi mụn viêm vùng mặt', 'Ngứa, nổi mẩn đỏ',
              'Nghẹt mũi, đau nhức vùng mặt', 'Đau họng, nuốt vướng',
              'Mắt đỏ, cộm, chảy ghèn', 'Nhìn mờ khi nhìn xa',
              'Khám thai định kỳ', 'Đau bụng dưới, khí hư bất thường',
              'Đau răng khi ăn đồ lạnh', 'Chảy máu chân răng'])[(p.department_id - 1) * 2 + get_byte(p.h, 10) % 2 + 1],
       CASE WHEN p.a < p.today THEN
       (ARRAY['Viêm dạ dày', 'Theo dõi đái tháo đường type 2',
              'Viêm hô hấp trên', 'Viêm dạ dày ruột cấp',
              'Rối loạn nhịp tim', 'Tăng huyết áp độ 1',
              'Mụn trứng cá', 'Viêm da cơ địa',
              'Viêm xoang cấp', 'Viêm họng cấp',
              'Viêm kết mạc', 'Cận thị',
              'Thai kỳ bình thường', 'Viêm âm đạo',
              'Sâu răng', 'Viêm nướu'])[(p.department_id - 1) * 2 + get_byte(p.h, 10) % 2 + 1] END,
       CASE WHEN p.a < p.today THEN 2 WHEN get_byte(p.h, 10) % 3 = 0 THEN 1 ELSE 0 END,
       false, p.exam_at,
       CASE WHEN p.a < p.today THEN p.exam_at + interval '20 minutes' ELSE p.exam_at END,
       p.schedule_id, p.patient_id, p.patient_profile_id
  FROM mock_stat_booking p
 WHERE p.outcome = 'NORMAL'
ON CONFLICT DO NOTHING;

-- One BOOKING transaction per booking. Online fee 15 000 (Fee.VNPAY/MOMO_BOOKING_FEE),
-- wallet 0, counter cash has no fee, as in BookingServicesImpl.
INSERT INTO transactions (transaction_id, amount, fee, status, created_at, last_modified_at, deleted,
                          bank_code, payment_method, momo_transaction_id, payment_type)
SELECT p.transaction_id, p.price,
       CASE p.payment_method WHEN 'CASH' THEN NULL WHEN 'WALLET' THEN 0 ELSE 15000 END,
       CASE p.outcome WHEN 'PENDING' THEN 0 WHEN 'FAILED' THEN 2 ELSE 1 END,
       p.created_at,
       p.created_at + CASE WHEN p.outcome = 'PENDING' THEN interval '0' ELSE interval '2 minutes' END,
       false,
       CASE WHEN p.outcome IN ('FAILED', 'PENDING') THEN NULL
            WHEN p.payment_method = 'VNPAY' THEN (ARRAY['NCB','VCB','TCB','BIDV','ACB'])[get_byte(p.h, 9) % 5 + 1]
            WHEN p.payment_method = 'MOMO' THEN 'MOMO' END,
       p.payment_method,
       CASE WHEN p.payment_method = 'MOMO' AND p.outcome NOT IN ('FAILED', 'PENDING')
            THEN (4000000000 + get_byte(p.h, 9) * 65536 + get_byte(p.h, 10) * 256 + get_byte(p.h, 11))::text END,
       0
  FROM mock_stat_booking p
ON CONFLICT DO NOTHING;

-- Bookings. Unpaid ones stay soft-deleted with queue number -1, as the app leaves them.
INSERT INTO booking (booking_id, booking_code, queue_number, service_price, rated, cancelled, deleted,
                     created_at, updated_at, patient_profile_patient_profile_id, time_slot_time_slot_id,
                     medical_examination_record_id, transaction_transaction_id)
SELECT p.booking_id, upper(left(replace(p.booking_id::text, '-', ''), 12)), p.queue_number, p.price,
       p.rated, p.outcome = 'CANCELLED', p.outcome IN ('FAILED', 'PENDING'),
       p.created_at, p.created_at, p.patient_profile_id, p.slot_id,
       CASE WHEN p.outcome = 'NORMAL' THEN p.record_id END, p.transaction_id
  FROM mock_stat_booking p
ON CONFLICT DO NOTHING;

-- Medical tests paid after ~30% of past examinations (transaction only, no medical_test row).
-- Half at the cashier in cash; online fee 1 500 (Fee.*_MEDICAL_TEST_FEE).
INSERT INTO transactions (transaction_id, amount, fee, status, created_at, last_modified_at, deleted,
                          bank_code, payment_method, momo_transaction_id, payment_type)
SELECT p.test_transaction_id, x.amount,
       CASE x.method WHEN 'CASH' THEN NULL WHEN 'WALLET' THEN 0 ELSE 1500 END,
       1, p.exam_at + interval '50 minutes', p.exam_at + interval '52 minutes', false,
       CASE x.method WHEN 'VNPAY' THEN (ARRAY['NCB','VCB','TCB','BIDV','ACB'])[get_byte(p.h, 9) % 5 + 1]
                     WHEN 'MOMO' THEN 'MOMO' END,
       x.method,
       CASE WHEN x.method = 'MOMO'
            THEN (4100000000 + get_byte(p.h, 9) * 65536 + get_byte(p.h, 12) * 256 + get_byte(p.h, 13))::text END,
       1
  FROM mock_stat_booking p
 CROSS JOIN LATERAL (
       SELECT (ARRAY[80000, 120000, 150000, 250000, 450000])[get_byte(p.h, 15) % 5 + 1] AS amount,
              CASE WHEN (get_byte(p.h, 15) / 5) % 20 < 10 THEN 'CASH'
                   WHEN (get_byte(p.h, 15) / 5) % 20 < 14 THEN 'VNPAY'
                   WHEN (get_byte(p.h, 15) / 5) % 20 < 17 THEN 'MOMO'
                   ELSE 'WALLET' END AS method) x
 WHERE p.has_test
ON CONFLICT DO NOTHING;

-- Ratings for ~40% of past examinations. staff.rating is left as set by mock-data.sql.
INSERT INTO rating (rating_id, review, rating_point, created_at, deleted,
                    patient_patient_id, doctor_staff_id, booking_id)
SELECT p.rating_id,
       CASE WHEN x.point = 3 THEN 'Tạm ổn, thời gian chờ hơi lâu.'
            ELSE (ARRAY['Bác sĩ khám kỹ, giải thích dễ hiểu.', 'Bác sĩ thân thiện, tư vấn chu đáo.',
                        'Khám nhanh, đúng giờ hẹn.', 'Rất hài lòng.',
                        'Phòng khám sạch sẽ, nhân viên hỗ trợ tốt.',
                        'Chờ hơi lâu nhưng bác sĩ rất tận tình.'])[get_byte(p.h, 13) % 6 + 1] END,
       x.point, least(p.exam_at + interval '1 day', now()), false,
       p.patient_id, p.doctor_id, p.booking_id
  FROM mock_stat_booking p
 CROSS JOIN LATERAL (SELECT CASE WHEN get_byte(p.h, 12) % 10 < 1 THEN 3
                                 WHEN get_byte(p.h, 12) % 10 < 4 THEN 4 ELSE 5 END AS point) x
 WHERE p.rated
ON CONFLICT DO NOTHING;

-- One deleted rating (fixed id, so re-runs add no more) on a past, unrated examination. Doctor
-- review totals must skip it: a doctor with this rating shows one less than the rating table holds.
INSERT INTO rating (rating_id, review, rating_point, created_at, deleted,
                    patient_patient_id, doctor_staff_id, booking_id)
SELECT md5('mock-stat-rating-deleted')::uuid, 'Đánh giá đã bị xóa, không được tính vào tổng.', 1,
       least(p.exam_at + interval '1 day', now()), true,
       p.patient_id, p.doctor_id, p.booking_id
  FROM mock_stat_booking p
 WHERE p.outcome = 'NORMAL' AND p.a < p.today AND NOT p.rated
 ORDER BY p.booking_id
 LIMIT 1
ON CONFLICT DO NOTHING;

-- Booked count per touched time slot.
UPDATE time_slot ts
   SET current_slot = (SELECT count(*) FROM booking b
                        WHERE b.time_slot_time_slot_id = ts.time_slot_id AND b.deleted = false),
       updated_at = now()
 WHERE ts.time_slot_id IN (SELECT slot_id FROM mock_stat_booking);

-- Inpatient admissions with their 3 000 000 advance fee (Fee.HOSPITAL_ADMISSION_FEE).
-- Linked to a mock examination in that department a few days earlier when one exists.
-- No room, nurse or discharge rows: only the department revenue query reads these.
CREATE TEMP TABLE mock_stat_admission ON COMMIT DROP AS
SELECT v.k, v.department_id, (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date + v.day_offset AS admission_date,
       v.day_offset, v.payment_method, md5('mock-stat-ha|' || v.k)::uuid AS admission_id
  FROM (VALUES (1, 1, -76, 'CASH'), (2, 1, -18, 'VNPAY'),
               (3, 2, -63, 'CASH'), (4, 2,  -4, 'MOMO'),
               (5, 3, -47, 'VNPAY'), (6, 3, -11, 'CASH'),
               (7, 7, -33, 'CASH'), (8, 7,  -2, 'WALLET'),
               (9, 5, -52, 'CASH')) v(k, department_id, day_offset, payment_method);

INSERT INTO hospital_admission (hospital_admission_id, hospital_admission_code, doctor_name, admission_date,
                                diagnosis, symptom, room_fee, debt_fee, paid_fee, total_fee, discharge_fee,
                                state, paid_discharge_fee, created_at, updated_at, deleted,
                                patient_profile_patient_profile_id, doctor_staff_id, department_department_id,
                                medical_examination_record_id)
SELECT ad.admission_id, 'HA' || upper(left(ad.admission_id::text, 13)), hd.full_name, ad.admission_date,
       coalesce(m.diagnosis, 'Theo dõi nội trú'), m.symptom, 0, 0, 3000000, 0, 0,
       CASE WHEN ad.day_offset >= -7 THEN 'BEING_TREATED' ELSE 'DISCHARGED' END,
       ad.day_offset < -7,
       (ad.admission_date + time '10:00') AT TIME ZONE 'Asia/Ho_Chi_Minh',
       (ad.admission_date + time '10:00') AT TIME ZONE 'Asia/Ho_Chi_Minh', false,
       coalesce(m.patient_profile_patient_profile_id, md5('mock-stat-profile|' || (ad.k * 4))::uuid),
       hd.staff_id, ad.department_id, m.medical_examination_record_id
  FROM mock_stat_admission ad
  JOIN LATERAL (SELECT s.staff_id, s.full_name FROM staff s
                 WHERE s.dtype = 'Doctor' AND s.deleted = false AND s.head_of_department
                   AND s.department_department_id = ad.department_id
                 ORDER BY s.staff_id LIMIT 1) hd ON true
  LEFT JOIN LATERAL (
       SELECT mer.medical_examination_record_id, mer.patient_profile_patient_profile_id, mer.diagnosis, mer.symptom
         FROM medical_examination_record mer
         JOIN doctor_schedule ds ON ds.doctor_schedule_id = mer.doctor_schedule_doctor_schedule_id
         JOIN staff s ON s.staff_id = ds.doctor_staff_id
        WHERE s.department_department_id = ad.department_id
          AND mer.deleted = false AND mer.state = 2
          AND ds.date BETWEEN ad.admission_date - 3 AND ad.admission_date
          AND mer.patient_patient_id IN (SELECT md5('mock-stat-patient|' || g)::uuid FROM generate_series(1, 40) g)
          AND NOT EXISTS (SELECT 1 FROM hospital_admission h
                           WHERE h.medical_examination_record_id = mer.medical_examination_record_id)
        ORDER BY ds.date DESC, mer.medical_examination_record_id
        LIMIT 1) m ON true
ON CONFLICT DO NOTHING;

INSERT INTO transactions (transaction_id, amount, fee, status, created_at, last_modified_at, deleted,
                          bank_code, payment_method, payment_type, hospital_admission_hospital_admission_id)
SELECT md5('mock-stat-ha-tx|' || ad.k)::uuid, 3000000,
       CASE ad.payment_method WHEN 'CASH' THEN NULL WHEN 'WALLET' THEN 0 ELSE 1500 END,
       1, ha.created_at + interval '20 minutes', ha.created_at + interval '22 minutes', false,
       CASE ad.payment_method WHEN 'VNPAY' THEN 'VCB' WHEN 'MOMO' THEN 'MOMO' END,
       ad.payment_method, 4, ha.hospital_admission_id
  FROM mock_stat_admission ad
  JOIN hospital_admission ha ON ha.hospital_admission_id = ad.admission_id
ON CONFLICT DO NOTHING;

COMMIT;
