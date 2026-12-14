# Hospital Management

A hospital booking and management system. Patients book a doctor and pay online. Hospital staff
run the visit: check-in, examination, lab tests, prescriptions, inpatient care and payments.

- **Who uses it:** patients, and hospital staff (doctors, nurses, cashiers, lab technicians, pharmacists, support agents, admins).
- **What it is:** a Spring Boot REST API plus one React Native / Expo app for web, Android and iOS.
- **How to run it:** start a disposable PostgreSQL in Docker, run the API, run the app. See [Quick start](#quick-start).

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

1. [Status](#status)
2. [Screens](#screens)
3. [Quick start](#quick-start)
4. [Deploy](#deploy)
5. [Documentation](#documentation)
6. [Contributing](#contributing)

## Status

| Part | State |
|---|---|
| Backend API | Feature-complete for the planned scope: 15 modules, 46 controllers, about 237 endpoints |
| Backend tests | 432 unit tests (`./mvnw test`), plus a 31-assertion auth API script run against a local database |
| Frontend tests | 74 Jest tests: 69 for API clients and types in `frontend/frontend_test`, 5 for the assistant chat box |
| External services | Every setting is read from environment variables (`backend/.env.example`). MoMo and VNPay sandboxes work with real sandbox keys; push, SMS, email and file upload still need real credentials |
| Frontend | In progress. Patient screens, the assistant and admin statistics are built (see [Frontend](docs/architecture.md#frontend)). Other admin screens and staff screens are planned and not built yet |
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

## Quick start

Start a disposable PostgreSQL, then the API, then the app. Needs Java 21, Docker and Node.js.

```bash
docker run -d --rm --name hospital-local-db --tmpfs /var/lib/postgresql/data \
  -e POSTGRES_PASSWORD=localonly -e POSTGRES_DB=hospital_local \
  -p 127.0.0.1:55432:5432 postgres:16-alpine

cd backend
./mvnw spring-boot:run -Dspring-boot.run.arguments="\
--spring.datasource.url=jdbc:postgresql://127.0.0.1:55432/hospital_local \
--spring.datasource.username=postgres \
--spring.datasource.password=localonly \
--spring.profiles.active=dev \
--firebase.enabled=false"

cd ../frontend
npm install
npm start
```

Full setup, test accounts and demo login: [docs/development.md](docs/development.md).

## Deploy

Public deploy on Fly.io (backend) and Vercel (frontend): [docs/deploy.md](docs/deploy.md).

## Documentation

- [docs/architecture.md](docs/architecture.md): how the system fits together, backend modules, data model, frontend, tech stack and project structure.
- [docs/flows.md](docs/flows.md): who can do what, key flows (sign up, login, booking and payment, visit on the day) and the life cycles of bookings, examinations, admissions and clinical workflow.
- [docs/development.md](docs/development.md): getting started (environment variables, local database, test accounts, demo login, Docker, frontend), tests, load tests and known limitations.
- [docs/deploy.md](docs/deploy.md): deploying to Fly.io and Vercel.

## Contributing

Enable the repository's commit hook after cloning:

```bash
git config core.hooksPath .githooks
```

Never commit `.env` files or Firebase credentials.
