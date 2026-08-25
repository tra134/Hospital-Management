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
├── backend/          # Spring Boot API
│   ├── src/main/java/com/Hospital/api/
│   │   ├── config/       # Security, CORS, etc.
│   │   ├── constant/     # Enums
│   │   ├── controller/   # REST endpoints
│   │   ├── dto/          # Request/Response DTOs
│   │   ├── entity/       # JPA entities
│   │   ├── repository/   # Data repositories
│   │   ├── security/     # JWT, auth
│   │   └── services/     # Business logic
│   └── src/main/resources/
│       ├── application.yml
│       └── db/migration/  # Flyway SQL migrations
├── frontend/         # React app
├── docs/             # ERD, plan
└── k6/               # Load tests
```
