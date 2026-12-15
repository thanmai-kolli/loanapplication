# LoanApplication

A Spring Boot + MySQL project from the Groww "Grow before you Groww" Month 2 plan, built in three steps:

| Step | What | Git tag |
|---|---|---|
| 1 | User management (basic CRUD) with Spring Boot and MySQL | `user-crud-version` |
| 2 | Modular monolith: `user` and `loanapplication` modules, `LoanApprovalService` | `modular-monolith-version` |
| 3 | Microservices: `user-service` and `loan-application-service`, talking over REST | `microservices-version` (this version, on `main`) |

## Tech

Java 17, Spring Boot 3.5, Spring Web, Spring Data JPA (Hibernate), MySQL 8, Bean Validation, springdoc (Swagger UI),
Spring `RestClient`, Spring Modulith (module boundary checks), JUnit 5 + Mockito + MockMvc + MockRestServiceServer.

## Two services

```
LoanApplication/
├── pom.xml                       aggregator: builds and tests both services
├── user-service/                 port 8083, database user_db
│   └── com.loanapp
│       ├── UserServiceApplication
│       ├── common/               PageResponse, Problems, CommonExceptionHandler, OpenApiConfig
│       └── user/                 User, Address, UserRepository, UserService, UserValidator, UserController, DTOs, exceptions
└── loan-application-service/     port 8082, database loan_db
    └── com.loanapp
        ├── LoanServiceApplication
        ├── common/               (its own copy)
        ├── loanapplication/      LoanApplication, LoanApprovalService, LoanApplicationService, controller, ...
        └── userclient/           UserLookup, UserSummary, RestUserLookup (calls user-service), UserClientConfig
```

```
client ──> loan-application-service :8082 ──GET /api/users/{id}──> user-service :8083
                     │                                                   │
                  loan_db                                             user_db
```

- Each service has its own database. There is no foreign key or join between users and loan applications.
- The loan service needs only id, name and income: `RestUserLookup` reads them from `GET /api/users/{id}`.
- `LoanApplicationService` depends on the `UserLookup` interface, exactly as in the modular monolith. Only the
  implementation changed: an HTTP client instead of a local class.
- user-service 404 → the loan service answers 404. user-service down, slow (2 s connect / 5 s read timeout) or failing → 503.
- user-service doesn't know the loan service exists. The step 2 rule "a user with loan applications can't be deleted"
  used an in-app event, which can't cross services; it's not enforced in this version.

## Approval rule

10.5% yearly interest. EMI = P × r × (1 + r)^n / ((1 + r)^n − 1), with r = monthly rate, n = months.

1. No monthly income → REJECTED
2. Amount more than 40 × monthly income → REJECTED
3. EMI more than 50% of monthly income → REJECTED
4. Otherwise → APPROVED (the reason says what share of income the EMI takes)

Example: income 50,000, loan 10,00,000 over 60 months → EMI 21,493.90 (43.0%) → APPROVED.

## Endpoints

user-service (http://localhost:8083/swagger-ui.html):

| Method | Path | Does | Success |
|---|---|---|---|
| POST | `/api/users` | Create a user (`createUser`) | 201 + `Location` |
| GET | `/api/users/{id}` | Read one user (`getUserById`); also what the loan service calls | 200 |
| GET | `/api/users?page=&size=&sort=` | List users, one page at a time | 200 |
| PUT | `/api/users/{id}` | Replace a user's details (needs `version`) | 200 |
| DELETE | `/api/users/{id}` | Delete a user | 204 |

loan-application-service (http://localhost:8082/swagger-ui.html):

| Method | Path | Does | Success |
|---|---|---|---|
| POST | `/api/loan-applications` | Apply for a loan; decided immediately | 201, `APPROVED` or `REJECTED` |
| GET | `/api/loan-applications/{id}` | Read one application | 200 |
| GET | `/api/loan-applications?userId=&page=&size=` | List applications, optionally for one user | 200 |

Errors use one JSON shape (`ProblemDetail`): 400 invalid input, 404 unknown user or application,
409 duplicate email or old version, 503 user-service unavailable.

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

1. MySQL 8 running locally. The databases `user_db` and `loan_db` are created on first start.
2. Both services read the same environment variables (never put the password in a file in Git):
   `LOANAPP_DB_USERNAME=root;LOANAPP_DB_PASSWORD=<your password>`
3. Start `UserServiceApplication` (port 8083) first, then `LoanServiceApplication` (port 8082).
4. Create a user in user-service's Swagger, then apply for a loan with that user's id in the loan service's Swagger.

Optional: `USER_SERVICE_URL` changes where the loan service looks for user-service (default `http://localhost:8083`).

## Test

From this folder, `mvn test` tests both services (databases `user_db_test` and `loan_db_test`, same environment variables).
user-service doesn't need to be running: the loan service's tests replace it with fakes.

| Service | Test | Checks |
|---|---|---|
| user | `UserValidatorTest` (unit, Mockito) | duplicate email (case-insensitive), old version refused before any DB call, can't take another user's email |
| user | `UserApiIntegrationTest` (MockMvc + MySQL) | create + read back, 400 per field, 409 duplicate email, 404, update + stale version, delete, paging |
| loan | `ModularityTests` (Spring Modulith) | modules inside the service only use each other's public API; no cycles |
| loan | `LoanApprovalServiceTest` (plain JUnit) | EMI formula, each approval rule, the 40× boundary |
| loan | `RestUserLookupTest` (MockRestServiceServer) | 200 read (extra fields ignored), 404 → empty, 500 and no connection → unavailable |
| loan | `LoanApplicationApiIntegrationTest` (MockMvc + MySQL, `@MockitoBean UserLookup`) | approved and rejected, unknown user 404, user-service down 503, invalid fields 400, list by user |
