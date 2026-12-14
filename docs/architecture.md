# Architecture

How the system is built: components, backend modules, data model, frontend and tech stack. [Back to README](../README.md).

## How the system fits together

One app talks to one backend. The backend stores data in PostgreSQL and calls outside services
for payments, push messages, files and email. Those outside services are wired in code but need
real credentials before they work.

```mermaid
flowchart LR
    App["Expo app<br/>web, Android, iOS"] -->|"REST + JWT"| API["Spring Boot API<br/>layered monolith"]
    API --> DB[("PostgreSQL")]
    API -->|"payment URL and callbacks"| Pay["MoMo and VNPay"]
    API -->|"push messages and OTP"| FCM["Firebase Cloud Messaging"]
    API -->|"file upload"| Cld["Cloudinary"]
    API -->|"staff mailbox"| MS["Microsoft Graph"]
    Pay -.->|"callback"| API
```

Every API request passes through the same pipeline.

```mermaid
flowchart LR
    R["Request"] --> C["CORS<br/>check"]
    C --> J["JWT filter<br/>signature and<br/>device still valid"]
    J --> S["Role check<br/>PreAuthorize"]
    S --> CT["Controller"]
    CT --> SV["Service<br/>business rules"]
    SV --> RP["Repository"]
    RP --> DB[("PostgreSQL")]
    SV --> O["JSON response<br/>success, message,<br/>data, statusCode"]

    classDef step fill:#E8F4F8,stroke:#0077B6,color:#1B1B1B
    class C,J,S,CT,SV,RP step
```

## Backend modules

Code is grouped by business function. The diagram shows the main dependencies of a booking visit.
The full graph has many more links, because modules call each other's services.

```mermaid
flowchart TB
    account --> staff
    account --> notification
    patient --> account
    booking --> patient
    booking --> schedule
    booking --> payment
    booking --> account
    schedule --> organization
    schedule --> staff
    payment --> booking
    payment --> inpatient
    payment --> account
    examination --> booking
    examination --> pharmacy
    examination --> inpatient
    inpatient --> pharmacy
    rating --> booking
    statistics --> payment
    statistics --> booking
```

| Module | What it covers |
|---|---|
| `account` | Registration, password and OTP login, devices, admin account management |
| `staff` | Doctors, nurses, cashiers, pharmacists, lab technicians, support agents |
| `patient` | Patients and the booking profiles owned by an account |
| `organization` | Departments, rooms, medical services |
| `address` | Provinces, districts, wards, nations |
| `schedule` | Doctor and nurse schedules, time slots |
| `booking` | Appointments, queue numbers, expired booking cleanup |
| `examination` | Medical examination records, lab tests |
| `pharmacy` | Medicines, prescriptions, medicine reminders |
| `inpatient` | Admissions, department transfers, daily treatment, discharge, invoices |
| `payment` | Transactions, wallet, MoMo and VNPay callbacks, cashier payments |
| `rating` | Doctor ratings |
| `chat` | Support conversations and refunds |
| `notification` | In-app notifications for patients, and messages between hospital departments for staff |
| `followup` | Re-examination reminders for patients |
| `statistics` | Admin dashboards and home page figures |

## Data model

These are the core entities and how they relate. Only key fields are shown.

```mermaid
erDiagram
    ACCOUNT ||--o{ PATIENT_PROFILE : owns
    ACCOUNT ||--o{ DEVICE : "logged in on"
    ACCOUNT ||--o{ TRANSACTION : pays
    ACCOUNT |o--o| STAFF : "is a"
    PATIENT ||--o{ PATIENT_PROFILE : "has"
    PATIENT_PROFILE ||--o{ BOOKING : makes
    TIME_SLOT ||--o{ BOOKING : holds
    DOCTOR_SCHEDULE ||--o{ TIME_SLOT : "split into"
    DOCTOR ||--o{ DOCTOR_SCHEDULE : works
    DEPARTMENT ||--o{ DOCTOR : employs
    TRANSACTION ||--o{ BOOKING : "pays for"
    BOOKING |o--o| MEDICAL_EXAMINATION_RECORD : "becomes"
    DOCTOR_SCHEDULE ||--o{ MEDICAL_EXAMINATION_RECORD : "serves"
    MEDICAL_EXAMINATION_RECORD ||--o{ MEDICAL_TEST : orders
    MEDICAL_EXAMINATION_RECORD |o--o| PRESCRIPTION : "may have"
    MEDICAL_EXAMINATION_RECORD |o--o| HOSPITAL_ADMISSION : "may lead to"
    PATIENT_PROFILE ||--o{ HOSPITAL_ADMISSION : "admitted as"

    ACCOUNT {
        UUID userId
        string phoneNumber
        string email
        BigDecimal balance
    }
    PATIENT_PROFILE {
        UUID patientProfileId
        string fullName
        string identityNumber
    }
    BOOKING {
        UUID bookingId
        string bookingCode
        int queueNumber
        boolean cancelled
        boolean deleted
    }
    TIME_SLOT {
        string timeSlotId
        int maxSlot
        int currentSlot
    }
    TRANSACTION {
        UUID transactionId
        BigDecimal amount
        TransactionStatus status
        PaymentType paymentType
    }
    MEDICAL_EXAMINATION_RECORD {
        UUID id
        MedicalExamState state
        string diagnosis
    }
    HOSPITAL_ADMISSION {
        UUID id
        HospitalAdmissionState state
    }
```

`Doctor` and `Nurse` and the other staff types extend `Staff`.

Enums used in the model:

| Enum | Values |
|---|---|
| `PaymentMethod` | `VNPAY`, `MOMO`, `WALLET`, `CASH` |
| `PaymentType` | `BOOKING`, `MEDICAL_TEST`, `TOP_UP`, `REFUND`, `ADVANCE_FEE`, `DISCHARGE` |
| `TransactionStatus` | `PENDING`, `SUCCESS`, `FAILED` |
| `NurseType` | `CLINICAL_NURSE`, `INPATIENT_NURSE` |

## Frontend

One Expo codebase serves web, Android and iOS.

Built now (20 screens in `frontend/src/screens`):

| Area | Screens |
|---|---|
| Sign in | Home, login, register, forgot password, signed-in overview |
| Booking | Departments, doctors, doctor schedule, my bookings, payment (MoMo, VNPay, hospital wallet), payment result |
| Account | Account, change password, patient profiles (list, add, form) |
| Records | Medical records, medical record detail (with ICD-10 codes) |
| Assistant | Assistant chat |
| Admin | Statistics |

The token is kept on the device and checked at app start. Other admin screens and the staff
screens (doctor, nurse, cashier, support) are planned and not built yet.

The frontend is being built in this order.

```mermaid
flowchart LR
    F1["1. Foundation<br/>navigation, login"] --> F2["2. Patient booking"]
    F2 --> F3["3. Patient account<br/>bills, history, chat"]
    F3 --> F4["4. Admin"]
    F4 --> F5["5. Staff<br/>doctor, nurse,<br/>cashier, support"]

    classDef done fill:#E3F6EA,stroke:#2ECC71,color:#1B1B1B
    classDef next fill:#F0F7FA,stroke:#8899AA,color:#1B1B1B
    classDef partial fill:#FFF6E0,stroke:#E0A800,color:#1B1B1B
    class F1,F2 done
    class F3,F4 partial
    class F5 next
```

Patient account (F3) is built except bills and chat, and admin (F4) has only the statistics
screen. Signed-out users see Home, Login, Register and Forgot password. Signed-in users land on the
overview, which links to the screens above. The route set switches when the login state changes.
The diagram below shows the sign-in routes only.

```mermaid
flowchart LR
    subgraph Out["Signed out"]
        H1["Home  /"]
        L["Login  /login"]
        R["Register  /register"]
        F["Forgot password  /forgot-password"]
    end
    subgraph In["Signed in"]
        H2["Home  /"]
        Dash["Overview  /dashboard"]
    end
    H1 -->|"Sign in"| L
    L --> R
    L --> F
    R --> L
    F --> L
    L -->|"login success"| Dash
    R -->|"sign-up success"| Dash
    Dash -->|"Open home"| H2
    H2 -->|"Open overview"| Dash
    Dash -->|"Sign out"| Out
```

Deep links use the `hospitalmanagement://` prefix. The API address comes from
`EXPO_PUBLIC_API_URL` and defaults to `http://localhost:8080/api`.

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.1.0, Spring Security (JWT), Spring Data JPA |
| Database | PostgreSQL. Hibernate `ddl-auto: update` manages the schema; Flyway is disabled |
| Frontend | React Native 0.86, Expo 57, TypeScript |
| Tests | JUnit 5, Mockito, shell API tests, k6 load scripts, Jest |
| Integrations | MoMo, VNPay, Firebase Cloud Messaging, Cloudinary, Microsoft Graph |
| CI | GitHub Actions: build and unit tests |

## Project structure

Code is grouped by business function first and technical layer second.

```
├── backend/
│   └── src/main/java/com/Hospital/api/
│       ├── common/           # shared constants, DTOs, exceptions, utilities
│       ├── security/         # JWT, filters, security and CORS config
│       ├── integration/      # cloudinary, firebase, msgraph
│       └── modules/<name>/
│           ├── controller/
│           ├── service/ (+ impl/)
│           ├── repository/
│           ├── entity/
│           ├── constant/
│           └── dto/ (request/, response/)
├── frontend/                 # React Native / Expo app
├── tests/
│   ├── api/                  # shell API tests
│   ├── db/                   # SQL checks
│   └── load/                 # k6 scripts
└── docs/
```

