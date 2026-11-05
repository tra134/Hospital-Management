-- =============================================================================
-- Database Integration Tests - Hospital Management Backend
-- Database: PostgreSQL 16 (hospital_management)
-- Run: psql -U postgres -d hospital_management -f test/db_test/test_db.sql
-- =============================================================================

-- Setup: Show current state
SELECT '--- Database Info ---' AS info;
SELECT current_database(), current_user;
SELECT version();

-- =============================================================================
-- TEST GROUP 1: Schema Verification
-- =============================================================================
SELECT '';
SELECT '=== TEST GROUP 1: Schema Verification ===' AS test_group;

-- 1.1: Verify all expected tables exist
SELECT '1.1 Table existence check' AS test_name;
SELECT table_name,
       CASE WHEN table_name IS NOT NULL THEN 'EXISTS' ELSE 'MISSING' END AS status
FROM information_schema.tables
WHERE table_schema = 'public'
  AND table_name IN (
      'account', 'patient_profile', 'otp', 'device',
      'booking', 'medical_examination_record', 'transaction',
      'department', 'doctor', 'doctor_schedule',
      'medicine_reminder', 'notification', 'hospital_admission'
  )
ORDER BY table_name;

-- 1.2: Check for missing tables
SELECT '1.2 Missing tables (should be 0)' AS test_name;
SELECT COUNT(*) AS missing_count
FROM (VALUES ('account'), ('patient_profile'), ('otp'), ('device'))
     AS expected(table_name)
LEFT JOIN information_schema.tables t
    ON t.table_name = expected.table_name AND t.table_schema = 'public'
WHERE t.table_name IS NULL;

-- 1.3: Verify account table columns
SELECT '1.3 Account table columns' AS test_name;
SELECT column_name, data_type, is_nullable
FROM information_schema.columns
WHERE table_name = 'account' AND table_schema = 'public'
ORDER BY ordinal_position;

-- =============================================================================
-- TEST GROUP 2: Account Data Tests
-- =============================================================================
SELECT '';
SELECT '=== TEST GROUP 2: Account Data Tests ===' AS test_group;

-- 2.1: Count accounts
SELECT '2.1 Total accounts' AS test_name,
       COUNT(*) AS total_accounts
FROM account;

-- 2.2: Check password hashing (should be BCrypt $2a$ or $2b$)
SELECT '2.2 Password hashing check' AS test_name,
       COUNT(*) AS accounts_with_bcrypt,
       CASE WHEN COUNT(*) = (SELECT COUNT(*) FROM account)
            THEN 'PASS' ELSE 'FAIL' END AS status
FROM account
WHERE password LIKE '$2a$%' OR password LIKE '$2b$%';

-- 2.3: Check account roles
SELECT '2.3 Account roles distribution' AS test_name,
       role, COUNT(*) AS count
FROM account
GROUP BY role;

-- 2.4: Verify deleted flag
SELECT '2.4 Non-deleted accounts' AS test_name,
       COUNT(*) AS active_accounts
FROM account
WHERE deleted = false;

-- =============================================================================
-- TEST GROUP 3: OTP Table Tests
-- =============================================================================
SELECT '';
SELECT '=== TEST GROUP 3: OTP Table Tests ===' AS test_group;

-- 3.1: OTP table structure
SELECT '3.1 OTP columns' AS test_name;
SELECT column_name, data_type
FROM information_schema.columns
WHERE table_name = 'otp' AND table_schema = 'public'
ORDER BY ordinal_position;

-- 3.2: Active OTPs
SELECT '3.2 Active OTPs' AS test_name,
       COUNT(*) AS active_otp_count
FROM otp
WHERE expired_at > NOW();

-- =============================================================================
-- TEST GROUP 4: Patient Profile Tests
-- =============================================================================
SELECT '';
SELECT '=== TEST GROUP 4: Patient Profile Tests ===' AS test_group;

-- 4.1: Patient profiles per account
SELECT '4.1 Patient profiles per account' AS test_name,
       a.user_id, a.phone_number,
       COUNT(pp.patient_profile_id) AS profile_count
FROM account a
LEFT JOIN patient_profile pp ON pp.account_id = a.account_id
WHERE a.deleted = false
GROUP BY a.user_id, a.phone_number
ORDER BY profile_count DESC;

-- 4.2: Patient profile completeness
SELECT '4.2 Profile completeness' AS test_name,
       full_name,
       CASE WHEN date_of_birth IS NOT NULL THEN 'Y' ELSE 'N' END AS has_dob,
       CASE WHEN gender IS NOT NULL THEN 'Y' ELSE 'N' END AS has_gender,
       CASE WHEN phone IS NOT NULL THEN 'Y' ELSE 'N' END AS has_phone,
       deleted
FROM patient_profile
ORDER BY full_name;

-- =============================================================================
-- TEST GROUP 5: Device Tests
-- =============================================================================
SELECT '';
SELECT '=== TEST GROUP 5: Device Tests ===' AS test_group;

-- 5.1: Devices per account
SELECT '5.1 Devices per account' AS test_name,
       a.phone_number,
       COUNT(d.device_id) AS device_count
FROM account a
LEFT JOIN device d ON d.account_id = a.account_id
WHERE a.deleted = false
GROUP BY a.phone_number;

-- 5.2: Device details
SELECT '5.2 Device details' AS test_name,
       device_id, device_name, platform, is_active, last_accessed_at
FROM device
ORDER BY last_accessed_at DESC
LIMIT 10;

-- =============================================================================
-- TEST GROUP 6: Foreign Key Integrity
-- =============================================================================
SELECT '';
SELECT '=== TEST GROUP 6: Foreign Key Integrity ===' AS test_group;

-- 6.1: Orphaned patient profiles (no matching account)
SELECT '6.1 Orphaned patient profiles' AS test_name,
       COUNT(*) AS orphaned_count,
       CASE WHEN COUNT(*) = 0 THEN 'PASS' ELSE 'FAIL' END AS status
FROM patient_profile pp
LEFT JOIN account a ON a.account_id = pp.account_id
WHERE a.account_id IS NULL;

-- 6.2: Orphaned devices (no matching account)
SELECT '6.2 Orphaned devices' AS test_name,
       COUNT(*) AS orphaned_count,
       CASE WHEN COUNT(*) = 0 THEN 'PASS' ELSE 'FAIL' END AS status
FROM device d
LEFT JOIN account a ON a.account_id = d.account_id
WHERE a.account_id IS NULL;

-- 6.3: Orphaned OTPs (no matching account)
SELECT '6.3 Orphaned OTPs' AS test_name,
       COUNT(*) AS orphaned_count,
       CASE WHEN COUNT(*) = 0 THEN 'PASS' ELSE 'FAIL' END AS status
FROM otp o
LEFT JOIN account a ON a.account_id = o.account_id
WHERE a.account_id IS NULL;

-- =============================================================================
-- TEST GROUP 7: Flyway Migration Status
-- =============================================================================
SELECT '';
SELECT '=== TEST GROUP 7: Flyway Migration Status ===' AS test_group;

-- 7.1: Check flyway_schema_history table
SELECT '7.1 Migration history' AS test_name,
       installed_rank, version, description, type, success
FROM flyway_schema_history
ORDER BY installed_rank;

-- =============================================================================
-- CLEANUP: Show summary
-- =============================================================================
SELECT '';
SELECT '=== SUMMARY ===' AS test_name;
SELECT
    (SELECT COUNT(*) FROM account WHERE deleted = false) AS active_accounts,
    (SELECT COUNT(*) FROM patient_profile WHERE deleted = false) AS active_profiles,
    (SELECT COUNT(*) FROM device) AS total_devices,
    (SELECT COUNT(*) FROM otp WHERE expired_at > NOW()) AS active_otps;
