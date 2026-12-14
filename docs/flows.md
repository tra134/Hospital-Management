# Roles and flows

Who can do what, the key request flows and the life cycles of bookings, examinations and admissions. [Back to README](../README.md).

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

