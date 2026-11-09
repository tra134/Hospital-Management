# Hospital Management

A hospital booking and management system: a Spring Boot REST API serving one React Native / Expo
app. It is an improved rebuild of [TheDuckHospital](https://github.com/MinhTuMTN/TheDuckHospital),
reorganized by business function and moved to PostgreSQL and `java.time`.

## Status

| Part | State |
|---|---|
| Backend API | Feature-complete against the original: 15 modules, 46 controllers, about 237 endpoints |
| Backend tests | 282 unit tests, plus a 31-assertion auth API script run against a local database |
| External services | Not configured yet. Payments, push, SMS, email and file upload need real credentials |
| Frontend | In progress. Most backend features do not have screens yet |
| Docker | `Dockerfile` and `docker-compose.yml` are empty placeholders |

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.1.0, Spring Security (JWT), Spring Data JPA |
| Database | PostgreSQL. Hibernate `ddl-auto: update` manages the schema; Flyway is disabled |
| Frontend | React Native 0.86, Expo 57, TypeScript |
| Tests | JUnit 5, Mockito, shell API tests, k6 load scripts, Jest |
| Integrations | MoMo, VNPay, Firebase Cloud Messaging, Cloudinary, Microsoft Graph |
| CI | GitHub Actions: build and unit tests |

## Modules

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
| `inpatient` | Admissions, daily treatment, discharge, invoices |
| `payment` | Transactions, wallet, MoMo and VNPay callbacks, cashier payments |
| `rating` | Doctor ratings |
| `chat` | Support conversations and refunds |
| `notification` | In-app notifications |
| `statistics` | Admin dashboards and home page figures |

Roles: `ADMIN`, `DOCTOR`, `NURSE`, `PHARMACIST`, `CASHIER`, `LABORATORY_TECHNICIAN`,
`SUPPORT_AGENT`, `PATIENT`.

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
- Docker, for a local PostgreSQL
- Node.js, for the frontend

Maven is included through `./mvnw`.

### Run the backend on a local database

Always pass your own database settings when running locally. `application.yml` has a default
datasource, and `ddl-auto: update` changes the schema of whichever database the app connects to.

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

The `dev` profile adds `GET /api/auth/otp-test`, which returns stored OTPs so you can sign up
without SMS. Never enable it in production.

Stop the database with `docker stop hospital-local-db`. Its data is removed with it.

### Run the frontend

```bash
cd frontend
npm install
npm start
```

### Optional settings

| Property | Purpose | Default |
|---|---|---|
| `app.scheduling.enabled` | Runs the midnight booking cleanup and the 5-minute medicine reminder push | off |
| `app.cors.allowed-origins` | Comma-separated allowed origins | `http://localhost:8081,http://localhost:19006` |
| `firebase.enabled` | Sends real push messages and OTPs | set it to `false` locally |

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

## Known limitations

- Slot capacity is checked before payment and consumed after it, so simultaneous bookings can
  oversell a slot. Payments have no idempotency keys yet.
- Money fields stored as `double` have not moved to `BigDecimal`.
- Patient search is a plain case-insensitive match, without Vietnamese accent handling.
- `GET /api/medicine-reminders/received` requires login, so a notification tap may not be able to
  confirm a dose.
- Medicine reminders are not available for discharge-only prescriptions.
- OTP SMS relies on one Android phone acting as a gateway.

## Contributing

Enable the repository's commit hook after cloning:

```bash
git config core.hooksPath .githooks
```

Never commit `.env` files or Firebase credentials.
