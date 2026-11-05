# Hospital Management System

A full-stack hospital management system built with Spring Boot and React.

## Tech Stack

- **Backend:** Java 21, Spring Boot 4.1.0, Spring Security (JWT), Spring Data JPA
- **Database:** PostgreSQL (Supabase)
- **Migrations:** Flyway
- **Frontend:** React, TypeScript

## Getting Started

### Prerequisites

- Java 21+
- Maven

### Configuration

Create a `.env` file in the project root:

```env
DB_URL=jdbc:postgresql://<your-host>:5432/postgres
DB_USERNAME=postgres.<your-project-ref>
DB_PASSWORD=your-password
```

### Run

```bash
cd backend
./mvnw spring-boot:run
```

## Project Structure

```
├── backend/                  # Spring Boot API
│   ├── src/main/java/com/Hospital/api/
│   │   ├── common/           # shared constants, DTOs, exceptions, utils
│   │   ├── security/         # JWT, filters, security config
│   │   ├── integration/      # cloudinary, firebase, msgraph
│   │   └── modules/<name>/   # one folder per business function
│   │       ├── controller/
│   │       ├── service/ (+ impl/)
│   │       ├── repository/
│   │       ├── entity/
│   │       ├── constant/
│   │       └── dto/ (request/, response/)
│   └── src/main/resources/
│       └── application.yml
├── frontend/                 # React Native / Expo app
├── tests/                    # api/ (shell), db/ (SQL), load/ (k6)
└── docs/                     # architecture/, trial-and-error/
```

Modules: account, address, booking, chat, examination, inpatient, notification,
organization, patient, payment, pharmacy, rating, schedule, staff, statistics.
