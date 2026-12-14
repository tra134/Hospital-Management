# Development

How to set up, run and test the project, plus known limitations. [Back to README](../README.md).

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

