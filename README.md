# LoanApplication

A Spring Boot + MySQL project from the Groww "Grow before you Groww" Month 2 plan, built in three steps:

| Step | What | Status | Git tag |
|---|---|---|---|
| 1 | User management (basic CRUD) with Spring Boot and MySQL | Done | `user-crud-version` |
| 2 | Modular monolith: `user` and `loanapplication` modules, `LoanApprovalService` | Next | |
| 3 | `user-service` as its own Spring Boot microservice, called over REST | Later | |

## Tech

Java 17, Spring Boot 3.5, Spring Web, Spring Data JPA (Hibernate), MySQL 8, Bean Validation, springdoc (Swagger UI), JUnit 5 + Mockito + MockMvc.

## Step 1: structure

```
src/main/java/com/loanapp
├── LoanAppApplication.java     starts the app (port 8082)
├── config/OpenApiConfig        Swagger UI title
├── controller/UserController   REST endpoints
├── dto/                        request and response records, with validation annotations
├── exception/                  UserNotFound, DuplicateEmail, StaleUser + GlobalExceptionHandler
├── model/User, Address         JPA entity + @Embeddable address
├── repository/UserRepository   Spring Data JPA
└── service/UserService, UserValidator
```

## Endpoints

| Method | Path | Does | Success |
|---|---|---|---|
| POST | `/api/users` | Create a user (`createUser`) | 201 + `Location` |
| GET | `/api/users/{id}` | Read one user (`getUserById`) | 200 |
| GET | `/api/users?page=&size=&sort=` | List users, one page at a time | 200 |
| PUT | `/api/users/{id}` | Replace a user's details (needs `version`) | 200 |
| DELETE | `/api/users/{id}` | Delete a user | 204 |

Errors use one JSON shape (`ProblemDetail`): 400 invalid input, 404 unknown user, 409 duplicate email or old version.

Example body for `POST /api/users`:

```json
{
  "fullName": "Asha Rao",
  "email": "asha@mail.com",
  "phone": "9876543210",
  "monthlyIncome": 50000.00,
  "address": { "line": "12 MG Road", "city": "Bengaluru", "state": "Karnataka", "pincode": "560001" }
}
```

## Run

1. MySQL 8 running locally. The database `loan_app` is created on first start.
2. Set environment variables (never put the password in a file in Git):
   `LOANAPP_DB_USERNAME=root;LOANAPP_DB_PASSWORD=<your password>`
3. Run `LoanAppApplication`, then open http://localhost:8082/swagger-ui.html

## Test

Tests use the database `loan_app_test` and need the same environment variables.

```
mvn test
```

| Test | Checks |
|---|---|
| `UserValidatorTest` (unit, Mockito) | duplicate email (case-insensitive), old version refused before any DB call, can't take another user's email |
| `UserApiIntegrationTest` (MockMvc + MySQL) | create + read back, 400 with one message per field (including `address.pincode`), 409 duplicate email, 404, update + stale version, delete, paging |
