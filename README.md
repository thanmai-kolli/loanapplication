# LoanApplication

A Spring Boot + MySQL project from the Groww "Grow before you Groww" Month 2 plan, built in three steps:

| Step | What | Status | Git tag |
|---|---|---|---|
| 1 | User management (basic CRUD) with Spring Boot and MySQL | Done | `user-crud-version` |
| 2 | Modular monolith: `user` and `loanapplication` modules, `LoanApprovalService` | Done | |
| 3 | `user-service` as its own Spring Boot microservice, called over REST | Next | |

## Tech

Java 17, Spring Boot 3.5, Spring Web, Spring Data JPA (Hibernate), MySQL 8, Bean Validation, springdoc (Swagger UI),
Spring Modulith (module boundary checks), JUnit 5 + Mockito + MockMvc.

## Structure: a modular monolith

One app and one database, split into modules by business feature. Each direct sub-package of `com.loanapp` is a module.

```
src/main/java/com/loanapp
├── LoanAppApplication.java        starts the app (port 8082)
├── common/                        shared by all modules: PageResponse, Problems, CommonExceptionHandler, OpenApiConfig
├── user/                          the user module
│   ├── UserLookup, UserSummary, UserDeletingEvent     <- public API: the only types other modules may use
│   └── internal/                  User, Address, UserRepository, UserService, UserValidator, UserController, DTOs, exceptions
└── loanapplication/               the loan module
    ├── LoanApplication            entity (stores userId, not a link to User)
    ├── LoanApprovalService        domain service: the approval rule, pure Java
    ├── LoanApplicationService     use case: look up the user, decide, save
    ├── LoanApplicationController  REST endpoints
    └── UserDeletionGuard          refuses to delete a user who has loan applications
```

```
loanapplication ──> user (API only)
       │               │
       └──> common <───┘
```

- The loan module asks for users only through `UserLookup`; it never sees the `User` entity or `UserRepository`.
- The user module never imports the loan module. To stop a delete, it publishes `UserDeletingEvent` and the loan module listens.
- `ModularityTests` (Spring Modulith) fails the build if a module uses another module's `internal` package or if modules depend on each other in a circle.

## Approval rule

10.5% yearly interest. EMI = P × r × (1 + r)^n / ((1 + r)^n − 1), with r = monthly rate, n = months.

1. No monthly income → REJECTED
2. Amount more than 40 × monthly income → REJECTED
3. EMI more than 50% of monthly income → REJECTED
4. Otherwise → APPROVED (the reason says what share of income the EMI takes)

Example: income 50,000, loan 10,00,000 over 60 months → EMI 21,493.90 (43.0%) → APPROVED.

## Endpoints

| Method | Path | Does | Success |
|---|---|---|---|
| POST | `/api/users` | Create a user (`createUser`) | 201 + `Location` |
| GET | `/api/users/{id}` | Read one user (`getUserById`) | 200 |
| GET | `/api/users?page=&size=&sort=` | List users, one page at a time | 200 |
| PUT | `/api/users/{id}` | Replace a user's details (needs `version`) | 200 |
| DELETE | `/api/users/{id}` | Delete a user (refused with 409 if they have loan applications) | 204 |
| POST | `/api/loan-applications` | Apply for a loan; decided immediately | 201, `APPROVED` or `REJECTED` |
| GET | `/api/loan-applications/{id}` | Read one application | 200 |
| GET | `/api/loan-applications?userId=&page=&size=` | List applications, optionally for one user | 200 |

Errors use one JSON shape (`ProblemDetail`): 400 invalid input, 404 unknown user or application,
409 duplicate email, old version, or deleting a user with loan applications.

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

Example body for `POST /api/loan-applications`:

```json
{ "userId": 1, "amount": 1000000, "tenureMonths": 60, "purpose": "CAR" }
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
| `ModularityTests` (Spring Modulith) | modules only use each other's public API; no cycles |
| `UserValidatorTest` (unit, Mockito) | duplicate email (case-insensitive), old version refused before any DB call, can't take another user's email |
| `LoanApprovalServiceTest` (plain JUnit) | EMI formula, each approval rule, the 40× boundary |
| `UserApiIntegrationTest` (MockMvc + MySQL) | create + read back, 400 with one message per field (including `address.pincode`), 409 duplicate email, 404, update + stale version, delete, paging |
| `LoanApplicationApiIntegrationTest` (MockMvc + MySQL) | approved and rejected applications, unknown user 404, invalid fields 400, list by user, a user with loans can't be deleted |
