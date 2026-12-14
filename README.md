# Expense Tracker

A full-stack Expense Tracker web application built with **Spring Boot 4 (Java 21)**, **Spring Security (JWT)**, **Spring Data JPA**, and a static **HTML/CSS/JS** frontend served directly by the backend.

## Features

- **Authentication & Security:** User registration, login, stateless JWT authentication (`jjwt`), BCrypt password hashing, and role-based access control (`USER`, `ADMIN`).
- **Expense Management:** Create, view, update, and delete expenses with category and payment method enums, date-range search, and paginated listings.
- **Recurring Expenses:** Schedule recurring expenses (create, update, pause, resume, delete) processed automatically via `@EnableScheduling`.
- **Dashboard & Reports:** Spending totals, monthly budget tracking, daily/monthly trends, and category/weekly/monthly/yearly reports.
- **Profile & Password Management:** Update profile details, upload profile photos, change password, and recover accounts via email-based forgot/reset password tokens.
- **Admin Management:** View users, update roles, and delete users (`/admin/**`), with automatic admin seeding on startup (`AdminInitializer`).
- **Validation & Error Handling:** Request validation with `GlobalExceptionHandler` and consistent `ResponseStructure` payloads.

## Tech Stack

- **Backend:** Java 21, Spring Boot 4.0.5 (Web MVC, Spring Security, Spring Data JPA, Validation, Spring Mail)
- **Database:** MySQL / TiDB Cloud (`mysql-connector-j`), H2 in-memory database (test profile)
- **Auth:** JWT (`io.jsonwebtoken:jjwt` 0.12.6)
- **Frontend:** HTML, CSS, JavaScript (`src/main/resources/static`)
- **Build & Container:** Maven Wrapper (`mvnw` / `mvnw.cmd`), Docker (`Expense-Tracker/Dockerfile`)

## Project Structure

```text
expense-tracker/
├── README.md
└── Expense-Tracker/
    ├── Dockerfile
    ├── pom.xml
    ├── mvnw / mvnw.cmd
    └── src/
        ├── main/
        │   ├── java/com/expensetracker/
        │   │   ├── ExpenseTrackerApplication.java
        │   │   ├── configuration/
        │   │   ├── controller/
        │   │   ├── dao/
        │   │   ├── dto/
        │   │   ├── entity/
        │   │   ├── enums/
        │   │   ├── exception/
        │   │   ├── repository/
        │   │   └── service/
        │   └── resources/
        │       ├── application.properties
        │       ├── application-local.properties
        │       └── static/
        └── test/
            ├── java/com/expensetracker/
            │   └── ExpenseTrackerApplicationTests.java
            └── resources/
                └── application-test.properties
```

## Configuration & Environment Variables

Configured in `Expense-Tracker/src/main/resources/application.properties` and `application-local.properties`:

| Variable | Description | Default |
|---|---|---|
| `DB_URL` | JDBC connection URL | TiDB Cloud URL (`expense_tracker` schema) |
| `DB_USERNAME` | Database username | `X2dqEiULERpFoRr.root` |
| `DB_PASSWORD` | Database password (**required**) | *(empty)* |
| `JWT_SECRET` | Secret key for signing JWT tokens | Built-in local fallback |
| `FRONTEND_URL` | Base URL used in password reset links | `http://localhost:8080` |
| `MAIL_USERNAME` | Gmail SMTP username (`smtp.gmail.com:587`) | *(empty)* |
| `MAIL_PASSWORD` | Gmail SMTP app password | *(empty)* |
| `ADMIN_EMAIL` | Seeded admin account email | `admin@expensetracker.com` |
| `ADMIN_PASSWORD` | Seeded admin account password | `Admin@1234` |
| `ADMIN_NAME` | Seeded admin display name | `Admin` |

## Running Locally

1. Navigate to the application directory:
   ```bash
   cd Expense-Tracker
   ```
2. Set `DB_PASSWORD` (and any optional environment overrides):
   - **PowerShell:**
     ```powershell
     $env:DB_PASSWORD = "<your-db-password>"
     .\mvnw.cmd spring-boot:run
     ```
   - **Bash:**
     ```bash
     export DB_PASSWORD="<your-db-password>"
     ./mvnw spring-boot:run
     ```
3. Open <http://localhost:8080> in your browser.

## Running Tests

Integration tests run with the `test` Spring profile (`application-test.properties`) backed by an in-memory H2 database in MySQL compatibility mode:

```bash
cd Expense-Tracker
./mvnw test
```

On Windows PowerShell:

```powershell
.\mvnw.cmd test
```

## Docker / Deployment (Render)

`Expense-Tracker/Dockerfile` uses a multi-stage build (`maven:3.9-eclipse-temurin-21` -> `eclipse-temurin:21-jre-jammy`), exposes port `8080`, and defines `/app/uploads` for profile photo storage.

When deploying (for example on Render), set at least:
- `DB_PASSWORD` (and `DB_URL` / `DB_USERNAME` if using a different database)
- `JWT_SECRET`
- `FRONTEND_URL` (your deployed app URL)
- `ADMIN_EMAIL` / `ADMIN_PASSWORD`
- `MAIL_USERNAME` / `MAIL_PASSWORD` (for forgot-password emails)

## Web Routes & REST API

### Frontend Pages (`WebConfig`)
`/`, `/expense-tracker`, `/login`, `/register`, `/dashboard`, `/add-expense`, `/view-expense`, `/reports`, `/change-password`, `/reset-password`, `/admin-dashboard`

### REST Endpoints
- **User & Auth (`/user`):**
  - `POST /user/saveUser` — Register user
  - `POST /user/login` — Authenticate and receive JWT
  - `POST /user/forgot-password`, `POST /user/reset-password` — Email password reset
  - `GET /user/profile/{userId}`, `PUT /user/profile/{userId}` — Profile retrieval and update
  - `POST /user/profile/{userId}/photo` — Upload profile photo (`multipart/form-data`)
  - `PUT /user/changePassword` — Change password
  - `PUT /user/{userId}/budget` — Update monthly budget
- **Expenses (`/expense`):**
  - `POST /expense/save/{userId}`
  - `GET /expense/getAll/{userId}`, `GET /expense/getAll/{userId}/paginated`, `GET /expense/getAll`
  - `GET /expense/search/{userId}`, `GET /expense/search`
  - `GET /expense/get/{id}`, `PUT /expense/update/{id}`, `DELETE /expense/delete/{id}`
- **Recurring Expenses (`/recurring`):**
  - `POST /recurring/save/{userId}`, `GET /recurring/getAll/{userId}`, `GET /recurring/getActive/{userId}`
  - `PUT /recurring/update/{id}`, `PUT /recurring/pause/{id}`, `PUT /recurring/resume/{id}`, `DELETE /recurring/delete/{id}`
- **Dashboard & Reports:**
  - `GET /dashboard/{userId}`
  - `GET /report/total/{userId}`, `GET /report/weekly/{userId}`, `GET /report/monthly/{userId}/{month}/{year}`, `GET /report/yearly/{userId}/{year}`, `GET /report/category/{userId}/{category}`
- **Admin (`/admin`, requires `ADMIN` role):**
  - `GET /admin/users`, `GET /admin/users/{id}`, `PUT /admin/users/{id}/role`, `DELETE /admin/users/{id}`
