# Hospital Management System — Development Plan

## Current Status: Backend Core Services Complete

---

## Tech Stack

| Layer       | Technology                                          |
| ----------- | --------------------------------------------------- |
| Backend     | Java 21, Spring Boot 4.1.0, Spring Data JPA         |
| Database    | PostgreSQL 15 (Supabase hosted)                     |
| Migrations  | Flyway (V1–V3 placeholder files)                    |
| Auth        | Spring Security + JWT (custom `JwtTokenProvider`)    |
| Frontend    | React, TypeScript (minimal scaffold)                |
| Email       | Spring Mail + MS Graph API (Azure AD integration)   |
| File Upload | Cloudinary                                           |
| Push        | Firebase Cloud Messaging (FCM)                       |
| Payment     | MoMo wallet integration                             |
| Load Test   | k6 scripts                                           |
| CI          | GitHub Actions                                       |
| Infra       | Docker Compose + Dockerfiles (backend & frontend)    |

---

## Backend — What's Built (132 Java files)

### 1. Entity Layer (30+ JPA entities)

**Core domain:**
- `Account` — auth entity with OTP fields (`String otp`, timestamps, retry count)
- `Staff` (superclass) → `Doctor`, `Nurse`, `Pharmacist`, `Admin`, `Cashier`, `LaboratoryTechnician`, `SupportAgent`
- `Patient`, `PatientProfile` — patient data + profile with OTP support
- `TemporaryUser` — pre-registration OTP verification

**Clinical:**
- `Department`, `Room`, `Ward`, `TimeSlot`
- `DoctorSchedule`, `NurseSchedule`
- `MedicalExaminationRecord`, `MedicalTest`, `MedicalService`
- `Prescription`, `PrescriptionItem`, `Medicine`, `TreatmentMedicine`
- `MedicineReminder`, `MedicineReminderDetail`
- `HospitalAdmission`, `HospitalizationDetail`, `Discharge`
- `Booking`
- `Notification`
- `Conversation`, `Message`
- `Rating`

**Geography:** `Nation`, `Province`, `District`
**Payment:** `Transaction`
**Device:** `Device`

### 2. Enum Constants (19)

`Role`, `RoleCommon`, `Gender`, `Degree`, `ScheduleType`, `ScheduleSession`, `ServiceType`, `RoomType`, `NurseType`, `PaymentType`, `PaymentMethod`, `TransactionStatus`, `MedicalExamState`, `MedicalTestState`, `HospitalAdmissionState`, `NotificationState`, `ConversationState`, `MedicineUnit`, `Fee`

### 3. Repositories (6)

| Repository               | Key queries                                           |
| ------------------------ | ----------------------------------------------------- |
| `AccountRepository`      | find by email/phone                                   |
| `DoctorRepository`       | booking queries (department + schedule filtering), top-5 by rating |
| `DoctorScheduleRepository` | availability lookups, date-range queries            |
| `PatientProfileRepository` | search by name/identity/phone                       |
| `StaffRepository`        | paginated staff search with type filtering            |
| `TemporaryUserRepository` | lookup by phone                                      |

> **Note:** `StaffRepository.findFullTextSearchByFullNameAndDeletedIn` and `PatientProfileRepository.findPatientProfilesByInfo` use SQL Server `FREETEXT`/`FREETEXTTABLE` — needs rewrite for Postgres (`to_tsvector`/`to_tsquery`).

### 4. Service Interfaces (6) + Implementations (4)

| Interface            | Implementation           | Status         |
| -------------------- | ------------------------ | -------------- |
| `IAccountServices`   | `AccountServicesImpl`    | ✅ Complete    |
| `IOTPServices`       | `OTPServicesImpl`        | ✅ Complete    |
| `ICloudinaryServices`| `CloudinaryServicesImpl` | ✅ Complete    |
| `IMSGraphServices`   | `MSGraphServicesImpl`    | ✅ Complete    |
| `IDeviceServices`    | — (interface only)       | ⬜ Stub        |
| `IFirebaseServices`  | — (interface only)       | ⬜ Stub        |

**OTP system:**
- 6-digit string OTPs (changed from `int` to `String` on `Account` and `TemporaryUser`)
- 5-minute validity window, max 5 attempts
- Reuse existing OTP if generated < 5 min ago (Account only)
- Separate flows: Account, TemporaryUser, PatientProfile

**Cloudinary:** upload from `MultipartFile` or `File`, auto resource type, unique filenames

**MS Graph:** create Azure AD users with license assignment, send emails via Spring Mail fallback

**Account Services:** login, register, send OTP, verify OTP, forget password, change password, remote logout, CRUD

### 5. Controllers (7)

| Controller                     | Scope                              |
| ------------------------------ | ---------------------------------- |
| `AuthController`               | login, register, OTP, password     |
| `DepartmentController`         | public department listing          |
| `DepartmentAdminController`    | admin CRUD for departments         |
| `DoctorAdminController`        | admin CRUD for doctors             |
| `StatisticsAdminController`    | admin dashboard stats              |
| `DoctorScheduleController`     | doctor schedule management         |
| `MedicalExamController`        | medical examination records        |
| `BookingController`            | patient booking flow               |
| `PatientProfileController`     | patient profile management         |
| `TransactionController`        | patient transactions/payments      |

### 6. Security

- `JwtTokenProvider` — token generation/validation
- `CustomUserDetails` — Spring Security user principal
- `SecurityConfig` — filter chain configuration
- `AccessDeniedException` — custom 403 handler (added cause constructor)

### 7. Error Handling

- `NotFoundException` — 404 (added cause constructor)
- `BadRequestException` — 400
- `AccessDeniedException` — 403
- `CloudinaryUploadException` — upload failures (now wraps cause)
- `GlobalExceptionHandler` — `@RestControllerAdvice`
- `SlotAlreadyBookedException`, `DuplicatePaymentException` — domain exceptions

### 8. Configuration

- `CorsConfig` — CORS rules
- `SecurityConfig` — Spring Security filter chain
- `OpenApiConfig` — Swagger/OpenAPI
- `MomoConfig` — MoMo payment config

### 9. Queue System

- `DepartmentQueueManager` — manages doctor queue per department
- `QueueEventPublisher` — publishes queue events

---

## Database

- **Provider:** Supabase (PostgreSQL 15)
- **Migrations:** Flyway V1, V2, V3 (currently empty placeholder files)
- **Schema:** defined via JPA entities + `spring.jpa.hibernate.ddl-auto`
- **Connection pooling:** Supabase pooler (transaction mode)

### Key config (`application.yml`):
```yaml
spring:
  mail:
    host: ${MAIL_HOST}
    port: ${MAIL_PORT}
    username: ${MAIL_USERNAME}
    password: ${MAIL_PASSWORD}
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: update
cloudinary:
  url: ${CLOUDINARY_URL}
```

---

## Frontend (Minimal)

- `axiosClient.ts` — Axios instance with interceptors
- `auth.api.ts` — auth API endpoints
- `booking.api.ts` — booking API endpoints
- `payment.api.ts` — payment API endpoints
- Dockerfile (multi-stage build)
- `package.json` — React + TypeScript deps

---

## Infrastructure

- `docker-compose.yml` — placeholder (not yet configured)
- `backend/Dockerfile` — multi-stage Maven build
- `frontend/Dockerfile` — multi-stage Node build
- `.github/workflows/ci.yml` — GitHub Actions CI

---

## Pending / TODO

### High Priority
- [ ] **Flyway migrations** — V1–V3 are empty; generate schema from JPA or write explicit SQL
- [ ] **Postgres full-text search** — rewrite `FREETEXT`/`FREETEXTTABLE` queries for Supabase
- [ ] **Implement `IDeviceServices`** — interface defined, no impl yet
- [ ] **Implement `IFirebaseServices`** — interface defined, no impl yet
- [ ] **`CloudinaryServicesImpl.uploadFile(File)`** — has a bug: checks `file.exists()` (should be `!file.exists()`)
- [ ] **JWT_SECRET** — needs real value in production `.env`

### Medium Priority
- [ ] Complete frontend pages (React components, routing, state)
- [ ] Add unit/integration tests
- [ ] Configure `docker-compose.yml` for local dev
- [ ] Email templates for OTP
- [ ] Cloudinary folder structure / cleanup policies

### Low Priority
- [ ] API documentation (Swagger annotations)
- [ ] Rate limiting on OTP endpoints
- [ ] Monitoring/observability
- [ ] Deployment pipeline (staging → production)

---

## File Structure

```
backend/src/main/java/com/Hospital/api/
├── config/              # CorsConfig, SecurityConfig, OpenApiConfig, MomoConfig
├── constant/            # 19 enums (Role, Gender, Degree, ScheduleType, etc.)
├── controller/
│   ├── admin/           # DepartmentAdminController, DoctorAdminController, StatisticsAdminController
│   ├── doctor/          # DoctorScheduleController, MedicalExamController
│   ├── patient/         # BookingController, PatientProfileController, TransactionController
│   ├── AuthController
│   └── DepartmentController
├── dto/
│   ├── request/         # 15 request DTOs
│   └── response/        # response DTOs (Account, Booking, Device, etc.)
├── entity/              # 30+ JPA entities
├── error/               # AccessDeniedException, BadRequestException, CloudinaryUploadException, NotFoundException
├── exception/           # GlobalExceptionHandler, SlotAlreadyBookedException, DuplicatePaymentException
├── queue/               # DepartmentQueueManager, QueueEventPublisher
├── repository/          # 6 JPA repositories
├── security/            # JwtTokenProvider, CustomUserDetails
└── services/
    ├── IAccountServices, ICloudinaryServices, IDeviceServices,
    │   IFirebaseServices, IMSGraphServices, IOTPServices
    └── impl/            # AccountServicesImpl, CloudinaryServicesImpl,
                         # MSGraphServicesImpl, OTPServicesImpl
```
