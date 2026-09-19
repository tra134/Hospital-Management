# TheDuckHospital Clone — Project Plan

> Side project hệ thống đặt khám & quản lý bệnh viện, xây lại dựa trên ý tưởng từ
> [TheDuckHospital](https://github.com/MinhTuMTN/TheDuckHospital), thu gọn phạm vi và đào sâu
> 1–2 vấn đề system design thật để làm nổi bật hồ sơ intern/fresher.

---

## 1. Tổng quan ý tưởng

**Mục tiêu:** xây dựng hệ thống đặt lịch khám bệnh có backend chuẩn, xử lý đúng các vấn đề
concurrency thật (double-booking, double-charge), có CI/CD, có test, và có tài liệu thiết kế rõ
ràng — thay vì cố nhồi nhiều công nghệ không có lý do.

**Phạm vi đã chốt (xem phần Roadmap để biết thứ tự làm):**

- 1 backend duy nhất (Spring Boot) phục vụ 1 frontend app (React Native / Expo) — cross-platform
  iOS/Android/Web.
- Điểm nhấn kỹ thuật chính: xử lý race condition khi đặt lịch/thanh toán, hàng đợi bệnh nhân theo
  khoa dùng cấu trúc dữ liệu đúng (priority queue), CI/CD với Docker + GitHub Actions.
- Các phần mở rộng (Kafka, DB replica, chatbot AI) chỉ làm ở giai đoạn cuối nếu còn thời gian, và
  phải gắn với 1 vấn đề nghiệp vụ cụ thể, không thêm cho có.

**Tech stack:**

| Layer | Công nghệ |
|---|---|
| Backend | Java 21, Spring Boot 4.1.0, Spring Security (JWT), Spring Data JPA |
| Database | PostgreSQL (Supabase làm host managed DB) |
| Migration | Flyway (enabled, nhưng hiện tại Hibernate ddl-auto: update quản lý schema) |
| Frontend | React Native / Expo, TypeScript, Axios (12 screens & components implemented) |
| Frontend Test | Jest + React Native Testing Library (4 test suites) |
| Test | JUnit 5, Mockito, Testcontainers, k6 (load test), shell-based API tests (31 tests) |
| CI/CD | Docker, GitHub Actions (ci.yml — 91 lines, build + API tests on push) |
| Payment Gateway | VNPay, MoMo (MoMo config đã có, VNPay chưa config) |
| Firebase | firebase-admin 9.10.0 (push notification) |
| Env Management | spring-dotenv 4.0.0 |
| Theo dõi (tuỳ chọn) | Spring Actuator + Prometheus + Grafana |

---

## 2. Các ý chính / tính năng

### 2.1. Nhóm MVP (bắt buộc, làm trước)

- Đăng ký / đăng nhập bằng JWT (access token + refresh token).
- Quản lý hồ sơ bệnh nhân (patient profile).
- Xem lịch khám theo khoa / bác sĩ, đặt lịch khám (booking).
- Thanh toán viện phí (mô phỏng, không cần cổng thanh toán thật).
- Xem lịch sử khám bệnh.
- Trang quản trị cơ bản (admin quản lý khoa, bác sĩ, phòng khám).

### 2.2. Nhóm điểm nhấn system design (làm sau MVP, đầu tư kỹ nhất)

- **Chống race condition khi đặt lịch & thanh toán**: optimistic locking (`@Version`),
  unique constraint DB, idempotency key cho API thanh toán.
- **Hàng đợi bệnh nhân theo khoa**: mỗi khoa 1 priority queue (ưu tiên theo thời gian đăng ký
  hoặc mức độ khẩn cấp), xử lý bất đồng bộ, có thể publish event qua message queue.
- **CI/CD hoàn chỉnh**: build → unit test → integration test (Testcontainers) → build Docker
  image → (tuỳ chọn) deploy tự động.

### 2.3. Nhóm mở rộng (tuỳ chọn, chỉ làm nếu còn thời gian)

- Message queue (RabbitMQ) cho event hàng đợi bệnh nhân.
- 1 primary + 1 read-replica Postgres (học DB replication ở quy mô nhỏ).
- Chatbot hướng dẫn thao tác hệ thống (LangGraph, RAG đơn giản).
- API `/v2` cho đúng 1 endpoint có breaking change, kèm giải thích deprecation.

---

## 3. Kiến trúc tổng thể

```mermaid
flowchart TB
    subgraph Client
        WEB[React Web App]
    end

    subgraph Backend["Spring Boot Backend (Monolith - Layered Architecture)"]
        CTRL[Controller Layer]
        SVC[Service Layer]
        REPO[Repository Layer / JPA]
    end

    DB[(PostgreSQL - Supabase)]
    MQ[(Message Queue - RabbitMQ, optional)]

    WEB -->|REST API + JWT| CTRL
    CTRL --> SVC
    SVC --> REPO
    REPO --> DB
    SVC -.->|publish event, optional| MQ
    MQ -.->|consume event, optional| SVC
```

**Nguyên tắc:** monolith layered architecture (Controller → Service → Repository → Entity),
KHÔNG dùng microservices / API Gateway vì không có nhiều service độc lập để route.

---

## 4. Cấu trúc thư mục chi tiết (hiện tại)

```
Hospital_Management/
├── .env                                    # DB credentials (Supabase), MoMo keys, JWT secret
├── .gitignore                              # Java, Maven, Node.js, IDEs, Docker, Firebase
├── .gitattributes
├── .github/
│   └── workflows/
│       └── ci.yml                          # GitHub Actions: build + run API tests on push
├── docker-compose.yml                      # EMPTY — chưa implement
├── pom.xml                                 # Root Maven POM (multi-module: backend)
├── springboot_architecture.png
├── README.md
├── plan.md                                 # chính là file này
├── TrialAndError/                                # bug log & fixes (divided by session)
│   ├── 01_session1_app_startup.md                # Issues 1-6: YAML, env vars, Firebase, Mail, Cloudinary
│   ├── 02_session2_api_tests.md                  # Issues 7-13: auth flow, exception handlers
│   ├── 03_session3_cicd.md                       # Issues 14-15: .gitignore, CI DB seeding
│   ├── 04_session4_k6_loadtests.md               # Issues 16-18: k6 assertions, metrics, docs
│   ├── 05_session5_loadtest_methodology.md       # Issues 19-22: otp-test security, DB isolation, BCrypt
│   ├── 06_session6_backend_unit_tests.md         # Issues 23-30: Lombok, compilation, test setup
│   └── 07_session7_ci_and_compilation_fixes.md   # Issues 31-36: CI DB, MessageRepository, stubs
├── work_on_improvement.md                        # improvement notes
│
├── backend/
│   ├── .env                                # DB/JWT secrets (local dev copy)
│   ├── Dockerfile                          # EMPTY
│   ├── .mvn/wrapper/maven-wrapper.properties
│   ├── mvnw                                # Maven wrapper (Unix)
│   ├── mvnw.cmd                            # Maven wrapper (Windows)
│   ├── pom.xml                             # Spring Boot 4.1.0, Java 21, 14 dependencies
│   │
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/Hospital/api/
│   │   │   │   ├── HospitalApplication.java
│   │   │   │   │
│   │   │   │   ├── config/
│   │   │   │   │   ├── FirebaseConfig.java                # @ConditionalOnProperty(firebase.enabled=true)
│   │   │   │   │   ├── FirebaseFallbackConfig.java        # dummy FirebaseMessaging when Firebase disabled
│   │   │   │   │   └── MomoConfig.java                    # MoMo HMAC-SHA256 signature
│   │   │   │   │
│   │   │   │   ├── constant/                              # 21 enum/constant files
│   │   │   │   │   ├── ConversationState.java, Degree.java, Fee.java
│   │   │   │   │   ├── Gender.java, HospitalAdmissionState.java
│   │   │   │   │   ├── MedicalExamState.java, MedicalTestState.java
│   │   │   │   │   ├── MedicineUnit.java, MessageDirection.java
│   │   │   │   │   ├── NotificationState.java, NurseType.java
│   │   │   │   │   ├── PaymentMethod.java, PaymentType.java
│   │   │   │   │   ├── Role.java, RoleCommon.java, RoomType.java
│   │   │   │   │   ├── ScheduleSession.java, ScheduleType.java
│   │   │   │   │   ├── ServiceType.java, TransactionStatus.java
│   │   │   │   │   └── DateCommon.java                    # Date utility (excluded from commit)
│   │   │   │   │
│   │   │   │   ├── controller/
│   │   │   │   │   ├── AuthController.java               # 371 lines — 17 endpoints
│   │   │   │   │   ├── ChatController.java               # Chat/messaging endpoints
│   │   │   │   │   ├── HelloController.java              # Hello/test endpoint
│   │   │   │   │   ├── DevTestController.java            # Dev testing endpoints
│   │   │   │   │   ├── admin/
│   │   │   │   │   │   ├── DepartmentAdminController.java
│   │   │   │   │   │   ├── DoctorAdminController.java
│   │   │   │   │   │   └── StatisticsAdminController.java
│   │   │   │   │   ├── doctor/
│   │   │   │   │   │   ├── DoctorScheduleController.java
│   │   │   │   │   │   └── MedicalExamController.java
│   │   │   │   │   └── patient/
│   │   │   │   │       ├── BookingController.java
│   │   │   │   │       ├── PatientProfileController.java
│   │   │   │   │       └── TransactionController.java
│   │   │   │   │
│   │   │   │   ├── dto/
│   │   │   │   │   ├── PayMedicalTestRequest.java
│   │   │   │   │   ├── request/                          # 23 request DTOs
│   │   │   │   │   │   ├── LoginRequest.java
│   │   │   │   │   │   ├── RegisterRequest.java
│   │   │   │   │   │   ├── BookingRequest.java
│   │   │   │   │   │   ├── ChangePasswordRequest.java
│   │   │   │   │   │   ├── ForgetPasswordRequest.java
│   │   │   │   │   │   ├── ForgetPasswordDataRequest.java
│   │   │   │   │   │   ├── CheckAccountExistRequest.java
│   │   │   │   │   │   ├── CheckWalletCodeRequest.java
│   │   │   │   │   │   ├── OpenWalletRequest.java
│   │   │   │   │   │   ├── TopUpWalletRequest.java
│   │   │   │   │   │   ├── CreatePatientProfileRequest.java
│   │   │   │   │   │   ├── AddPatientProfileRequest.java
│   │   │   │   │   │   ├── SendOTPPatientProfileRequest.java
│   │   │   │   │   │   ├── RefundDataRequest.java
│   │   │   │   │   │   ├── MedicineReminderRequest.java
│   │   │   │   │   │   ├── MedicineReminderDetailsRequest.java
│   │   │   │   │   │   ├── RemoteLogoutRequest.java
│   │   │   │   │   │   ├── UpdateDeviceInfoRequest.java
│   │   │   │   │   │   ├── UpdateInfoRequest.java
│   │   │   │   │   │   ├── PaymentRequest.java
│   │   │   │   │   │   ├── admin/
│   │   │   │   │   │   │   ├── AddRatingRequest.java
│   │   │   │   │   │   │   ├── CreateDepartmentRequest.java
│   │   │   │   │   │   │   ├── CreateDistrictRequest.java
│   │   │   │   │   │   │   └── CreateMedicineRequest.java
│   │   │   │   │   │   ├── cashier/
│   │   │   │   │   │   ├── chat/
│   │   │   │   │   │   │   ├── AcceptConversationRequest.java
│   │   │   │   │   │   │   └── SendMessageRequest.java
│   │   │   │   │   │   ├── doctor/
│   │   │   │   │   │   ├── headdoctor/
│   │   │   │   │   │   ├── headnurse/
│   │   │   │   │   │   └── nurse/
│   │   │   │   │   └── response/                         # 14 response DTOs
│   │   │   │   │       ├── GeneralResponse.java
│   │   │   │   │       ├── CheckTokenResponse.java
│   │   │   │   │       ├── CheckBookingRefundResponse.java
│   │   │   │   │       ├── BookingItemResponse.java
│   │   │   │   │       ├── AccountBookingResponse.java
│   │   │   │   │       ├── DeviceResponse.java
│   │   │   │   │       ├── admin/
│   │   │   │   │       │   ├── AccountResponse.java
│   │   │   │   │       │   ├── DoctorScheduleRoomResponse.java
│   │   │   │   │       │   ├── FilteredAccountsResponse.java
│   │   │   │   │       │   ├── MedicalRecordResponse.java
│   │   │   │   │       │   ├── PatientProfileResponse.java
│   │   │   │   │       │   └── PrescriptionItemResponse.java
│   │   │   │   │       └── chat/
│   │   │   │   │           ├── ConversationResponse.java
│   │   │   │   │           └── MessagesResponse.java
│   │   │   │   │
│   │   │   │   ├── entity/                               # 40 entity files — ALL IMPLEMENTED
│   │   │   │   │   ├── Account.java
│   │   │   │   │   ├── Staff.java                        # SINGLE_TABLE inheritance (dtype)
│   │   │   │   │   ├── Doctor.java, Nurse.java, Admin.java, Cashier.java
│   │   │   │   │   ├── Pharmacist.java, SupportAgent.java, LaboratoryTechnician.java
│   │   │   │   │   ├── Patient.java, PatientProfile.java
│   │   │   │   │   ├── Department.java, Room.java
│   │   │   │   │   ├── DoctorSchedule.java, TimeSlot.java, Booking.java
│   │   │   │   │   ├── MedicalExaminationRecord.java
│   │   │   │   │   ├── Prescription.java, PrescriptionItem.java
│   │   │   │   │   ├── MedicalTest.java, MedicalService.java
│   │   │   │   │   ├── HospitalAdmission.java, HospitalizationDetail.java
│   │   │   │   │   ├── Discharge.java, Rating.java, Transaction.java
│   │   │   │   │   ├── Medicine.java, TreatmentMedicine.java
│   │   │   │   │   ├── MedicineReminder.java, MedicineReminderDetail.java
│   │   │   │   │   ├── NurseSchedule.java
│   │   │   │   │   ├── Notification.java
│   │   │   │   │   ├── Conversation.java, Message.java
│   │   │   │   │   ├── Device.java, TemporaryUser.java
│   │   │   │   │   ├── Province.java, District.java, Ward.java, Nation.java
│   │   │   │   │
│   │   │   │   ├── repository/                           # 12 JPA repositories
│   │   │   │   │   ├── AccountRepository.java            # native SQL + derived queries
│   │   │   │   │   ├── BookingRepository.java            # booking queries
│   │   │   │   │   ├── ConversationRepository.java       # chat conversation queries
│   │   │   │   │   ├── DeviceRepository.java
│   │   │   │   │   ├── DoctorRepository.java             # booking queries, top-5 by rating
│   │   │   │   │   ├── DoctorScheduleRepository.java     # availability lookups
│   │   │   │   │   ├── MessageRepository.java            # chat message queries
│   │   │   │   │   ├── NotificationRepository.java       # notification queries
│   │   │   │   │   ├── PatientProfileRepository.java     # search by name/identity/phone
│   │   │   │   │   ├── StaffRepository.java              # paginated staff search
│   │   │   │   │   ├── TemporaryUserRepository.java      # lookup by phone
│   │   │   │   │   └── TransactionRepository.java        # transaction queries
│   │   │   │   │
│   │   │   │   ├── security/
│   │   │   │   │   ├── JwtTokenProvider.java             # 76 lines — HMAC-SHA, 7-day expiry
│   │   │   │   │   ├── JwtAuthenticationFilter.java      # JWT filter + device authorization
│   │   │   │   │   ├── CustomUserDetails.java            # 83 lines — role resolution logic
│   │   │   │   │   ├── CustomUserDetailsService.java     # loads user by phone/email
│   │   │   │   │   └── SecurityConfig.java               # JWT filter chain, public endpoints
│   │   │   │   │
│   │   │   │   ├── error/
│   │   │   │   │   ├── BadRequestException.java          # errorCode field (default 400)
│   │   │   │   │   ├── NotFoundException.java
│   │   │   │   │   ├── AccessDeniedException.java        # custom, not Spring's
│   │   │   │   │   └── CloudinaryUploadException.java
│   │   │   │   │
│   │   │   │   ├── exception/
│   │   │   │   │   ├── GlobalExceptionHandler.java       # BadRequest(400), NotFound(404),
│   │   │   │   │   │                                    # AccessDenied(403), Exception(500)
│   │   │   │   │   ├── SlotAlreadyBookedException.java
│   │   │   │   │   └── DuplicatePaymentException.java
│   │   │   │   │
│   │   │   │   ├── queue/
│   │   │   │   │   ├── DepartmentQueueManager.java
│   │   │   │   │   └── QueueEventPublisher.java
│   │   │   │   │
│   │   │   │   └── services/
│   │   │   │       ├── IAccountServices.java             # 51 lines — 24 methods
│   │   │   │       ├── IChatServices.java                # Chat/messaging interface
│   │   │   │       ├── ICloudinaryServices.java
│   │   │   │       ├── IDeviceServices.java
│   │   │   │       ├── IFirebaseServices.java
│   │   │   │       ├── IMSGraphServices.java
│   │   │   │       ├── IOTPServices.java
│   │   │   │       └── impl/
│   │   │   │           ├── AccountServicesImpl.java      # 557 lines
│   │   │   │           ├── ChatServicesImpl.java         # Chat/messaging impl (excluded)
│   │   │   │           ├── CloudinaryServicesImpl.java
│   │   │   │           ├── DeviceServicesImpl.java
│   │   │   │           ├── FirebaseServicesImpl.java     # @ConditionalOnProperty
│   │   │   │           ├── MSGraphServicesImpl.java
│   │   │   │           ├── NoOpFirebaseServicesImpl.java # no-op when Firebase disabled
│   │   │   │           └── OTPServicesImpl.java
│   │   │   │
│   │   │   └── resources/
│   │   │       ├── application.yml                       # PostgreSQL, JPA, Flyway, JWT, Firebase, Mail
│   │   │       ├── application-dev.yml                   # EMPTY
│   │   │       ├── application-prod.yml                  # EMPTY
│   │   │       ├── firebase-service-account.json         # EMPTY
│   │   │       └── db/migration/
│   │   │           ├── V1__init_schema.sql               # EMPTY (Hibernate ddl-auto: update)
│   │   │           ├── V2__add_version_columns.sql       # EMPTY
│   │   │           └── V3__add_idempotency_key_table.sql # EMPTY
│   │   │
│   │   └── test/
│   │       ├── java/com/theduckclone/api/                # NOTE: package mismatch (main = com.Hospital.api)
│   │       │   ├── unit/
│   │       │   │   ├── BookingServiceTest.java
│   │       │   │   └── PaymentServiceTest.java
│   │       │   └── integration/
│   │       │       ├── BookingConcurrencyIT.java
│   │       │       └── PaymentIdempotencyIT.java
│   │       └── resources/
│   │           └── application-test.yml                  # EMPTY
│
├── frontend/                                             # React Native / Expo app
│   ├── App.tsx                                           # root component with navigation
│   ├── index.ts                                          # Expo entry point
│   ├── app.json                                          # Expo config
│   ├── package.json                                      # React Native + Expo dependencies
│   ├── tsconfig.json
│   ├── jest.config.js
│   ├── LICENSE
│   ├── AGENTS.md, CLAUDE.md
│   ├── assets/                                           # icon.png, splash-icon.png, favicon.png
│   ├── frontend_test/                                    # Jest test suite (moved from root)
│   │   ├── package.json
│   │   ├── tsconfig.json
│   │   ├── jest.config.js
│   │   └── __tests__/
│   │       ├── api.test.ts
│   │       ├── components.test.ts
│   │       ├── theme.test.ts
│   │       └── types.test.ts
│   │
│   └── src/
│       ├── types/index.ts                                # TypeScript type definitions
│       ├── theme/index.ts                                # color palette, typography, spacing
│       ├── services/api.ts                               # Axios instance + API endpoints
│       │
│       ├── components/
│       │   ├── common/
│       │   │   ├── Button.tsx
│       │   │   ├── Card.tsx
│       │   │   └── Input.tsx
│       │   └── layout/
│       │       └── Header.tsx
│       │
│       └── screens/
│           ├── auth/
│           │   ├── LoginScreen.tsx
│           │   ├── RegisterScreen.tsx
│           │   └── ForgotPasswordScreen.tsx
│           ├── dashboard/
│           │   └── DashboardScreen.tsx
│           └── home/
│               └── HomeScreen.tsx
│
├── test/                                                 # API integration tests (shell-based)
│   ├── unit_test/
│   │   └── test_auth_api.sh                              # 31 curl-based tests
│   └── db_test/
│       └── test_db.sql                                   # schema verification
│
├── k6/                                                   # Load testing suite
│   ├── helpers.js                                        # shared utils, metrics, setup
│   ├── auth-load-test.js                                 # baseline load (20 VUs)
│   ├── auth-stress-test.js                               # scalability (10→200 VUs)
│   ├── auth-spike-test.js                                # burst traffic (5→100→5 VUs)
│   ├── auth-error-test.js                                # error handling (10 VUs)
│   ├── booking-race-condition.js                         # EMPTY
│   ├── payment-idempotency.js                            # EMPTY
│   ├── measurement.md                                    # metrics guide & thresholds
│   └── results/                                          # output dir (.gitkeep)
│
└── docs/
    └── plan.md                                           # chính là file này
```

### 4.1. Tổng kết hiện trạng theo thư mục

| Thư mục | Tổng file | Đã implement | EMPTY/Placeholder |
|---|---|---|---|
| **Backend** | | | |
| controller/ | 13 | 13 (AuthController + ChatController + HelloController + DevTestController + admin/3 + doctor/2 + patient/3) | 0 |
| services/ | 15 | 15 (7 interfaces + 8 impls) | 0 |
| repository/ | 12 | 12 (Account, Booking, Conversation, Device, Doctor, DoctorSchedule, Message, Notification, PatientProfile, Staff, TemporaryUser, Transaction) | 0 |
| security/ | 5 | 5 (JwtTokenProvider, JwtAuthFilter, CustomUserDetails, CustomUserDetailsService, SecurityConfig) | 0 |
| config/ | 3 | 3 (FirebaseConfig, FirebaseFallbackConfig, MomoConfig) | 0 |
| entity/ | 40 | 40 | 0 |
| constant/ | 21 | 21 (includes DateCommon, MessageDirection) | 0 |
| dto/request/ | 27+ | 27+ (21 root + 4 admin + 2 chat + 5 empty subpackages) | 0 |
| dto/response/ | 14 | 14 (6 root + 6 admin + 2 chat) | 0 |
| error/ | 4 | 4 | 0 |
| exception/ | 3 | 3 (GlobalExceptionHandler, SlotAlreadyBookedException, DuplicatePaymentException) | 0 |
| queue/ | 2 | 0 | 2 |
| resources/ | 7 | 1 (application.yml) | 6 (dev/prod yml, firebase json, 3 SQL migrations) |
| test/ | 5 | 0 | 5 (4 Java tests + application-test.yml) |
| **Frontend** | | | |
| src/ (source) | 12 | 12 (5 screens, 4 components, 1 service, 1 types, 1 theme) | 0 |
| Config/meta | 8 | 8 | 0 |
| **Frontend Test** | | | |
| __tests__/ | 4 | 4 (api, components, theme, types) | 0 |
| **k6/** | 9 | 7 (helpers + 4 auth tests + measurement.md + results/) | 2 (booking-race-condition, payment-idempotency) |
| **test/** (shell) | 2 | 2 (test_auth_api.sh 31 tests, test_db.sql) | 0 |
| **CI/CD** | 1 | 1 (ci.yml) | 0 |
| **Root config** | 4 | 3 (.env, .gitignore, pom.xml) | 1 (docker-compose.yml) |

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

    BOOKING ||--o{ TRANSACTION : paid_by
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
- **Patient独立于Account**: `Patient` là entity riêng (mã bệnh nhân `BN...`), `PatientProfile` là "hồ sơ đặt khám" linking Account → Patient. 1 Account có nhiều PatientProfile (đặt khám cho người thân).
- **TimeSlot composite ID**: `timeSlotId` là String dạng `timeId-doctorScheduleId`, không dùng UUID tự sinh.
- **Booking.many-to-one Transaction**: Thay vì 1:1, Booking trỏ đến Transaction — cho phép refund tạo Transaction mới liên kết. Booking cũng lưu `refundedTransactionId` + `refundedConversationId` cho flow refund.
- **Transaction table**: Table name là `transactions` (có 's'), không phải `transaction`.
- **HospitalAdmission fee tracking**: Theo dõi đầy đủ roomFee, debtFee, paidFee, totalFee, dischargeFee (nullable Double) cho thanh toán từng bước.
- **Address hierarchy**: Province → District → Ward (3 cấp địa giới hành chính), Nation là bảng lookup quốc tịch riêng.
- **Prescription dual source**: Prescription có thể link đến MedicalExaminationRecord (khám ngoại trú) HOẶC Discharge (khám nội trú/xuất viện) — hoặc cả hai.
- **Geographic tables**: Province, District, Ward dùng `int` auto-generated ID, không dùng UUID.
- **Device tracking**: Device có cả `firstAccessedAt` và `lastAccessedAt` để theo dõi phiên sử dụng.
- **TreatmentMedicine**: Có boolean `night` (không có trong plan cũ), cho phép phân biệt 4 buổi trong ngày.
- **Booking → Transaction**: OneToMany (1 booking có thể có nhiều transaction — refund tạo transaction mới), KHÔNG phải OneToOne.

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
    Booking "1" --> "0..*" Transaction : paid_by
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

---

## 9. Lộ trình phát triển (Roadmap)

| Giai đoạn | Nội dung | Mục tiêu |
|---|---|---|
| **1. Nền tảng** | Backend + frontend chạy đúng, JWT chuẩn, CRUD cơ bản, Account login/register đã implemented | Có sản phẩm chạy được end-to-end |
| **2. Đào sâu** | Race condition thanh toán/đặt lịch + hàng đợi ưu tiên theo khoa + payment gateway (VNPay/MoMo) | Điểm nhấn kỹ thuật, viết rõ trade-off |
| **3. Vận hành** | Docker + test + GitHub Actions CI/CD, Supabase làm Postgres host | Thể hiện tư duy engineering, không chỉ code chạy |
| **4. Mở rộng (tuỳ chọn)** | Message queue, DB read-replica, chatbot LangGraph, API v2 | Chỉ làm nếu còn thời gian, phải gắn vấn đề thật |

### Hiện trạng chi tiết (cập nhật 03/09/2026)

#### Đã hoàn thành:
- **40 entity files** đã define đầy đủ: Account, Staff + 7 subclasses (Doctor, Nurse, Admin, Cashier, Pharmacist, SupportAgent, LaboratoryTechnician), Patient, PatientProfile, Department, Room, DoctorSchedule, TimeSlot, Booking, MedicalExaminationRecord, Prescription, PrescriptionItem, MedicalTest, HospitalAdmission, HospitalizationDetail, Discharge, Rating, Transaction, Medicine, MedicalService, NurseSchedule, TreatmentMedicine, MedicineReminder, MedicineReminderDetail, Notification, Conversation, Message, Device, TemporaryUser, Province, District, Ward, Nation.
- **19 constant/enum files** đã define đầy đủ: Role, RoleCommon, TransactionStatus, PaymentMethod, PaymentType, Gender, Degree, RoomType, ScheduleSession, ScheduleType, MedicalExamState, MedicalTestState, HospitalAdmissionState, MedicineUnit, NurseType, ServiceType, NotificationState, ConversationState, Fee.
- **Auth flow end-to-end**: `AuthController` (360 lines, 16 endpoints) + `IAccountServices` + `AccountServicesImpl` (557 lines) — login, register, OTP, wallet, device management, remote logout, profile update.
- **AccountRepository** (74 lines): native SQL query + derived queries, hỗ trợ search accounts by role, name, deleted status.
- **Security layer**: `JwtTokenProvider` (HMAC-SHA, 7-day expiry) + `CustomUserDetails` (role resolution từ Staff subclass).
- **MoMo config**: `MomoConfig` với HMAC-SHA256 signature.
- **DTO layer đầy đủ**: 19 request DTOs + 11 response DTOs (bao gồm admin subpackage).
- **application.yml**: PostgreSQL (Supabase), JPA, Flyway, MoMo, JWT config.

#### Chưa hoàn thành (cần làm tiếp):

**Backend:**
- **9/10 controllers rỗng**: DepartmentController, BookingController, PatientProfileController, TransactionController, DoctorScheduleController, MedicalExamController, DepartmentAdminController, DoctorAdminController, StatisticsAdminController.
- **5 service interfaces chưa tạo file**: IOTPServices, IFirebaseServices, IMSGraphServices, IDeviceServices, ICloudinaryServices (được import trong AccountServicesImpl nhưng chưa có file).
- **5 repositories chưa tạo file**: DoctorScheduleRepository, PatientProfileRepository, DoctorRepository, StaffRepository, TemporaryUserRepository (được reference trong AccountServicesImpl nhưng chưa có file).
- **2 security classes chưa tạo file**: JwtAuthenticationFilter (cần thiết cho Spring Security filter chain), CustomUserDetailsService.
- **3 config files rỗng**: SecurityConfig, CorsConfig, OpenApiConfig.
- **3 exception classes rỗng**: GlobalExceptionHandler, SlotAlreadyBookedException, DuplicatePaymentException.
- **2 error classes referenced nhưng chưa tạo file**: AccessDeniedException, NotFoundException (import trong AccountServicesImpl).
- **2 queue classes rỗng**: DepartmentQueueManager, QueueEventPublisher.
- **3 Flyway migration files rỗng**: V1__init_schema.sql, V2__add_version_columns.sql, V3__add_idempotency_key_table.sql (hiện tại Hibernate ddl-auto: update quản lý schema).
- **application-dev.yml, application-prod.yml rỗng**.
- **PaymentRequest.java rỗng**.

**Frontend:**
- **Tất cả files rỗng**: package.json, Dockerfile, axiosClient.ts, auth.api.ts, booking.api.ts, payment.api.ts.
- Chưa có React components, pages, routing, state management.

**Testing:**
- **4 test files rỗng**: BookingServiceTest.java, PaymentServiceTest.java, BookingConcurrencyIT.java, PaymentIdempotencyIT.java.
- **Package mismatch**: Tests dùng `com.theduckclone.api` thay vì `com.Hospital.api`.
- **application-test.yml rỗng**.

**DevOps:**
- **docker-compose.yml rỗng**.
- **Dockerfile (backend) rỗng**.
- **ci.yml rỗng**.
- **k6 scripts rỗng**: booking-race-condition.js, payment-idempotency.js.

#### Vấn đề kỹ thuật cần xử lý:
1. **Package name mismatch**: Main code = `com.Hospital.api`, Tests = `com.theduckclone.api`.
2. **Missing dependencies trong pom.xml**: `spring-boot-starter-test` không có, chỉ có `spring-boot-starter-webmvc-test`. Cần thêm `spring-boot-starter-test` cho unit/integration tests.
3. **Hibernate ddl-auto: update**: Flyway enabled nhưng migrations rỗng — hiện tại Hibernate tự tạo/cập nhật schema. Cần chuyển sang Flyway-managed schema trước khi production.
4. **Missing service interfaces**: Code import `IOTPServices`, `IFirebaseServices`, `IMSGraphServices`, `IDeviceServices`, `ICloudinaryServices` nhưng file chưa tồn tại — project sẽ không compile được.

**Loại khỏi kế hoạch:** viết lại UI bằng Flutter/RN thay thế, API Gateway khi chưa có
microservices, chia DB slave theo loại client (web/mobile) — các ý này không giải quyết vấn đề
thật của dự án và dễ bị hỏi ngược khi phỏng vấn.

---

## 10. Definition of Done cho từng giai đoạn

- **Giai đoạn 1 xong khi:** đăng ký/đăng nhập (đã xong), Patient Profile CRUD, đặt lịch, xem lịch sử khám hoạt động đúng qua UI, có Swagger/OpenAPI docs cho API. Cần hoàn thành: 9 controllers rỗng, 5 service interfaces, 5 repositories, SecurityConfig, JwtAuthenticationFilter, GlobalExceptionHandler.
- **Giai đoạn 2 xong khi:** chạy k6 bắn 200 request đồng thời vào 1 `TimeSlot`, query DB xác
  nhận **0 double-booking**; test tương tự cho thanh toán xác nhận **0 double-charge**; tích hợp
  VNPay/MoMo sandbox; có bảng so sánh trước/sau (latency, error rate) trong README.
- **Giai đoạn 3 xong khi:** push code lên GitHub tự động chạy test + build Docker image; có thể
  `docker-compose up` chạy toàn bộ hệ thống ở máy khác chỉ với 1 lệnh.
- **Giai đoạn 4:** đánh giá riêng theo từng hạng mục, không bắt buộc để coi dự án "hoàn thành".
