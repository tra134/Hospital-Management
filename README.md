# Hospital Management

A hospital booking and management system. Patients book a doctor and pay online. Hospital staff
run the visit: check-in, examination, lab tests, prescriptions, inpatient care and payments.

- **Who uses it:** patients, and hospital staff (doctors, nurses, cashiers, lab technicians, pharmacists, support agents, admins).
- **What it is:** a Spring Boot REST API plus one React Native / Expo app for web, Android and iOS.
- **How to run it:** start a disposable PostgreSQL in Docker, run the API, run the app. See [Getting started](#getting-started).

![Hospital Management home page](docs/images/home-web.png)

## The patient journey

The whole system exists to move a patient through this pipeline.

```mermaid
flowchart LR
    A["Sign up<br/>with phone OTP"] --> B["Choose doctor<br/>and time slots"]
    B --> C["Pay<br/>VNPay, MoMo,<br/>wallet or cash"]
    C --> D["Nurse<br/>checks in"]
    D --> E["Doctor<br/>examines"]
    E --> F{"Next step"}
    F -->|"needs tests"| G["Lab tests"]
    G --> E
    F -->|"needs medicine"| H["Prescription and<br/>medicine reminders"]
    F -->|"needs a bed"| I["Inpatient care<br/>and discharge"]
    F -->|"finished"| J["Rate<br/>the doctor"]
    H --> J
    I --> J

    classDef patient fill:#E8F4F8,stroke:#0077B6,color:#1B1B1B
    classDef staff fill:#F4F1FA,stroke:#7A6BB0,color:#1B1B1B
    class A,B,C,J patient
    class D,E,G,H,I staff
```

Blue steps are done by the patient. Purple steps are done by hospital staff.

## Contents

Public deploy (Fly.io and Vercel): see [docs/deploy.md](docs/deploy.md).

1. [Status](#status)
2. [Screens](#screens)
3. [How the system fits together](#how-the-system-fits-together)
4. [Who can do what](#who-can-do-what)
5. [Backend modules](#backend-modules)
6. [Key flows](#key-flows)
7. [Data model](#data-model)
8. [Life cycles](#life-cycles)
9. [Frontend](#frontend)
10. [Tech stack](#tech-stack)
11. [Project structure](#project-structure)
12. [Getting started](#getting-started)
13. [Tests](#tests)
14. [Known limitations](#known-limitations)
15. [Contributing](#contributing)

## Status

| Part | State |
|---|---|
| Backend API | Feature-complete for the planned scope: 15 modules, 46 controllers, about 237 endpoints |
| Backend tests | 432 unit tests (`./mvnw test`), plus a 31-assertion auth API script run against a local database |
| Frontend tests | 74 Jest tests: 69 for API clients and types in `frontend/frontend_test`, 5 for the assistant chat box |
| External services | Every setting is read from environment variables (`backend/.env.example`). MoMo and VNPay sandboxes work with real sandbox keys; push, SMS, email and file upload still need real credentials |
| Frontend | In progress. Patient screens, the assistant and admin statistics are built (see [Frontend](#frontend)). Other admin screens and staff screens are planned and not built yet |
| Docker | `backend/Dockerfile` (multi-stage, non-root) and `docker-compose.yml` for the backend; the database stays external |

## Screens

These are the frontend screens that exist today.

| Home (web) | Login (web) |
|---|---|
| ![Home page on the web](docs/images/home-web.png) | ![Login page on the web](docs/images/login-web.png) |

| Signed-in overview (web) | Home (phone) |
|---|---|
| ![Signed-in overview on the web](docs/images/dashboard-web.png) | ![Home page on a phone](docs/images/home-phone.png) |

| Payment, MoMo selected (web) | MoMo QR payment page (web) |
|---|---|
| ![Booking payment screen with MoMo selected](docs/images/payment-web.png) | ![MoMo sandbox QR payment page](docs/images/momo-qr-web.png) |

On a computer, choosing MoMo opens MoMo's QR payment page. On a phone it opens the MoMo app.

| Assistant for patients (web) | Assistant for doctors (web) |
|---|---|
| ![The assistant suggests a department for a sports leg injury](docs/images/assistant-web.png) | ![The assistant summarises one of the doctor's examinations](docs/images/assistant-doctor-web.png) |

| Admin statistics (web) |
|---|
| ![Admin statistics with bookings per department and payment methods](docs/images/admin-statistics-web.png) |

Patient booking with MoMo, VNPay or the hospital wallet, patient profiles, medical records, the assistant
and the admin statistics screen have screens. Staff screens exist in the backend API only.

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

## Who can do what

The backend has these roles: `PATIENT`, `DOCTOR`, `NURSE`, `PHARMACIST`, `CASHIER`,
`LABORATORY_TECHNICIAN`, `SUPPORT_AGENT`, `ADMIN`. Head doctor and head nurse are doctors and
nurses flagged as head of their department (`headOfDepartment`) and have extra schedule endpoints.

The diagram shows what each role can do through the API. Only the patient account screens in the
app are not built; everything below is backend capability.

```mermaid
flowchart LR
    P([Patient])
    D([Doctor])
    HD([Head doctor])
    N([Nurse])
    HN([Head nurse])
    C([Cashier])
    L([Lab technician])
    S([Support agent])
    A([Admin])

    P --> p1["Register, log in, manage profiles"]
    P --> p2["Book a slot and pay"]
    P --> p3["Wallet top-up"]
    P --> p4["View records and test results"]
    P --> p5["Rate a doctor"]
    P --> p6["Medicine reminders"]
    P --> p7["Chat with support"]

    N --> n1["Check in a booking"]
    N --> n2["Book at the counter"]
    N --> n3["Inpatient care and admissions"]
    HN --> n4["Manage nurse schedules"]
    HN --> N

    D --> d1["Accept and complete an examination"]
    D --> d2["Order lab tests"]
    D --> d3["Prescribe medicine"]
    D --> d4["Admit a patient"]
    HD --> d5["Manage doctor schedules"]
    HD --> D

    L --> l1["Accept and complete lab tests"]
    C --> c1["Take cash payments"]
    S --> s1["Answer support chats"]

    A --> a1["Manage accounts and staff"]
    A --> a2["Manage departments, rooms, services, medicines"]
    A --> a3["View transactions and statistics"]
```

The `PHARMACIST` role and the `Pharmacist` entity exist, and prescriptions can point to one.
There is no pharmacist-only group of endpoints yet.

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

## Key flows

### Sign up

A new phone number gets its code from `check-account-exist`. The code is held on a temporary user
until registration succeeds.

```mermaid
flowchart LR
    A["Enter phone number"] --> B["POST /api/auth/check-account-exist"]
    B -->|"number is new"| C["Temporary user<br/>and OTP created"]
    B -->|"already registered"| X["Ask the user<br/>to log in"]
    C --> D["Enter OTP, name<br/>and password"]
    D --> E["POST /api/auth/register"]
    E --> F["JWT returned,<br/>user is signed in"]

    classDef ok fill:#E8F4F8,stroke:#0077B6,color:#1B1B1B
    classDef stop fill:#FFF3E0,stroke:#F39C12,color:#1B1B1B
    class A,B,C,D,E,F ok
    class X stop
```

### Login and token check

The login endpoint returns a JWT. The server also stores the token id as a device row. On every
later request, the filter checks the JWT signature and that the device row still exists, so
logging a device out takes effect at once.

```mermaid
sequenceDiagram
    actor U as User
    participant App as Expo app
    participant API as Spring Boot API
    participant DB as PostgreSQL

    U->>App: Phone or email and password
    App->>API: POST /api/auth/login-password
    API->>DB: Check credentials
    API->>DB: Save device with token id
    API-->>App: JWT
    App->>App: Store token (SecureStore on phones, localStorage on web)

    Note over App,API: Every later request
    App->>API: Request with Authorization Bearer JWT
    API->>API: Validate JWT
    API->>DB: Device with this token id still valid?
    API->>DB: Load user and roles
    API-->>App: Response, or 401

    Note over App,API: App start with a stored token
    App->>API: GET /api/auth/check-info
    API-->>App: Full name and role, or 401 and the token is cleared
```

### Booking and payment

A booking stays hidden until payment succeeds. The backend, not the payment page, decides when an
unpaid booking expires:

- Booking locks each time slot row (`SELECT ... FOR UPDATE`) and allows a place only while paid
  bookings plus unexpired unpaid bookings stay below the slot's capacity. Unpaid MoMo and VNPay
  bookings hold their place for `PAYMENT_EXPIRE_MINUTES` (default 15).
- A scheduled job runs every 30 seconds and marks unpaid transactions past `expires_at` as
  `FAILED` with reason `EXPIRED`. Their place is free again from that moment.
- The MoMo create request sends `orderExpireTime: 15`. The public MoMo sandbox ignores it and its
  QR page still counts down about 100 minutes, so a patient can pay after the backend has expired
  the order. That is the late branch below.
- Every MoMo and VNPay notification is saved in `payment_events` (order id, request id, gateway
  transaction id, amount, result code, raw payload and the outcome) for reconciliation.
- The wallet PIN is checked before the booking transaction starts, so a wallet booking never
  holds one database connection while waiting for another.
- The slot locks are released (the reservation transaction commits) before the MoMo or VNPay link is
  created, so a network call never runs while a slot row is locked. Several slots in one booking
  are locked in ascending id order, so two bookings cannot deadlock. The nurse counter booking uses
  the same lock and the same count of held places.
- `transactions.amount` never includes the gateway fee. The fee is its own column (`fee`), the
  gateway is asked for `amount + fee`, and the amount sent back is checked against that sum
  (VNPay `vnp_Amount` is x100). Transaction responses show `fee`.
- `FAILED` is final: a later notification cannot change it. `transactions.version` (`@Version`) and
  the row lock stop two SUCCESS notifications from crediting a top-up twice.
- Paying again does not delete the old pending transaction. It is marked `FAILED` with
  `failure_reason = SUPERSEDED`, so a late notification for the old link still finds it and is
  recorded as `LATE_PAYMENT_NEED_REFUND`.
- `payment_events` also keeps the gateway message, the fee, the source (`IPN`, `RETURN_URL`,
  `REFUND`, `SYSTEM`) and, for refunds, the event that was refunded.

#### VNPay IPN

VNPay confirms a payment by calling `GET /api/booking/callback/vnPay-ipn` from its servers, even if
the user closes the browser. Declare `<SERVER_CALLBACK_URL>/api/booking/callback/vnPay-ipn` as the
IPN URL in the VNPay merchant portal. The answer follows the VNPay spec: `RspCode` 00 (confirmed),
01 (order not found), 02 (already confirmed), 04 (invalid amount), 97 (invalid signature), 99
(unknown error, VNPay retries). The browser ReturnUrl (`/api/booking/callback/vnPay`) runs the same
idempotent logic and then only redirects, so whichever arrives second changes nothing.

#### MoMo refunds and mock mode

- A late MoMo payment is refunded with `POST /v2/gateway/api/refund`. An admin triggers it with
  `POST /api/admin/transactions/{transactionId}/refund`. With `MOMO_AUTO_REFUND=true` and
  `app.scheduling.enabled=true`, a job does it every 5 minutes. The result is a `payment_events` row
  (`REFUND_SUCCESS` or `REFUND_FAILED`); a refunded late payment becomes `LATE_PAYMENT_REFUNDED`.
  The refund order id is derived from the event id, so MoMo refuses a second refund of it.
  VNPay late payments are still refunded by hand.
- `MOMO_MOCK=true` fakes the MoMo create and refund calls, so load tests do not use the sandbox.
- A failed MoMo call returns HTTP 502 with MoMo's own message instead of a generic 500.

#### Medicine fee and discharge bill

- An outpatient prescription must be paid before the pharmacist dispenses it. The cashier enters
  `RX` + the prescription code (shown on the pharmacist screens); a patient can pay online with
  `POST /api/prescriptions/payment` (`referenceCode` is the prescription code). `dispense` rejects an
  unpaid outpatient prescription with a cost.
- The discharge invoice includes inpatient lab tests not paid on their own. If the advance payment
  is larger than the bill, the difference becomes a `REFUND` transaction: credited to the wallet
  when the patient has one, otherwise `MANUAL_REFUND_REQUIRED` for the cashier. The invoice shows
  `refundAmount` and `refundStatus`.

```mermaid
sequenceDiagram
    actor P as Patient
    participant API as Booking API
    participant DB as PostgreSQL
    participant Gw as MoMo or VNPay

    P->>API: POST /api/booking (profile, up to 3 time slots, payment method)
    API->>DB: Lock time slots, check paid + unexpired unpaid < capacity
    API->>DB: Save PENDING Transaction (expires_at = now + 15 min) and hidden Bookings
    API-->>P: Payment URL (or wallet result)
    P->>Gw: Pay (QR or app)
    Gw->>API: IPN (MoMo POST) or return URL (VNPay)
    API->>API: Check signature and amount (reject with 400 if wrong)
    API->>DB: Lock the Transaction row, save a payment_events row
    alt On time: Transaction PENDING and not expired
        API->>DB: Transaction SUCCESS, Bookings visible, queue number set, slot count + 1
        API-->>Gw: 204
    else Duplicate: Transaction already SUCCESS
        API->>DB: Nothing changes (event DUPLICATE)
        API-->>Gw: 204
    else Late: Transaction expired or FAILED
        API->>DB: Booking and slot untouched (event LATE_PAYMENT_NEED_REFUND, warning logged)
        API-->>Gw: 204
    end
```

A payment the gateway reports as failed sets the transaction to `FAILED`. Late MoMo payments are
refunded through the MoMo refund API (see below); late VNPay payments are recorded for staff.

### Visit on the day

A nurse checks the booking in at the counter. This creates the examination record. The doctor
then takes the record, and may order lab tests, prescribe medicine or admit the patient.

```mermaid
sequenceDiagram
    actor N as Nurse
    actor D as Doctor
    participant API as Spring Boot API
    N->>API: Check in booking code
    API-->>N: Examination record, state WAITING
    D->>API: PUT /api/doctor/medical-records/{id}/accept/{scheduleId}
    API-->>D: State PROCESSING
    D->>API: Order lab tests, add medicines, or admit
    D->>API: PUT /api/doctor/medical-records/{id}/complete
    API-->>D: State DONE
```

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

## Life cycles

### Booking

A booking has no state enum. Its life is set by two flags.

```mermaid
stateDiagram-v2
    [*] --> Hidden: created, deleted true, queue -1
    Hidden --> Active: payment SUCCESS, queue number given
    Active --> Cancelled: expired, cancelled true
    Cancelled --> [*]
```

The expiry job runs at midnight (Asia/Ho_Chi_Minh) and only when `app.scheduling.enabled` is `true`.

### Medical examination

```mermaid
stateDiagram-v2
    [*] --> WAITING: nurse checks in the booking
    WAITING --> PROCESSING: doctor accepts
    PROCESSING --> DONE: doctor completes
    DONE --> [*]
```

`MedicalTestState` has the same three values: `WAITING`, `PROCESSING`, `DONE`.

### Hospital admission

```mermaid
stateDiagram-v2
    [*] --> WAITING_FOR_PAYMENT
    WAITING_FOR_PAYMENT --> WAITING_FOR_TREATMENT: advance fee paid
    WAITING_FOR_TREATMENT --> BEING_TREATED
    BEING_TREATED --> DISCHARGED
    DISCHARGED --> [*]
```

The step from `WAITING_FOR_PAYMENT` to `WAITING_FOR_TREATMENT` is the one visible in the payment
code. The later steps follow the enum order.

### Clinical workflow between departments

**Department transfer.** An inpatient who is being treated can be moved to another department in two
steps. The treating doctor (or the head doctor of the patient's department) asks; the head doctor or
head nurse of the receiving department accepts, choosing the room and the doctor, or rejects with a
reason. Accepting frees the old bed, takes a bed in the new room, and changes the admission's
department, doctor, room and room fee. Every request stays in `department_transfer`, which is the
department history of the admission. The bed fee is billed per stay: each earlier room for the days
up to the transfer day at the rate it had, the new room from the transfer day.

| Method and path | Role | Purpose |
|---|---|---|
| `POST /api/department-transfers` | Doctor, head doctor | Ask to move a patient |
| `PUT /api/department-transfers/{id}/accept` | Head doctor, head nurse of the receiving department | Accept with `roomId` (and `doctorId`) |
| `PUT /api/department-transfers/{id}/reject` | Head doctor, head nurse of the receiving department | Reject with a `reason` |
| `GET /api/department-transfers/incoming` | Doctor or nurse (own department) | Requests sent to my department, filter `state` |
| `GET /api/department-transfers/outgoing` | Doctor or nurse (own department) | Requests my department sent |
| `GET /api/department-transfers/admission/{hospitalAdmissionId}` | Doctor or nurse of a department involved | Transfer history of one admission |

A patient can have only one open (not discharged) admission, checked by profile and by patient.

**Staff notifications.** Services publish a Spring event; a listener stores one `staff_notification`
row per staff member and sends a push when Firebase is on and the staff member has a device token.
There is no websocket, so a client polls the unread count.

| Event | Sent to |
|---|---|
| Doctor orders a lab test | Lab technicians |
| Lab result is uploaded | The doctor who ordered the test |
| Visit done with medicine, or discharge confirmed with medicine | Pharmacists |
| Outpatient test ordered, prescription ready, hospital admission created | Cashiers (payment needed) |
| Transfer requested | Head doctor and head nurse of the receiving department |
| Transfer accepted or rejected | The doctor who asked |

| Method and path | Role | Purpose |
|---|---|---|
| `GET /api/staff-notifications?unreadOnly=&page=&limit=` | Any staff | List, newest first, pages from 1 |
| `GET /api/staff-notifications/unread-count` | Any staff | `{ "unread": n }` |
| `PUT /api/staff-notifications/{id}/read` | Any staff | Mark one as read |
| `PUT /api/staff-notifications/read-all` | Any staff | Mark all as read |

**Discharge email.** The discharge summary is emailed when the inpatient nurse confirms the
discharge, not when the fee is paid. A failed send is tried up to 3 times (waits of 2 s and 10 s).

**Follow-up reminders.** When a medical record or a discharge has a re-examination date, a row in
`follow_up_reminder` is created or moved (it is cancelled if the date is removed). It does not book
a slot. Once a day at 08:00 hospital time (with `app.scheduling.enabled`) patients whose visit is
today or tomorrow get an email and a push. `GET /api/patients/follow-ups` lists the signed-in
account's upcoming reminders.

**Visit history across departments.** The doctor's record screen lists the patient's finished
(`DONE`) records from every department, read only, each with its department name. The history detail
endpoint uses the same rule. The doctor record response now carries `state`.

**Concurrency.** Dispensing locks the prescription and the medicine rows, bed assignment and
transfers lock the room rows, lab queue numbers are taken under a room lock, and the daily
inpatient detail has a unique key on admission and date.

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

## Getting started

### Prerequisites

- Java 21
- Docker, for a local PostgreSQL or to run the backend in a container
- Node.js, for the frontend

Maven is included through `./mvnw`.

### Environment variables

All settings come from environment variables. Copy `backend/.env.example` to `backend/.env` and
fill in your values. The API loads `backend/.env` when it is started from the `backend` folder, and
`docker-compose.yml` passes it to the container. Never commit `.env`; check with
`git check-ignore backend/.env`.

- Three secrets have no default, so the API does not start without them: `JWT_SECRET` (at least
  32 characters, for example `openssl rand -base64 48`), `SECURITY_SECRET_HASH` and
  `SECURITY_SECRET_PASSWORD`. Changing `JWT_SECRET` signs everyone out.
- Without a profile (or with `dev`), every other key has a safe dummy default: the datasource
  (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`), mail, Firebase, Cloudinary, MS Graph, MoMo and VNPay.
- The `prod` profile (`application-prod.yml`) removes the defaults for the database, mail,
  `SERVER_CALLBACK_URL`, `FCM_TOKEN`, `CLOUDINARY_URL` and the three secrets, so a missing value
  stops the start-up instead of running on a dummy. It also turns SQL logging off.
- MoMo, VNPay and Firebase can be set with the property names (`payment.momo.*`, `payment.vnpay.*`,
  `firebase.enabled`) or the `MOMO_*`, `VNPAY_*`, `FIREBASE_ENABLED` names.
- The test profile (`src/test/resources/application-test.yml`) uses dummy values only.

### Run the backend on a local database

Always pass your own database settings when running locally. `backend/.env` may point `DB_URL` at
the shared Supabase database, and `ddl-auto: update` changes the schema of whichever database the
app connects to. Command-line arguments override `.env`.

Start a disposable PostgreSQL:

```bash
docker run -d --rm --name hospital-local-db --tmpfs /var/lib/postgresql/data \
  -e POSTGRES_PASSWORD=localonly -e POSTGRES_DB=hospital_local \
  -p 127.0.0.1:55432:5432 postgres:16-alpine
```

Start the API on port 8080:

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.arguments="\
--spring.datasource.url=jdbc:postgresql://127.0.0.1:55432/hospital_local \
--spring.datasource.username=postgres \
--spring.datasource.password=localonly \
--spring.profiles.active=dev \
--firebase.enabled=false"
```

The `dev` profile adds `GET /api/auth/otp-test` and the admin-only
`GET /api/admin/accounts/otp-test/{phone}`, which return stored OTPs so you can sign up without
SMS. Both exist only in the `dev` and `test` profiles. Never enable them in production.

Stop the database with `docker stop hospital-local-db`. Its data is removed with it.

### Test accounts

After the API has started once (so Hibernate has created the tables), load the mock data and the
test accounts into the disposable database. Run these from the repository root:

```bash
docker exec -i hospital-local-db psql -v ON_ERROR_STOP=1 -U postgres -d hospital_local < tests/db/mock-data.sql
docker exec -i hospital-local-db psql -v ON_ERROR_STOP=1 -U postgres -d hospital_local < tests/db/mock-data-accounts.sql
# Optional: 90 days of bookings, payments and records for the admin statistics screen
docker exec -i hospital-local-db psql -v ON_ERROR_STOP=1 -U postgres -d hospital_local < tests/db/mock-data-statistics.sql
```

Every account uses the password `Test@123`. Sign in with the phone number or the email.

| Role | Phone | Email |
|---|---|---|
| Patient (2 patient profiles, past medical records) | `0900000001` | `test.patient@example.com` |
| Admin (statistics screen) | `0900000002` | `test.admin@example.com` |
| Doctor (2 finished examinations, used to try the assistant's case summary) | `0900000003` | `test.doctor@example.com` |
| Head doctor | `0900000004` | `test.headdoctor@example.com` |
| Nurse | `0900000005` | `test.nurse@example.com` |
| Cashier | `0900000006` | `test.cashier@example.com` |
| Laboratory technician | `0900000007` | `test.lab@example.com` |
| Pharmacist | `0900000008` | `test.pharmacist@example.com` |
| Support agent | `0900000009` | `test.support@example.com` |

These accounts are for local disposable databases only. Never load them into a shared or
production database.

### Demo login ("Đăng nhập thử")

For local demos the Login and Register screens can show a **Đăng nhập thử** button that opens a
grid of roles (Admin, Bệnh nhân, Bác sĩ, Trưởng khoa, Y tá, Điều dưỡng trưởng, Thu ngân, Dược sĩ,
Hỗ trợ, Kỹ thuật viên XN). Picking one signs in as that role's demo account and opens the
Dashboard. It needs two switches, both off by default:

1. Backend: `APP_DEMO_ENABLED=true` (`app.demo.enabled`). Only then does
   `POST /api/auth/demo-login` with `{"role": "Doctor"}` exist (otherwise it is a 404), and on
   start-up a seeder creates any missing demo account, one per role, as
   `demo.<role>@demo.local` (for example `demo.headdoctor@demo.local`) with a random password
   that is only stored hashed. Demo doctors and nurses join a `Khoa Demo` department, which is
   created if needed. Role values are the ones `/api/auth/check-info` returns: `Admin`, `User`,
   `Doctor`, `HeadDoctor`, `Nurse`, `HeadNurse`, `Cashier`, `Pharmacist`, `SupportAgent`,
   `LaboratoryTechnician`. The response is the same as `login-password`. Each demo login is
   logged, and one IP may make at most 10 demo logins a minute (429 after that).
2. Frontend: `EXPO_PUBLIC_DEMO_LOGIN=true`, for example `EXPO_PUBLIC_DEMO_LOGIN=true npm start`
   or a line in `frontend/.env.local`. Expo builds the value into the bundle, so restart Metro
   after changing it.

> **Warning:** demo login lets anyone sign in as an admin without a password. Turn it on only
> against a local disposable database. Never set `APP_DEMO_ENABLED=true` on production or on a
> shared or Supabase database: the seeder writes accounts and a department to the database it
> is connected to. To remove the demo data, turn the flag off first (the seeder would recreate
> them), then delete the `demo.*@demo.local` accounts from the
> admin screen. As a safety net, the demo beans are never created with the `prod` profile
> (`@Profile("!prod")`), even if the flag is set.

### Run the backend with Docker

The image builds the jar with Maven on Temurin 21 and runs it on a JRE as a non-root user. The
database is external (Supabase), so Compose starts only the backend. Fill in `backend/.env` first.

```bash
docker compose up --build                              # prod profile (default)
SPRING_PROFILES_ACTIVE=dev docker compose up --build   # dev profile
```

Or without Compose:

```bash
docker build -t hospital-management-backend ./backend
docker run --rm -p 8080:8080 --env-file backend/.env -e SPRING_PROFILES_ACTIVE=prod hospital-management-backend
```

The health check only tests that port 8080 accepts connections (there is no actuator). Secrets
and `firebase-service-account.json` are kept out of the image by `backend/.dockerignore`; to use
Firebase, mount the file and set `FIREBASE_CREDENTIALS_PATH=file:/run/secrets/firebase.json`
(see the comment in `docker-compose.yml`). With the `prod` profile the app connects to the database
in `DB_URL`, and `ddl-auto: update` can change its schema.

### Run the frontend

```bash
cd frontend
npm install
npm start
```

### Optional settings

| Property | Purpose | Default |
|---|---|---|
| `app.scheduling.enabled` | Runs the midnight booking cleanup, the 5-minute medicine reminder push and the 08:00 follow-up reminders | off |
| `CORS_ALLOWED_ORIGINS` (`app.cors.allowed-origins`) | Comma-separated allowed origins | `http://localhost:8081,http://localhost` |
| `APP_FRONTEND_URL` (`app.frontend.url`) | Where the payment gateways send the user back to | `http://localhost:8081` |
| `firebase.enabled` / `FIREBASE_ENABLED` | Sends real push messages and OTPs | `false` |
| `APP_DEMO_ENABLED` (`app.demo.enabled`) | Demo login endpoint and demo account seeder, see [Demo login](#demo-login-đăng-nhập-thử). Never on production | `false` |
| `EXPO_PUBLIC_DEMO_LOGIN` (frontend) | Shows the "Đăng nhập thử" button on Login and Register | off |

## Tests

```bash
cd backend
./mvnw test-compile     # compile check
./mvnw test             # unit tests, no database needed
```

With the app running on port 8080 and a disposable database, run the auth API tests:

```bash
bash tests/api/test_auth_api.sh
```

CI builds the backend and runs the unit tests. The API script is skipped there because CI has no
database.

Frontend tests:

```bash
cd frontend/frontend_test && npx jest                     # 69 tests: API clients and types
cd frontend && npx jest frontend_test/AssistantChatBox.test.tsx   # 5 tests: assistant chat box
```

### Load tests

Payment correctness and query performance were checked with k6 on a local machine with up to 50
virtual users:

1. **No double booking:** 50 users try to book the last place in one time slot at the same moment.
   1 succeeds, 49 are rejected as full (`400`), with 0 server errors and no overbooking.
2. **Idempotent IPN:** 20 users send 400 MoMo IPN requests with the same `orderId` and `transId`.
   1 payment is recorded, the other 399 are recognised as `DUPLICATE`, and no booking or slot is
   counted twice.
3. **N+1 fix on `GET /api/doctors`** (50 users for 30 s, median of 3 runs, SQL logging off):
   - SQL statements per request: **135 → 9** (-93.3%).
   - p95 latency: **177.0 ms → 62.8 ms** (-64.5%).
   - Throughput: **about 497 → 1,320 requests per second** (+166%), 0% errors.

The details follow.

`tests/load/` has k6 scripts for the payment and booking paths. Run them on a laptop with
[k6](https://k6.io) against a disposable database only; `tests/load/README.md` has the seed and
the commands. None of them calls the MoMo or VNPay sandbox.

Results from 2026-11-27, one laptop (20 CPUs) running the API with the `dev` profile (SQL logging
on), PostgreSQL in Docker and k6 at the same time:

| Script | Load | Result |
|---|---|---|
| `last-slot-race.js` | 50 users book the last place of one slot at the same moment, paying by wallet | 1 booked, 49 rejected as full, 0 server errors, slot 1/1, 1 wallet charged |
| `ipn-idempotency.js` | 20 users send the same signed MoMo IPN 400 times | 400/400 answered 204, 1 `SUCCESS` and 399 `DUPLICATE`, slot counted once, p95 134 ms |
| `baseline.js` | 50 users for 30 s on departments, doctors and profiles | Before the doctor list fix below: 0% errors in 4 runs; p95 112, 229, 175 and 166 ms against a 200 ms target |

`GET /api/doctors` used to send separate queries for each doctor, schedule and rating: 135 SQL
statements for a page of 3 doctors. It now loads the schedules and ratings for the whole page in
one query each, so the same page takes 9 statements. All 24 test requests (8 departments, 3 page
sizes) returned exactly the same JSON as before. `baseline.js` was run 3 times per setting on the
same seeded database, and the table shows the median:

| SQL logging | p95 before | p95 after | Requests per second, before → after |
|---|---|---|---|
| on | 224.3 ms | 64.7 ms | about 395 → 1,275 |
| off | 177.0 ms | 62.8 ms | about 497 → 1,320 |

SQL logging (`show-sql`, `format_sql`) is now on only with the `dev` profile.

The expiry path was checked by hand with `PAYMENT_EXPIRE_MINUTES=1`: an unpaid MoMo order became
`FAILED/EXPIRED` within about a minute, and a valid IPN sent afterwards got 204, left the booking
and slot unchanged and was recorded as `LATE_PAYMENT_NEED_REFUND`.

```mermaid
flowchart LR
    T["Push to main, master, develop<br/>or pull request to main, master"] --> C["Check out code"]
    C --> J["Set up JDK 21"]
    J --> B["./mvnw clean compile"]
    B --> U["./mvnw test"]
    U --> S["API tests<br/>skipped in CI"]

    classDef run fill:#E8F4F8,stroke:#0077B6,color:#1B1B1B
    classDef skip fill:#F0F7FA,stroke:#8899AA,color:#1B1B1B,stroke-dasharray:4 3
    class C,J,B,U run
    class S skip
```

## Known limitations

- Late payments are recorded as `LATE_PAYMENT_NEED_REFUND` but not refunded automatically.
- Requests waiting on a slot lock each hold a database connection (pool of 10, open-in-view on),
  and MoMo or VNPay link creation runs while the slot is locked. Counter (nurse) bookings do not
  use the slot lock yet.
- Money fields stored as `double` have not moved to `BigDecimal`.
- Patient search is a plain case-insensitive match, without Vietnamese accent handling.
- `GET /api/medicine-reminders/received` requires login, so a notification tap may not be able to
  confirm a dose.
- Medicine reminders are not available for discharge-only prescriptions.
- OTP SMS relies on one Android phone acting as a gateway.
- The unique key on `hospitalization_detail` (admission and date) cannot be created while old data
  holds two rows for one day. The backend logs a warning at start-up naming them; merge them by hand.
- A patient with an admission that was requested but never paid stays "open" and cannot be admitted
  again until it is discharged.
- Staff notifications are fetched by polling; there is no websocket.

## Contributing

Enable the repository's commit hook after cloning:

```bash
git config core.hooksPath .githooks
```

Never commit `.env` files or Firebase credentials.
