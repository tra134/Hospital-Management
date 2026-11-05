# Hospital Management — Project Plan

> Hospital booking and management system, an improved rebuild of
> [TheDuckHospital](https://github.com/MinhTuMTN/TheDuckHospital), built for an intern/fresher
> portfolio. The local copy at `../TheDuckHospital` is only a reference, and the owner will delete it
> later.
>
> **Agent: read Part A in full and follow it in order. Part B is reference only.**
> Status figures were measured from the working tree on 2026-11-05.

**The scope of this plan is deliberately narrow:**

1. Reorganize the backend so files are grouped by business function.
2. Finish the backend, using TheDuckHospital as a reference to improve on.
3. Make only small improvements along the way (logic corrections, `Date` to `java.time`).

Every larger improvement is postponed and tracked in `work_on_improvement.md` (see A8). Setting up
real external services comes last, with the agent guiding the owner (Phase 5).

---

# Part A — Work plan

## A1. Project summary

**Goal:** a single Spring Boot backend serving one React Native / Expo app (iOS, Android, Web).
It is a layered monolith, not microservices.

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.1.0, Spring Security (JWT), Spring Data JPA |
| Database | PostgreSQL on Supabase. Hibernate `ddl-auto: update` manages the schema; Flyway is disabled |
| Frontend | React Native / Expo, TypeScript, Axios |
| Tests | JUnit 5, Mockito, Testcontainers, k6, shell API tests, Jest |
| CI | GitHub Actions (`.github/workflows/ci.yml`) |
| Integrations | MoMo, VNPay (not configured yet), Firebase, Cloudinary, MS Graph |

**Out of scope for the whole project:** rewriting the UI in another framework, an API Gateway
without microservices, and splitting database replicas by client type.

**Frontend:** not touched by this plan unless the owner asks.

## A2. Current state

| Area | TheDuckHospital | This project | Remaining work |
|---|---|---|---|
| Entities | 40 | 40 | None |
| Enums and constants | 23 | 21 | `ScheduledTask`, `VNPayConfig` (`MomoConfig` is already in `config/`) |
| Repositories | 38 | 26 | 12 missing |
| Service interfaces | 40 | 27 | 13 missing |
| Service implementations | 39 | 26 | 14 missing, plus `MedicalTestServicesImpl`, which is a stub |
| Controllers | 46 | 11 real, 8 empty | 8 to fill, plus about 27 to port |

**Known problems:**

- **The backend does not compile, partly because the owner is still writing some of it.**
  `IMedicineServices`, `IPrescriptionServices` and `IPrescriptionItemServices` are missing, and
  `PaymentServicesImpl` uses a `VNPayConfig` that does not exist yet. More errors may appear once
  these are fixed.
- **`IBookingServices` has no implementation.**
- **The working tree holds uncommitted work** (91 changed entries). The agent may improve it and
  commit it (Phase 0).
- **`server.callback.url` is used by `PaymentServicesImpl` but is not defined in any config file.**
  The app will fail to start until it has a value.
- **`java.util.Date` is in 62 files**, including 22 entities. 48 files use `java.time`, and 11
  files mix both.
- **Two class names are duplicated with different content**, which collides once DTOs are
  grouped: `CompleteMedicalTestRequest` (`doctor/` and `headdoctor/`) and
  `ScheduleRoomHeadDoctorResponse` (`response/` and `response/doctor/`).
- **`HospitalAdmissionInvoiceRequest.java` is a stray file in the repo root.** It differs from the
  copy in `dto/request/nurse/`.
- **Four empty test placeholders** sit in the wrong package, `com.theduckclone.api`.
- **`havent_done.md` is out of date.** For example, it lists `ScheduleDoctorServicesImpl` as
  missing, but that file now exists with 735 lines.
- **`docs/plan.md` is an older, different plan.** Treat this file as the source of truth.
- **`application.yml` holds dummy values, except for PostgreSQL.** Real services are set up in
  Phase 5.

## A3. Rules for this plan

The full rules are in `CLAUDE.md` (A4). These two lists define the scope. They apply to all code,
so the agent may also improve code that is already committed, in new commits.

**Allowed (small improvements):**

- Correct clear logic bugs without changing the API contract: wrong variable, inverted condition,
  off-by-one, missing null check, or the wrong error being thrown.
- Convert `Date` and `Calendar` to `LocalDate` / `LocalDateTime` (Phase 3).
- Fix typos, remove unused imports, and remove redundant code that changes no behavior.
- Add a short `// TODO:` that points to a `work_on_improvement.md` item.

**Not allowed (record in `work_on_improvement.md` instead):** anything in A8, and any change to
architecture, endpoint URLs, JSON contracts, the database schema, dependencies, or security
behavior. If a change is hard to classify, treat it as not allowed and ask.

## A4. Rules and contributor protection (already in place)

These are already in the repo, but not yet committed. Do not recreate or weaken them.

| File or setting | Purpose |
|---|---|
| `CLAUDE.md` | The strict rules. Claude Code loads this automatically |
| `.claude/settings.json` | Turns off Claude Code's co-author and "Generated with" text |
| `.githooks/commit-msg` | Rejects AI attribution and AI author or committer identities |
| `git config core.hooksPath .githooks` | Turns the hook on. This is local, so repeat it on every new clone |

## A5. Target file structure

**Principle:** group by business function first and technical layer second. TheDuckHospital groups
by layer and then by role (`controller/nurse`, `dto/response/admin`), which scatters one feature
such as booking across dozens of folders. Here, everything about booking lives in `booking/`.

### Repository root

```
Hospital_Management/
├── CLAUDE.md, README.md, plan.md
├── havent_done.md, work_on_improvement.md
├── .claude/settings.json
├── .githooks/commit-msg
├── .github/workflows/ci.yml        # update test paths
├── docker-compose.yml, pom.xml
├── backend/
├── frontend/                       # unchanged
├── tests/
│   ├── api/                        # from test/unit_test/
│   ├── db/                         # from test/db_test/
│   └── load/                       # from k6/
└── docs/
    ├── architecture/               # springboot_architecture.png, sequence-diagrams/
    └── trial-and-error/            # from TrialAndError/
```

### Backend

Every module uses the same internal layout, and creates only the folders it needs:

```
backend/src/main/java/com/Hospital/api/
├── HospitalApplication.java
├── common/
│   ├── constant/       # Gender
│   ├── dto/            # GeneralResponse, PaginationResponse
│   ├── exception/      # merges error/ and exception/
│   └── util/           # DateCommon
├── security/           # JWT, filter, SecurityConfig, CorsConfig
├── integration/
│   ├── cloudinary/
│   ├── firebase/
│   └── msgraph/
└── modules/
    └── <module>/
        ├── controller/
        ├── service/
        │   └── impl/
        ├── repository/
        ├── entity/
        ├── constant/
        └── dto/
            ├── request/
            └── response/
```

Role information stays in class names and URLs (`NurseBookingController`), not in folders. Tests
mirror this layout: `backend/src/test/java/com/Hospital/api/modules/<module>/`.

### Module map

Items marked `*` do not exist yet and are written in Phases 1 and 4.

| Module | Entities | Controllers | Services (`I…Services`) | Repositories | Constants |
|---|---|---|---|---|---|
| `account` | Account, Device, TemporaryUser | Auth, DevTest, AccountAdmin* | Account, Device, OTP | Account, Device, TemporaryUser | Role, RoleCommon |
| `staff` | Staff, Doctor, Nurse, Admin, Cashier, Pharmacist, SupportAgent, LaboratoryTechnician | DoctorAdmin, NurseAdmin, StaffAdmin*, Doctor* | Doctor, Nurse, Cashier, Staff*, LaboratoryTechnician* | Staff, Doctor, Nurse, Cashier*, Pharmacist*, LaboratoryTechnician* | Degree, NurseType |
| `patient` | Patient, PatientProfile | PatientProfile, PatientAdmin*, PatientProfileAdmin*, NursePatientProfile* | Patient, PatientProfile* | Patient, PatientProfile | — |
| `organization` | Department, Room, MedicalService | DepartmentAdmin, RoomAdmin, Department*, MedicalServiceAdmin* | Department, Room, MedicalService | Department, Room, MedicalService | RoomType, ServiceType |
| `address` | Province, District, Ward, Nation | Address*, AddressAdmin*, Nation* | Address (impl*), Nation* | Province*, District*, Ward*, Nation* | — |
| `schedule` | DoctorSchedule, NurseSchedule, TimeSlot | DoctorScheduleAdmin, DoctorSchedule, ScheduleHeadDoctor, NurseSchedule, ScheduleHeadNurse*, NurseDoctorSchedule* | ScheduleDoctor, TimeSlot | DoctorSchedule, NurseSchedule, TimeSlot | ScheduleSession, ScheduleType |
| `booking` | Booking | Booking, NurseBooking*, NurseQueueNumberSchedule* | Booking (impl*) | Booking | — |
| `examination` | MedicalExaminationRecord, MedicalTest | MedicalExam, MedicalTest, NurseMedicalExam*, PatientMedicalTest*, MedicalRecord* | MedicalTest (stub), MedicalExam* | MedicalExamination, MedicalTest | MedicalExamState, MedicalTestState |
| `pharmacy` | Medicine, Prescription, PrescriptionItem, MedicineReminder, MedicineReminderDetail | Medicine*, MedicineAdmin*, MedicineReminder* | Medicine*, Prescription*, PrescriptionItem*, MedicineReminder* | Medicine*, Prescription*, PrescriptionItem*, MedicineReminder*, MedicineReminderDetail* | MedicineUnit |
| `inpatient` | HospitalAdmission, HospitalizationDetail, Discharge, TreatmentMedicine | InpatientNurse*, NurseHospitalAdmission* | HospitalAdmission, HospitalizationDetail, Inpatient, Discharge, TreatmentMedicine | HospitalAdmission, HospitalizationDetail, Discharge, TreatmentMedicine | HospitalAdmissionState |
| `payment` | Transaction | Transaction, TransactionAdmin*, CashierPayment*, Wallet* | Payment, Transaction*, Wallet* | Transaction | PaymentMethod, PaymentType, TransactionStatus, Fee |
| `rating` | Rating | Rating | Rating | Rating | — |
| `chat` | Conversation, Message | Chat | Chat | Conversation, Message | ConversationState, MessageDirection |
| `notification` | Notification | Notification | Notification | Notification | NotificationState |
| `statistics` | — | StatisticsAdmin, HomeStatistics* | Statistics* | — | — |

**Other classes:**

| Class | Destination |
|---|---|
| `AccessDeniedException`, `BadRequestException`, `NotFoundException`, `StatusCodeException`, `GlobalExceptionHandler` | `common/exception/` |
| `CloudinaryUploadException`, `ICloudinaryServices`, `CloudinaryServicesImpl` | `integration/cloudinary/` |
| `FirebaseConfig`, `FirebaseFallbackConfig`, `IFirebaseServices`, `FirebaseServicesImpl`, `NoOpFirebaseServicesImpl` | `integration/firebase/` |
| `IMSGraphServices`, `MSGraphServicesImpl` | `integration/msgraph/` |
| `SlotAlreadyBookedException`, `DepartmentQueueManager`, `QueueEventPublisher` | `modules/booking/` (`exception/`, `queue/`) |
| `DuplicatePaymentException`, `MomoConfig`, `VNPayConfig`* | `modules/payment/` (`exception/`, `config/`) |
| Existing `security/` classes, `CorsConfig`* | `security/` |

**Ask before adding:** `HelloController` (a demo endpoint), `UserServices` (check whether
`CustomUserDetailsService` already covers it), `RestExceptionHandler` (overlaps with
`GlobalExceptionHandler`), and `ScheduledTask` (needs a destination chosen once it has been read).

### DTO map

| Module | `dto/request/` | `dto/response/` |
|---|---|---|
| `account` | Login, Register, ChangePassword, CheckAccountExist, ForgetPassword, ForgetPasswordData, RemoteLogout, UpdateDeviceInfo | CheckToken, Device, Account, FilteredAccounts |
| `staff` | CreateStaff, UpdateStaff, DoctorDetails | ActiveDoctor, FilteredActiveDoctors, DoctorItem, HeadDoctor, ActiveNurse |
| `patient` | AddPatientProfile, CreatePatientProfile, FindPatientCode, SendOTPPatientProfile, NurseCreatePatientProfile, NurseUpdatePatientProfile | PatientProfileItem, PatientProfile, Patient, FilteredPatients |
| `organization` | CreateDepartment, UpdateDepartment, CreateRoom, CreateServices, UpdateService | Department, FilteredDepartments, Room, FilteredRooms, MedicalService, FilteredMedicalServices, LabRoom, PaginationRooms |
| `address` | CreateProvince, CreateDistrict, CreateWard | — |
| `schedule` | CreateDoctorSchedule, UpdateDoctorSchedule, CreateExamNurseSchedule, CreateInpatientNurseSchedule, DeleteAllNurseSchedule, ExamNurseScheduleItem | DoctorScheduleItem, DoctorScheduleLists, DoctorSchedule, DoctorScheduleRoom, InvalidDate, ScheduleRoomHeadDoctor (duplicate), ScheduleRoomItem, DateHasInpatientSchedule, ExaminationNurseSchedule, NurseDoctorScheduleItem, NurseScheduleItem |
| `booking` | Booking, NurseCreateBooking, RefundData | AccountBooking, BookingItem, BookingInfo, Booking, CheckBookingRefund, NurseBookingItem, QueueBookingItem (file has no suffix), QueueBooking |
| `examination` | NonPatientMedicalExam, PatientMedicalExam, UpdateMedicalRecord, HistoryMedicalRecord, CreateMedicalTest, CompleteMedicalTest (duplicate), AcceptMedicalTests | MedicalRecordItem, MedicalRecord, MedicalExaminationRecordItem, MedicalTest, MedicalTestResult, PatientMedicalTestDetails, DoctorMedicalTest, MedicalTestRecord |
| `pharmacy` | CreateMedicine, AddMedicine, MedicineReminder, MedicineReminderDetails | PrescriptionItem |
| `inpatient` | CreateTreatmentMedicine, HospitalAdmission, HospitalAdmissionDetails, HospitalAdmissionInvoice, InvoiceDetails, UpdateDailyHospitalAdmissionDetails, UpdateDischargeDetails, UpdateRoomHospitalAdmission | Discharge, DischargeDetails, HospitalAdmission, HospitalizationDetail, InpatientPatient, RoomStatistic, TreatmentMedicine, TreatmentRoomDetails |
| `payment` | Payment, PayMedicalTest, CashierPayment, CheckWalletCode, OpenWallet, TopUpWallet | Payment, BillDetails |
| `rating` | AddRating | RatingItem, Rating |
| `chat` | AcceptConversation, SendMessage | Conversation, Messages |
| `notification` | — | Notification |
| `statistics` | — | BookingStatistics, DepartmentStatistics, PatientStatistics, RatingStatistics |
| `common/dto` | — | GeneralResponse, PaginationResponse |

Names omit the `Request` / `Response` suffix.

If a file on disk is not in these tables, stop and ask where it belongs.

## A6. Phases

Every phase uses the same loop:

1. Propose a batch: list the files and the changes.
2. Wait for the owner's "yes".
3. Make the change.
4. Run the phase's checks and show the output.
5. Ask whether to commit. Push only if the owner asks.

### Phase 0 — Starting point

1. Commit `CLAUDE.md`, `.claude/settings.json`, `.githooks/commit-msg` and this plan.
2. Review the uncommitted work and propose how to split it into small commits. Make small
   improvements under A3 where needed, then commit each group after approval. Do not discard
   anything.
3. Ask the owner which files they are still writing, and do not overwrite those without asking.
4. Ask the owner about the stray root `HospitalAdmissionInvoiceRequest.java`. Show its diff against
   the copy in `dto/request/nurse/`.
5. Add the new items from A8 to `work_on_improvement.md`. Append only, and never write secret values.

**Done when:**

- `git status` shows only files the owner says they are still working on.
- `git config core.hooksPath` prints `.githooks`.

### Phase 1 — Make the backend compile

The owner is still writing some of the missing code, so first ask who will finish each missing
piece. The agent does the pieces the owner hands over, in the current folder layout:

- `IMedicineServices`, `IPrescriptionServices`, `IPrescriptionItemServices`
- Their implementations
- `MedicineRepository`, `PrescriptionRepository`, `PrescriptionItemRepository`
- `VNPayConfig`, with dummy or empty values only. Do not copy keys from TheDuckHospital

If more symbols turn out to be missing, propose them as another batch. The code has to compile
before Phase 2, because the compiler is the main check that moved files are still correct.

**Done when:** `cd backend && ./mvnw test-compile` succeeds. Then run `./mvnw test` and record the
result as the baseline, including any failures that already exist.

### Phase 2 — Restructure (moves only, no logic changes)

1. Root files first, updating test paths in `ci.yml` and any docs or scripts that reference them.
2. Then `common/`, `integration/`, and `security/`.
3. Then one module at a time, each as its own batch and commit, followed by its tests. Suggested
   order: `address`, `rating`, `notification`, `chat`, `organization`, `account`, `staff`, `patient`,
   `schedule`, `booking`, `examination`, `pharmacy`, `inpatient`, `payment`, `statistics`.
4. Move the four empty placeholder tests to `modules/booking` and `modules/payment` under the
   correct package. Do not delete them without approval.
5. Before moving the two duplicated classes, show the owner each pair's diff and usages, then ask
   whether to merge or rename them.

**Things that break when moving:**

- Classes that used same-package access now need imports.
- Wildcard imports (`com.Hospital.api.dto.request.*`) must be expanded.
- One string under `backend/src` holds a fully qualified `com.Hospital.api` name. Search for
  `"[^"]*com\.Hospital\.api` and update it (a compiler will not catch this).
- `HospitalApplication` stays in the root package so component and entity scanning still work.

**Done when:**

- `./mvnw test` matches the Phase 1 baseline after every module.
- `git log --follow` works on a sample of moved files.
- Endpoint URLs are unchanged.
- The old `controller/`, `services/`, `repository/`, `entity/`, `dto/`, `constant/`, `error/`,
  `exception/`, `queue/` and `config/` folders are gone.
- The README's structure section is updated.

### Phase 3 — Small improvements in existing code

This phase covers all existing code, including code that is already committed.

#### Part 1: `Date` to `java.time`

Follow the conversion the owner has already started, such as `Discharge.dischargeDate`:

| Current value | Convert to |
|---|---|
| Calendar date only: `dateOfBirth`, `admissionDate`, schedule `date` | `LocalDate` |
| Date and time: `createdAt`, `lastModifiedAt`, `otpExpiredAt`, `reminderTime` | `LocalDateTime` |

**A timestamp must never become `LocalDate`,** because that would lose the time. OTP expiry and
device tracking, for example, would stop working.

- **Current time:** use `LocalDate.now(ZONE)` / `LocalDateTime.now(ZONE)` with
  `ZoneId.of("Asia/Ho_Chi_Minh")`, as `ScheduleDoctorServicesImpl` already does. Moving this to one
  `Clock` bean is a later improvement.
- **Order:** one module at a time, in this order within it: entities, DTOs, repositories, services,
  controllers.
- **First batch:** the 11 files that mix both types.
- **`DateCommon`:** leave it until nothing calls it, then ask before removing it. Keep its behavior
  the same in any methods converted (start of day, end of day, and so on).
- **JSON:** the output format of a date field is a contract. Before each batch, report any field
  whose JSON format would change (`Date` and `LocalDateTime` can serialize differently) and add
  `@JsonFormat` if needed to keep it the same.
- **Database:** column types must stay as they are. If a change would alter a column type, stop and
  ask.

#### Part 2: Logic review

Go through each module, comparing it with the TheDuckHospital version where one exists. Do not assume
either version is right. The owner's changes may be deliberate fixes, so ask if a difference is
unclear.

Report each suspected bug with its file, line, and the wrong result it causes. Fix those that fit A3,
after approval, and add a unit test when the logic can be tested without new infrastructure. Record
anything larger in `work_on_improvement.md`.

**Done when:**

- `grep -rlE 'java\.util\.(Date|Calendar)' backend/src/main` is empty, except for code where a
  third-party API requires `Date` (list those files and tell the owner why).
- Every module has been reviewed.
- Tests match the baseline, apart from new tests.

### Phase 4 — Finish the backend

Work in dependency order, one module per batch, into the structure from A5:

`address` → `pharmacy` (remainder) → `organization` → `staff` → `patient` → `schedule` → `booking` →
`examination` (including `MedicalTestServicesImpl`) → `payment` → `inpatient` → `account` → `statistics`

TheDuckHospital is a reference to read and improve on, not code to copy unchanged. For each file:

1. Read the TheDuckHospital version and any tests or callers here.
2. Write it for this project, keeping the behavior and endpoint URLs.
3. Use `java.time` from the start.
4. Fix small logic errors under A3, and list each fix in the batch report.
5. Record anything larger in `work_on_improvement.md`, and add a one-line `TODO` in the code.
6. Do not bring over credentials, keys or hard-coded settings. Use dummy config values until Phase 5.

**Known problem to keep in view:** TheDuckHospital was written for SQL Server, so its queries may
contain `FREETEXT` or other SQL Server syntax that fails on Postgres. Do not design a replacement
(see A8). Flag each query that is affected and ask the owner how to handle it for now.

Add unit tests for the new service logic, in the style of the existing `RoomServiceTest`. Tests are
part of the proposed batch.

**Done when:**

- Every empty controller and starred (`*`) item in A5 is implemented or explicitly dropped by the
  owner.
- `./mvnw test` passes, or each remaining failure has been reported to the owner.
- The app starts against a local database (not Supabase) using a profile the owner has approved,
  with `firebase.enabled=false` and dummy values for external services. The auth test script
  passes against it. Features that need a real external service are listed for Phase 5, not faked.
- `docs/architecture/sms-otp-gateway.md` records how TheDuckHospital delivers OTPs through
  `settings.fcm.token` and `TheDuckMobile_SMSOTP`, because Phase 5 needs this after the reference repo
  is gone.
- Nothing in the project needs `../TheDuckHospital`, so the owner can safely delete it.
- `havent_done.md` is updated.

### Phase 5 — Guide the owner through external services (last)

Do this only after Phase 4, and only when the owner says they are ready. Here the agent is a guide.
**The owner creates the accounts and enters every real value.**

**How to guide the owner:**

- Take one service at a time, and ask whether the owner wants it or wants to skip it.
- Give one step at a time, then wait for the owner to confirm before giving the next.
- Tell the owner where each value goes. Never ask them to paste a secret into the chat.
- If a provider's screens differ from these steps, check its current documentation.
- Test each service before moving on. Code and config changes still need normal batch approval.

**Step 1: Connect the config to `.env`.** This must come first. `application.yml` contains literal
dummy values, so most keys in `.env` have no effect yet (for example, `JWT_SECRET` is not used by
`security.jwt.secret`). Propose changing each property to a placeholder with a safe default, such as
`${JWT_SECRET:dummy-value}`. Do this one service at a time, as that service is set up. Add a
`.env.example` containing key names only, and show the owner how to confirm that `.env` is still
ignored: `git check-ignore .env backend/.env`.

**Step 2: Set up the services, in this order.**

| # | Service | Properties | What the owner does |
|---|---|---|---|
| 1 | JWT and app secrets | `security.jwt.secret`, `security.secret.password`, `security.secret.hash` | Generate each random value locally with `openssl rand -base64 64`. The agent first reads the code and explains what each one does. Changing the JWT secret logs everyone out |
| 2 | Email | `spring.mail.*`, `mail.from-address` | Turn on 2-Step Verification on the Google account, then create an App Password and use it as `spring.mail.password` |
| 3 | Firebase | `firebase.enabled`, `firebase.credentials.path`, `settings.fcm.token` | See below |
| 4 | Cloudinary | `cloudinary.url` | Create an account and copy the API environment variable from the dashboard |
| 5 | MS Graph | `ms.graph.client-id`, `ms.graph.tenant-id`, `ms.graph.secret`, `ms.graph.license-sku-id` | See below |
| 6 | MoMo sandbox | Partner code, access key and secret key in `MomoConfig` (`MOMO_*` in `.env`) | Get test credentials from MoMo's developer site |
| 7 | VNPay sandbox | `VNPayConfig` values, `server.callback.url` | See below |
| 8 | GitHub Actions | Repository secrets | Add any values CI needs in Settings → Secrets and variables → Actions. Only add what CI actually uses |

**Firebase:**

1. In the Firebase console, create a project.
2. Go to Project settings → Service accounts → Generate new private key, and download the JSON file.
3. Save it as `backend/src/main/resources/firebase-service-account.json`, which is already ignored by
   git, or outside the repo. Confirm with `git check-ignore`.
4. In `.env`, set `firebase.enabled=true` and point `firebase.credentials.path` at the file, using
   `classpath:firebase-service-account.json` or `file:/absolute/path`. The current default,
   `classpath:firebase-dummy.json`, does not exist.
5. Set up `settings.fcm.token`. `AccountServicesImpl` sends OTP messages to this one fixed device
   token, which looks like TheDuckHospital's design of using a phone as an SMS gateway
   (`TheDuckMobile_SMSOTP`). The agent explains this using the notes from Phase 4, in
   `docs/architecture/sms-otp-gateway.md`. The owner then gets the token from that device.
6. Test by triggering one OTP or sending a test message from the console.

**MS Graph:** this needs a Microsoft 365 tenant, which many personal accounts do not have, so first
explain what depends on it (read `MSGraphServicesImpl`) and ask whether to keep it. If so: in the
Microsoft Entra admin center, go to App registrations → New registration and copy the client and
tenant IDs. Create a client secret under Certificates & secrets. Add the API permissions the code
needs, and grant admin consent.

**VNPay:**

1. Register for a sandbox account on VNPay's sandbox site to get the terminal code and secret key.
2. Replace any values hard-coded in `VNPayConfig` with properties. Do not commit real values.
3. Set `server.callback.url` to a public URL. For local testing, use a tunnel such as ngrok.
4. Test a sandbox payment, including the `/booking/callback/vnPay` callback.

**Done when:** every service is either tested with real values or skipped by the owner, and
`git log -p` and `git status` show no real secrets. Summarize what is configured and what was skipped.

### Phase 6 — Stop and hand over

Give the owner:

- A summary of each phase.
- The logic fixes made.
- Newly recorded items in `work_on_improvement.md`.

Do not start the improvements in A8 until the owner decides.

## A7. Commands

```bash
cd backend
./mvnw test-compile     # compile check
./mvnw test             # unit tests
```

Do not run the app without first confirming which database it will connect to (`CLAUDE.md` section 5).

## A8. Postponed improvements

These are out of scope for the agent. Details live in `work_on_improvement.md`.

**Already described in `work_on_improvement.md`:**

- Remove the repeated account lookups in `/check-token` and `/check-info`
- Set the HikariCP pool size
- Cache the device authorization check
- k6 script fixes: `expectedStatuses`, warm-up, and a `checkInfoDuration` metric
- Replace `FREETEXT` with one shared Postgres search, including Vietnamese diacritics
- Replace the `HospitalizationDetail` in-memory lock map with a database unique constraint

**To add to that file, once approved, during Phase 0:**

- Prevent double-booking and double-charging (sections 7.1 and 7.2)
- Payment idempotency keys, and completing the `booking-race-condition` and `payment-idempotency`
  k6 scripts
- Department priority queue (section 7.3)
- Use `BigDecimal` for money fields currently stored as `double`
- Move schema management from `ddl-auto: update` to Flyway
- Use a separate database for CI and tests rather than Supabase
- Central `Clock` bean
- Docker: `Dockerfile` and `docker-compose.yml` are empty
- Rename the package to lowercase `com.hospital.api`
- Enforce boundaries between modules
- Finish the frontend screens
- Optional, only if tied to a real problem: RabbitMQ, a read replica, a LangGraph chatbot, and an
  API `/v2`

---

# Part B — Reference

The sections below are design reference carried over from the previous plan, with their section
numbers kept. They use the original Vietnamese.

- **Sections 5, 6:** the data model and classes.
- **Section 7:** 7.1, 7.2 and 7.3 show **target designs** for the postponed work in A8. Do not
  implement them during this plan.
- **Section 8:** the intended business flows.

---

## 5. Sơ đồ ERD (thiết kế database)

### 5.1. Authentication & Core Workflow

```mermaid
erDiagram
    ACCOUNT ||--o| STAFF : has
    STAFF ||--o| DOCTOR : "inherits (dtype=Doctor)"
    STAFF ||--o| NURSE : "inherits (dtype=Nurse)"
    STAFF ||--o| ADMIN : "inherits (dtype=Admin)"
    STAFF ||--o| CASHIER : "inherits (dtype=Cashier)"
    STAFF ||--o| PHARMACIST : "inherits (dtype=Pharmacist)"
    STAFF ||--o| SUPPORT_AGENT : "inherits (dtype=SupportAgent)"
    STAFF ||--o| LABORATORY_TECHNICIAN : "inherits (dtype=LaboratoryTechnician)"

    ACCOUNT ||--o{ PATIENT_PROFILE : owns
    ACCOUNT ||--o{ DEVICE : "registers devices"
    ACCOUNT ||--o{ NOTIFICATION : receives
    ACCOUNT ||--o{ TRANSACTION : makes
    ACCOUNT ||--o{ CONVERSATION : has

    PATIENT ||--o{ PATIENT_PROFILE : "linked_by"
    PATIENT ||--o{ MEDICAL_EXAMINATION_RECORD : has
    PATIENT ||--o{ RATING : gives

    PROVINCE ||--o{ DISTRICT : contains
    DISTRICT ||--o{ WARD : contains
    PATIENT_PROFILE }o--|| WARD : located_in
    PATIENT_PROFILE }o--|| NATION : nationality

    DEPARTMENT ||--o{ DOCTOR : employs
    DEPARTMENT ||--o{ NURSE : employs
    DEPARTMENT ||--o{ ROOM : has
    DEPARTMENT ||--o{ MEDICAL_SERVICE : offers
    DEPARTMENT ||--o{ HOSPITAL_ADMISSION : manages

    DOCTOR ||--o{ DOCTOR_SCHEDULE : works
    DOCTOR ||--o{ RATING : receives
    DOCTOR ||--o{ HOSPITAL_ADMISSION : manages
    DOCTOR ||--o{ HOSPITALIZATION_DETAIL : treats
    DOCTOR ||--o{ DISCHARGE : authorizes

    DOCTOR_SCHEDULE ||--o{ TIME_SLOT : contains
    DOCTOR_SCHEDULE ||--o{ MEDICAL_EXAMINATION_RECORD : generates

    ROOM ||--o{ DOCTOR_SCHEDULE : assigned_to
    ROOM ||--o{ NURSE_SCHEDULE : assigned_to
    ROOM ||--o{ HOSPITAL_ADMISSION : hosts
    ROOM ||--o{ MEDICAL_TEST : hosts

    MEDICAL_SERVICE ||--o{ ROOM : allocates
    MEDICAL_SERVICE ||--o{ MEDICAL_TEST : defines
    MEDICAL_SERVICE ||--o{ DOCTOR_SCHEDULE : schedules

    TIME_SLOT ||--o{ BOOKING : reserved_by
    PATIENT_PROFILE ||--o{ BOOKING : makes
    PATIENT_PROFILE ||--o{ MEDICAL_EXAMINATION_RECORD : has
    PATIENT_PROFILE ||--o{ HOSPITAL_ADMISSION : admitted_in
    PATIENT_PROFILE ||--o{ MEDICINE_REMINDER : has

    TRANSACTION ||--o{ BOOKING : pays_for
    BOOKING ||--o| MEDICAL_EXAMINATION_RECORD : results_in
    BOOKING ||--o| RATING : rated_by

    MEDICAL_EXAMINATION_RECORD ||--o| PRESCRIPTION : has
    MEDICAL_EXAMINATION_RECORD ||--o| HOSPITAL_ADMISSION : may_lead_to
    MEDICAL_EXAMINATION_RECORD ||--o{ MEDICAL_TEST : includes

    NURSE ||--o{ NURSE_SCHEDULE : works
    NURSE ||--o{ HOSPITAL_ADMISSION : assists
    NURSE ||--o{ HOSPITALIZATION_DETAIL : assists
    NURSE ||--o{ DISCHARGE : processes

    ACCOUNT {
        uuid userId PK
        string fullName
        string email
        string password
        string phoneNumber
        string avatar
        int numberOfProfile
        boolean deleted
        int otp
        int otpCount
        datetime otpCreatedAt
        datetime otpExpiredAt
        datetime createdAt
        datetime lastModifiedAt
        decimal balance
        string walletPin
        boolean walletLocked
        int walletPinCount
        datetime walletCreatedAt
        uuid staffId FK
    }
    STAFF {
        uuid staffId PK
        string dtype "SINGLE_TABLE discriminator"
        string fullName
        string phoneNumber
        string identityNumber
        Gender gender
        date dateOfBirth
        string avatar
        boolean deleted
        string msGraphId
        datetime createdAt
        datetime lastModifiedAt
    }
    DOCTOR {
        Degree degree "BS, ThS, TS, PGS, GS"
        double rating
        boolean headOfDepartment
        int departmentId FK
    }
    NURSE {
        boolean headOfDepartment
        NurseType nurseType "CLINICAL_NURSE, INPATIENT_NURSE"
        int departmentId FK
    }
    ADMIN {
    }
    CASHIER {
    }
    PHARMACIST {
    }
    SUPPORT_AGENT {
    }
    LABORATORY_TECHNICIAN {
    }
    PATIENT {
        uuid patientId PK
        string patientCode
        string fullName
        string phoneNumber
        string identityNumber
        date dateOfBirth
        Gender gender
        boolean deleted
        datetime createdAt
        datetime lastModifiedAt
    }
    PATIENT_PROFILE {
        uuid patientProfileId PK
        string fullName
        string phoneNumber
        string email
        Gender gender
        string identityNumber
        string streetName
        date dateOfBirth
        boolean deleted
        datetime createdAt
        datetime lastModifiedAt
        string otp
        int otpCount
        datetime otpExpiredAt
        datetime otpCreatedAt
        uuid accountId FK
        uuid patientId FK
        int wardId FK
        int nationId FK
    }
    DEPARTMENT {
        int departmentId PK
        string departmentName
        string description
        boolean deleted
        datetime createdAt
        datetime lastModifiedAt
    }
    ROOM {
        int roomId PK
        string roomName
        string description
        boolean deleted
        RoomType roomType
        int beingUsed
        int capacity
        int medicalTestQueueNumber
        int medicalTestQueueNumberMax
        datetime createdDate
        datetime updatedDate
        int departmentId FK
        int medicalServiceId FK
    }
    DOCTOR_SCHEDULE {
        uuid doctorScheduleId PK
        int slot
        int queueNumber
        int dayOfWeek
        date date
        ScheduleSession scheduleSession
        ScheduleType scheduleType
        boolean deleted
        datetime createdDate
        datetime updatedDate
        uuid doctorId FK
        int roomId FK
        int medicalServiceId FK
    }
    TIME_SLOT {
        string timeSlotId PK "composite: timeId-doctorScheduleId"
        int maxSlot
        int currentSlot
        int startNumber
        int timeId
        date date
        boolean deleted
        datetime createdAt
        datetime updatedAt
        uuid doctorScheduleId FK
    }
    BOOKING {
        uuid bookingId PK
        string bookingCode
        int queueNumber
        decimal servicePrice
        boolean rated
        boolean cancelled
        boolean deleted
        datetime createdAt
        datetime updatedAt
        uuid refundedTransactionId
        uuid refundedConversationId
        string refundReason
        uuid patientProfileId FK
        uuid timeSlotId FK
        uuid medicalExaminationRecordId FK
    }
    MEDICAL_EXAMINATION_RECORD {
        uuid medicalExaminationRecordId PK
        string symptom
        string diagnosis
        date reExaminationDate
        uuid previousDoctorScheduleId
        MedicalExamState state "WAITING, PROCESSING, DONE"
        boolean deleted
        datetime createdDate
        datetime updatedDate
        uuid doctorScheduleId FK
        uuid patientId FK
        uuid patientProfileId FK
    }
    RATING {
        uuid ratingId PK
        string review
        int ratingPoint
        datetime createdAt
        boolean deleted
        uuid patientId FK
        uuid doctorId FK
        uuid bookingId FK
    }
    PROVINCE {
        int provinceId PK
        string provinceName
        boolean deleted
    }
    DISTRICT {
        int districtId PK
        string districtName
        boolean deleted
        int provinceId FK
    }
    WARD {
        int wardId PK
        string wardName
        boolean deleted
        int districtId FK
    }
    NATION {
        int nationId PK
        string nationName
    }
```

### 5.2. Inpatient & Prescription Workflow

```mermaid
erDiagram
    HOSPITAL_ADMISSION ||--o| DISCHARGE : ends_with
    HOSPITAL_ADMISSION ||--o{ HOSPITALIZATION_DETAIL : has
    HOSPITAL_ADMISSION ||--o{ MEDICAL_TEST : includes
    HOSPITAL_ADMISSION ||--o{ TRANSACTION : billed_by
    HOSPITAL_ADMISSION }o--|| MEDICAL_EXAMINATION_RECORD : originates_from

    HOSPITALIZATION_DETAIL ||--o{ TREATMENT_MEDICINE : contains

    PRESCRIPTION ||--o{ PRESCRIPTION_ITEM : contains
    PRESCRIPTION }o--|| MEDICAL_EXAMINATION_RECORD : prescribed_for
    PRESCRIPTION }o--|| DISCHARGE : prescribed_at
    PRESCRIPTION }o--|| PHARMACIST : dispensed_by

    PRESCRIPTION_ITEM }o--|| MEDICINE : refers_to

    MEDICAL_TEST }o--|| MEDICAL_SERVICE : defined_by
    MEDICAL_TEST }o--|| MEDICAL_EXAMINATION_RECORD : ordered_from
    MEDICAL_TEST }o--|| HOSPITAL_ADMISSION : ordered_from
    MEDICAL_TEST }o--|| ROOM : performed_in
    MEDICAL_TEST }o--|| LABORATORY_TECHNICIAN : performed_by
    MEDICAL_TEST ||--o| TRANSACTION : paid_by

    TREATMENT_MEDICINE }o--|| MEDICINE : refers_to

    DISCHARGE ||--o| TRANSACTION : discharge_payment
    DISCHARGE }o--|| HOSPITAL_ADMISSION : for_admission
    DISCHARGE }o--|| PRESCRIPTION : discharge_prescription

    TRANSACTION }o--|| ACCOUNT : owned_by
    TRANSACTION }o--|| CASHIER : processed_by

    MEDICINE_REMINDER }o--|| PRESCRIPTION_ITEM : for_prescription
    MEDICINE_REMINDER }o--|| PATIENT_PROFILE : for_patient
    MEDICINE_REMINDER ||--o{ MEDICINE_REMINDER_DETAIL : contains

    MEDICINE_REMINDER_DETAIL }o--|| MEDICINE_REMINDER : belongs_to
    MEDICINE_REMINDER_DETAIL }o--|| ACCOUNT : confirmed_by

    NURSE_SCHEDULE }o--|| NURSE : for_nurse
    NURSE_SCHEDULE }o--|| ROOM : in_room

    HOSPITAL_ADMISSION {
        uuid hospitalAdmissionId PK
        string hospitalAdmissionCode
        string doctorName
        date admissionDate
        string diagnosis
        string symptom
        string historyOfAllergy
        string underlyingDisease
        double roomFee
        double debtFee
        double paidFee
        double totalFee
        double dischargeFee
        HospitalAdmissionState state
        boolean paidDischargeFee
        datetime createdAt
        datetime updatedAt
        boolean deleted
        uuid patientProfileId FK
        uuid doctorId FK
        uuid nurseId FK
        int departmentId FK
        int roomId FK
        uuid medicalExaminationRecordId FK
    }
    HOSPITALIZATION_DETAIL {
        uuid hospitalizationDetailId PK
        date hospitalizationDate
        string diagnosis
        string symptom
        string diseaseProgression
        string temperature
        string bloodPressure
        string heartRate
        double totalFee
        datetime updatedAt
        uuid hospitalAdmissionId FK
        uuid treatingDoctorId FK
        uuid nurseId FK
    }
    PRESCRIPTION {
        uuid prescriptionId PK
        string prescriptionCode
        double totalCost
        datetime createdAt
        datetime lastModifiedAt
        boolean deleted
        uuid medicalExaminationRecordId FK
        uuid dischargeId FK
        uuid pharmacistId FK
    }
    PRESCRIPTION_ITEM {
        uuid prescriptionItemId PK
        string prescriptionCode
        int quantity
        double price
        double totalCost
        int timesPerDay
        int days
        float quantityPerTime
        boolean morning
        boolean noon
        boolean afternoon
        boolean evening
        string dosageInstruction
        datetime createdAt
        datetime lastModifiedAt
        boolean deleted
        int medicineId FK
        uuid prescriptionId FK
    }
    MEDICAL_TEST {
        uuid medicalTestId PK
        string medicalTestCode
        int queueNumber
        string note
        string testResult
        double price
        string resultFileUrl
        MedicalTestState state "WAITING, PROCESSING, DONE"
        date date
        boolean deleted
        datetime createdDate
        datetime updatedDate
        int medicalServiceId FK
        uuid medicalExaminationRecordId FK
        uuid hospitalAdmissionId FK
        int roomId FK
        uuid laboratoryTechnicianId FK
        uuid transactionId FK
    }
    DISCHARGE {
        uuid dischargeId PK
        string dischargeSummary
        string treatments
        string note
        date dischargeDate
        date reExaminationDate
        datetime createdAt
        datetime lastModifiedAt
        uuid hospitalAdmissionId FK
        uuid nurseId FK
        uuid doctorId FK
        uuid transactionId FK
    }
    TRANSACTION {
        uuid transactionId PK
        double amount
        double fee
        TransactionStatus status "PENDING, SUCCESS, FAILED"
        datetime createdAt
        datetime lastModifiedAt
        boolean deleted
        string bankCode
        string paymentMethod
        string origin
        string momoTransactionId
        PaymentType paymentType
        uuid accountOwnerFK
        uuid cashierId FK
    }
    MEDICINE {
        int medicineId PK
        string medicineName
        double price
        int quantity
        MedicineUnit unit
        datetime createdAt
        datetime lastModifiedAt
        boolean deleted
    }
    MEDICAL_SERVICE {
        int serviceId PK
        string serviceName
        string description
        ServiceType serviceType
        double price
        boolean deleted
        datetime createdDate
        datetime updatedDate
        int departmentId FK
    }
    NURSE_SCHEDULE {
        uuid nurseScheduleId PK
        string nurseName
        string roomName
        date date
        int dayOfWeek
        ScheduleSession scheduleSession
        ScheduleType scheduleType
        boolean deleted
        datetime createdDate
        datetime updatedDate
        uuid nurseId FK
        int roomId FK
    }
    TREATMENT_MEDICINE {
        uuid treatmentMedicineId PK
        string medicineName
        MedicineUnit unit
        double quantityPerTime
        double quantity
        double unitPrice
        double totalAmount
        string note
        boolean morning
        boolean afternoon
        boolean evening
        boolean night
        boolean deleteFromTomorrow
        boolean deleted
        datetime createdAt
        datetime lastModifiedAt
        date usageDate
        uuid hospitalizationDetailId FK
        int medicineId FK
    }
    MEDICINE_REMINDER {
        uuid medicineReminderId PK
        date startDate
        date endDate
        float amount
        float remainingAmount
        datetime createdAt
        datetime updatedAt
        boolean deleted
        uuid prescriptionItemId FK
        uuid patientProfileId FK
    }
    MEDICINE_REMINDER_DETAIL {
        uuid medicineReminderDetailId PK
        uuid confirmationId
        datetime reminderTime
        int reminderIndex
        string medicineName
        MedicineUnit medicineUnit
        string fullName
        float amount
        boolean used
        boolean ignore
        boolean received
        datetime createdAt
        datetime updatedAt
        boolean deleted
        uuid medicineReminderId FK
        uuid accountId FK
    }
```

### 5.3. Support & Messaging

```mermaid
erDiagram
    CONVERSATION ||--o{ MESSAGE : contains
    CONVERSATION }o--|| SUPPORT_AGENT : handled_by
    CONVERSATION }o--|| ACCOUNT : initiated_by

    MESSAGE }o--|| CONVERSATION : belongs_to

    NOTIFICATION }o--|| ACCOUNT : sent_to

    ACCOUNT ||--o{ CONVERSATION : has
    SUPPORT_AGENT ||--o{ CONVERSATION : handles
    ACCOUNT ||--o{ DEVICE : registers

    CONVERSATION {
        uuid conversationId PK
        ConversationState state
        int maxSequenceNumber
        datetime createdAt
        datetime lastModifiedAt
        uuid supportAgentId FK
        uuid accountId FK
    }
    MESSAGE {
        uuid messageId PK
        string message
        int sequenceNumber
        boolean isSupportAgent
        datetime createdAt
        datetime lastModifiedAt
        uuid conversationId FK
    }
    NOTIFICATION {
        uuid notificationId PK
        string title
        string content
        string data
        NotificationState state
        datetime createdAt
        datetime lastModifiedAt
        boolean deleted
        uuid accountId FK
    }
    DEVICE {
        string jwtTokenId PK
        string deviceId
        string deviceName
        string systemName
        string systemVersion
        string fcmToken
        boolean deleted
        datetime firstAccessedAt
        datetime lastAccessedAt
        uuid accountId FK
    }
    TEMPORARY_USER {
        uuid temporaryUserId PK
        string phoneNumber
        int otp
        int otpCount
        datetime otpCreatedAt
        datetime otpExpiredAt
        boolean deleted
        datetime createdAt
        datetime updatedAt
    }
```

**Điểm thiết kế cần chú ý:**

- **Staff inheritance**: 7 role subclass (`Doctor`, `Nurse`, `Admin`, `Cashier`, `Pharmacist`, `SupportAgent`, `LaboratoryTechnician`) dùng SINGLE_TABLE inheritance với discriminator column `dtype`, cho phép query polymorphic mà không cần JOIN.
- **Account = wallet + auth**: `Account` chứa cả wallet fields (`balance`, `walletPin`, `walletPinCount`) và OTP fields, giúp xử lý thanh toán nội bộ (WALLET) trực tiếp.
- **Patient tách biệt với Account**: `Patient` là entity riêng (mã bệnh nhân `BN...`), `PatientProfile` là "hồ sơ đặt khám" linking Account → Patient. 1 Account có nhiều PatientProfile (đặt khám cho người thân).
- **TimeSlot composite ID**: `timeSlotId` là String dạng `timeId-doctorScheduleId`, không dùng UUID tự sinh.
- **Booking.many-to-one Transaction**: Thay vì 1:1, Booking trỏ đến Transaction. Booking cũng lưu `refundedTransactionId` + `refundedConversationId` cho flow refund.
- **Transaction table**: Table name là `transactions` (có 's'), không phải `transaction`.
- **HospitalAdmission fee tracking**: Theo dõi đầy đủ roomFee, debtFee, paidFee, totalFee, dischargeFee (nullable Double) cho thanh toán từng bước.
- **Address hierarchy**: Province → District → Ward (3 cấp địa giới hành chính), Nation là bảng lookup quốc tịch riêng.
- **Prescription dual source**: Prescription có thể link đến MedicalExaminationRecord (khám ngoại trú) HOẶC Discharge (khám nội trú/xuất viện) — hoặc cả hai.
- **Geographic tables**: Province, District, Ward dùng `int` auto-generated ID, không dùng UUID.
- **Device tracking**: Device có cả `firstAccessedAt` và `lastAccessedAt` để theo dõi phiên sử dụng.
- **TreatmentMedicine**: Có boolean `night` (không có trong plan cũ), cho phép phân biệt 4 buổi trong ngày.
- **Booking → Transaction**: ManyToOne trong code (`Booking.transaction`) — nhiều Booking có thể thuộc 1 Transaction.

---

## 6. Sơ đồ lớp (UML Class Diagram — hướng đối tượng)

```mermaid
classDiagram
    class Account {
        +UUID userId
        +String fullName
        +String email
        +String password
        +String phoneNumber
        +String avatar
        +int numberOfProfile
        +boolean deleted
        +int otp
        +int otpCount
        +BigDecimal balance
        +String walletPin
        +boolean walletLocked
        +int walletPinCount
    }

    class Staff {
        +UUID staffId
        +String dtype
        +String fullName
        +String phoneNumber
        +String identityNumber
        +Gender gender
        +LocalDate dateOfBirth
        +String avatar
        +boolean deleted
        +String msGraphId
    }

    class Doctor {
        +Degree degree
        +double rating
        +boolean headOfDepartment
    }

    class Nurse {
        +boolean headOfDepartment
        +NurseType nurseType
    }

    class Admin {
    }

    class Cashier {
    }

    class Pharmacist {
    }

    class SupportAgent {
    }

    class LaboratoryTechnician {
    }

    class Patient {
        +UUID patientId
        +String patientCode
        +String fullName
        +String phoneNumber
        +String identityNumber
        +LocalDate dateOfBirth
        +Gender gender
    }

    class PatientProfile {
        +UUID patientProfileId
        +String fullName
        +String phoneNumber
        +String email
        +Gender gender
        +String identityNumber
        +String streetName
        +LocalDate dateOfBirth
    }

    class Department {
        +int departmentId
        +String departmentName
        +String description
    }

    class Room {
        +int roomId
        +String roomName
        +RoomType roomType
        +Integer beingUsed
        +Integer capacity
    }

    class DoctorSchedule {
        +UUID doctorScheduleId
        +int slot
        +int queueNumber
        +LocalDate date
        +ScheduleSession scheduleSession
        +ScheduleType scheduleType
    }

    class TimeSlot {
        +String timeSlotId
        +int maxSlot
        +int currentSlot
        +int startNumber
        +int timeId
        +LocalDate date
    }

    class Booking {
        +UUID bookingId
        +String bookingCode
        +int queueNumber
        +BigDecimal servicePrice
        +boolean rated
        +boolean cancelled
        +UUID refundedTransactionId
        +UUID refundedConversationId
        +String refundReason
    }

    class MedicalExaminationRecord {
        +UUID medicalExaminationRecordId
        +String symptom
        +String diagnosis
        +LocalDate reExaminationDate
        +MedicalExamState state
    }

    class HospitalAdmission {
        +UUID hospitalAdmissionId
        +String hospitalAdmissionCode
        +String doctorName
        +LocalDate admissionDate
        +String diagnosis
        +String symptom
        +String historyOfAllergy
        +String underlyingDisease
        +double roomFee
        +double debtFee
        +double paidFee
        +double totalFee
        +Double dischargeFee
        +HospitalAdmissionState state
        +Boolean paidDischargeFee
    }

    class HospitalizationDetail {
        +UUID hospitalizationDetailId
        +LocalDate hospitalizationDate
        +String diagnosis
        +String symptom
        +String diseaseProgression
        +String temperature
        +String bloodPressure
        +String heartRate
        +double totalFee
    }

    class Discharge {
        +UUID dischargeId
        +String dischargeSummary
        +String treatments
        +String note
        +LocalDate dischargeDate
        +LocalDate reExaminationDate
    }

    class Prescription {
        +UUID prescriptionId
        +String prescriptionCode
        +double totalCost
    }

    class PrescriptionItem {
        +UUID prescriptionItemId
        +String prescriptionCode
        +int quantity
        +double price
        +double totalCost
        +int timesPerDay
        +int days
        +float quantityPerTime
        +boolean morning
        +boolean noon
        +boolean afternoon
        +boolean evening
        +String dosageInstruction
    }

    class MedicalTest {
        +UUID medicalTestId
        +String medicalTestCode
        +int queueNumber
        +String note
        +String testResult
        +double price
        +String resultFileUrl
        +MedicalTestState state
    }

    class Medicine {
        +int medicineId
        +String medicineName
        +double price
        +int quantity
        +MedicineUnit unit
    }

    class MedicalService {
        +int serviceId
        +String serviceName
        +String description
        +ServiceType serviceType
        +double price
    }

    class Rating {
        +UUID ratingId
        +String review
        +int ratingPoint
    }

    class Transaction {
        +UUID transactionId
        +double amount
        +double fee
        +TransactionStatus status
        +String bankCode
        +String paymentMethod
        +String origin
        +String momoTransactionId
        +PaymentType paymentType
    }

    class NurseSchedule {
        +UUID nurseScheduleId
        +String nurseName
        +String roomName
        +LocalDate date
        +int dayOfWeek
        +ScheduleSession scheduleSession
        +ScheduleType scheduleType
    }

    class TreatmentMedicine {
        +UUID treatmentMedicineId
        +String medicineName
        +MedicineUnit unit
        +double quantityPerTime
        +double quantity
        +double unitPrice
        +double totalAmount
        +String note
        +boolean morning
        +boolean afternoon
        +boolean evening
        +boolean night
        +boolean deleteFromTomorrow
        +LocalDate usageDate
    }

    class MedicineReminder {
        +UUID medicineReminderId
        +LocalDate startDate
        +LocalDate endDate
        +float amount
        +float remainingAmount
    }

    class MedicineReminderDetail {
        +UUID medicineReminderDetailId
        +UUID confirmationId
        +LocalDateTime reminderTime
        +int reminderIndex
        +String medicineName
        +MedicineUnit medicineUnit
        +String fullName
        +float amount
        +boolean used
        +boolean ignore
        +boolean received
    }

    class Conversation {
        +UUID conversationId
        +ConversationState state
        +int maxSequenceNumber
    }

    class Message {
        +UUID messageId
        +String message
        +int sequenceNumber
        +boolean isSupportAgent
    }

    class Notification {
        +UUID notificationId
        +String title
        +String content
        +String data
        +NotificationState state
    }

    class Device {
        +String jwtTokenId
        +String deviceId
        +String deviceName
        +String systemName
        +String systemVersion
        +String fcmToken
        +Date firstAccessedAt
        +Date lastAccessedAt
    }

    Staff <|-- Doctor : extends
    Staff <|-- Nurse : extends
    Staff <|-- Admin : extends
    Staff <|-- Cashier : extends
    Staff <|-- Pharmacist : extends
    Staff <|-- SupportAgent : extends
    Staff <|-- LaboratoryTechnician : extends
    Account "1" --> "0..1" Staff : links_to
    Account "1" --> "0..*" PatientProfile : owns
    Account "1" --> "0..*" Transaction : makes
    Account "1" --> "0..*" Device : registers
    Account "1" --> "0..*" Notification : receives
    Account "1" --> "0..*" Conversation : has
    Patient "1" --> "0..*" PatientProfile : "linked_by"
    Patient "1" --> "0..*" MedicalExaminationRecord : has
    Patient "1" --> "0..*" Rating : gives
    PatientProfile "1" --> "0..*" Booking : makes
    PatientProfile "1" --> "0..*" MedicalExaminationRecord : has
    PatientProfile "1" --> "0..*" HospitalAdmission : admitted_in
    PatientProfile "1" --> "0..*" MedicineReminder : has
    Department "1" --> "0..*" Doctor : employs
    Department "1" --> "0..*" Nurse : employs
    Department "1" --> "0..*" Room : has
    Department "1" --> "0..*" MedicalService : offers
    Department "1" --> "0..*" HospitalAdmission : manages
    Doctor "1" --> "0..*" DoctorSchedule : works
    Doctor "1" --> "0..*" Rating : receives
    Doctor "1" --> "0..*" HospitalAdmission : manages
    Doctor "1" --> "0..*" HospitalizationDetail : treats
    Doctor "1" --> "0..*" Discharge : authorizes
    DoctorSchedule "1" --> "0..*" TimeSlot : contains
    DoctorSchedule "1" --> "0..*" MedicalExaminationRecord : generates
    Room "1" --> "0..*" DoctorSchedule : assigned_to
    Room "1" --> "0..*" NurseSchedule : assigned_to
    Room "1" --> "0..*" HospitalAdmission : hosts
    Room "1" --> "0..*" MedicalTest : hosts
    MedicalService "1" --> "0..*" Room : allocates
    MedicalService "1" --> "0..*" MedicalTest : defines
    MedicalService "1" --> "0..*" DoctorSchedule : schedules
    TimeSlot "1" --> "0..*" Booking : reserved_by
    Transaction "1" --> "0..*" Booking : pays_for
    Booking "1" --> "0..1" MedicalExaminationRecord : results_in
    Booking "1" --> "0..1" Rating : rated_by
    MedicalExaminationRecord "1" --> "0..1" Prescription : has
    MedicalExaminationRecord "1" --> "0..1" HospitalAdmission : may_lead_to
    MedicalExaminationRecord "1" --> "0..*" MedicalTest : includes
    HospitalAdmission "1" --> "0..1" Discharge : ends_with
    HospitalAdmission "1" --> "0..*" HospitalizationDetail : has
    HospitalAdmission "1" --> "0..*" MedicalTest : includes
    HospitalAdmission "1" --> "0..*" Transaction : billed_by
    Discharge "1" --> "0..1" Transaction : discharge_payment
    Discharge "1" --> "0..1" Prescription : discharge_prescription
    Prescription "1" --> "0..*" PrescriptionItem : contains
    Prescription "1" --> "0..1" Pharmacist : dispensed_by
    PrescriptionItem }o--|| Medicine : refers_to
    TreatmentMedicine }o--|| Medicine : refers_to
    TreatmentMedicine }o--|| HospitalizationDetail : for_detail
    MedicineReminder "1" --> "0..*" MedicineReminderDetail : contains
    MedicineReminder }o--|| PrescriptionItem : for_prescription
    MedicineReminderDetail }o--|| Account : confirmed_by
    Conversation "1" --> "0..*" Message : contains
    Conversation }o--|| SupportAgent : handled_by
    Nurse "1" --> "0..*" NurseSchedule : works
    Nurse "1" --> "0..*" HospitalAdmission : assists
    Nurse "1" --> "0..*" HospitalizationDetail : assists
    Nurse "1" --> "0..*" Discharge : processes
    LaboratoryTechnician "1" --> "0..*" MedicalTest : performs
    Cashier "1" --> "0..*" Transaction : processes
    Pharmacist "1" --> "0..*" Prescription : dispenses
    SupportAgent "1" --> "0..*" Conversation : handles
    Transaction }o--|| Account : owned_by
    Transaction }o--|| Cashier : processed_by

    IAccountServices <|.. AccountServicesImpl
```

**Nguyên tắc OOP áp dụng:**

- **Single Table Inheritance**: 7 role subclass extend `Staff`, dùng chung bảng `staff` với discriminator column `dtype` — tránh N+1 query khi cần nhiều loại.
- **Service tách interface** (`IAccountServices`) và implementation (`AccountServicesImpl`) —
  tuân thủ Dependency Inversion Principle, dễ mock khi unit test.
- **Account aggregates wallet + auth**: Entity `Account` chứa cả wallet và OTP logic, giảm số bảng cần JOIN cho flow thanh toán nội bộ.
- **GeneralResponse\<T\> wrapper**: Tất cả API response đều wrap trong `GeneralResponse<T>(success, message, data, statusCode)` — nhất quán error handling.

---

## 7. Sơ đồ tuần tự (Sequence Diagram) cho các luồng chính

### 7.1. Luồng đặt lịch khám (race-condition-safe booking)

```mermaid
sequenceDiagram
    actor U as Bệnh nhân
    participant C as BookingController
    participant S as BookingServiceImpl
    participant DB as PostgreSQL

    U->>C: POST /booking {patientProfileId, timeSlotIds, paymentMethod}
    C->>S: createBooking(request)
    S->>DB: SELECT TimeSlot WHERE timeSlotId IN (...)
    DB-->>S: List<TimeSlot> (currentSlot, maxSlot)
    loop Duyệt từng timeSlot
        S->>DB: UPDATE TimeSlot SET currentSlot=currentSlot+1
                  WHERE timeSlotId=? AND currentSlot < maxSlot
        alt Update thành công (không ai đặt trước)
            DB-->>S: 1 row affected
        else Update thất bại (slot đầy do request khác)
            DB-->>S: 0 row affected -> SlotAlreadyBookedException
            S-->>C: 409 Conflict "Slot đã đầy"
        end
    end
    S->>DB: INSERT Booking (bookingCode, queueNumber, servicePrice)
    S->>DB: INSERT Transaction (idempotencyKey, status=PENDING)
    S-->>C: BookingResponse
    C-->>U: 200 OK
```

### 7.2. Luồng thanh toán với idempotency

```mermaid
sequenceDiagram
    actor U as Bệnh nhân
    participant C as TransactionController
    participant S as PaymentServiceImpl
    participant DB as PostgreSQL

    U->>C: POST /payment {bookingCode, paymentMethod, pinCode, mobile, idempotencyKey}
    C->>S: pay(request)
    S->>DB: SELECT Transaction WHERE idempotencyKey=?
    alt Key đã tồn tại (request bị gửi lặp do retry mạng)
        DB-->>S: Transaction cũ đã SUCCESS
        S-->>C: trả về kết quả transaction cũ (không xử lý lại)
    else Key chưa tồn tại
        DB-->>S: null
        alt PaymentMethod = WALLET
            S->>DB: SELECT Account FOR UPDATE (pessimistic lock)
            S->>DB: trừ tiền, INSERT Transaction(idempotencyKey, status=SUCCESS)
        else PaymentMethod = VNPAY/MOMO
            S->>S: redirect đến cổng thanh toán
            S->>DB: INSERT Transaction(idempotencyKey, status=PENDING)
        else PaymentMethod = CASH
            S->>DB: INSERT Transaction(idempotencyKey, status=SUCCESS)
        end
        DB-->>S: commit
        S-->>C: Transaction mới
    end
    C-->>U: 200 OK
```

### 7.3. Luồng hàng đợi bệnh nhân theo khoa

```mermaid
sequenceDiagram
    actor U as Bệnh nhân
    participant C as QueueController
    participant Q as DepartmentQueueManager
    participant PQ as PriorityQueue (theo khoa)
    participant N as Dashboard điều dưỡng (subscriber)

    U->>C: check-in tại khoa X
    C->>Q: enqueue(departmentId=X, patient)
    Q->>PQ: PQ[X].offer(patient, priority=checkinTime)
    Q-->>N: publish event "patient-queued" (nếu dùng message queue)
    N->>PQ: PQ[X].peek() / poll() khi gọi bệnh nhân tiếp theo
```

---

## 8. Mô tả luồng logic chính (business flow)

1. **Đăng ký / đăng nhập**: bệnh nhân đăng ký bằng số điện thoại → OTP xác thực → tạo `Account`
   → JWT access token + refresh token. Hỗ trợ cả login bằng password và OTP.
2. **Tạo hồ sơ bệnh nhân**: 1 `Account` có thể có nhiều `PatientProfile` (đặt khám cho người thân).
   Mỗi PatientProfile linking đến 1 `Patient` entity (mã bệnh nhân) + `Ward` + `Nation`.
3. **Đặt lịch khám**: chọn khoa → chọn bác sĩ/lịch → chọn `TimeSlot` còn trống → gọi
   `createBooking` (xem sequence 7.1) → nếu thành công, `TimeSlot.currentSlot` tăng, tạo
   `Booking` với `bookingCode` + `queueNumber` + `servicePrice`, tạo `Transaction` (PENDING).
4. **Thanh toán**: sau khi có `Booking`, bệnh nhân chọn payment method (VNPAY, MOMO, WALLET, CASH)
   → gọi `pay` kèm `idempotencyKey` sinh ở client (UUID) — xem sequence 7.2. Nếu app bị mất mạng
   và retry, hệ thống không trừ tiền 2 lần.
5. **Check-in & hàng đợi**: bệnh nhân đến bệnh viện, check-in vào đúng khoa → được đưa vào
   priority queue của khoa đó theo thời gian check-in → điều dưỡng gọi bệnh nhân theo thứ tự
   queue, không cần quét toàn bộ danh sách bệnh nhân toàn viện.
6. **Khám bệnh & kê đơn**: bác sĩ tạo `MedicalExaminationRecord` (symptom, diagnosis, state),
   kê `Prescription` gồm nhiều `PrescriptionItem` tham chiếu `Medicine`. Nếu cần nhập viện,
   tạo `HospitalAdmission` với fee tracking đầy đủ.
7. **Xuất viện**: bác sĩ tạo `Discharge` (dischargeSummary, treatments, reExaminationDate) →
   xử lý thanh toán discharge fee → HospitalAdmission state chuyển DISCHARGED.
8. **Đánh giá**: sau khám, bệnh nhân gửi `Rating` (review, ratingPoint) cho bác sĩ.
9. **Thống kê (admin)**: tổng hợp doanh thu, lượt khám theo khoa từ bảng `Transaction`/`Booking`.
