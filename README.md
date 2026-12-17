# LoanApplication

A Spring Boot + MySQL project from the Groww "Grow before you Groww" plan. Month 2 built it in three steps;
Month 3 adds Kafka, Redis and Docker on top of step 3.

| Step | What | Git tag |
|---|---|---|
| 1 | User management (basic CRUD) with Spring Boot and MySQL | `user-crud-version` |
| 2 | Modular monolith: `user` and `loanapplication` modules, `LoanApprovalService` | `modular-monolith-version` |
| 3 | Microservices: `user-service` and `loan-application-service`, talking over REST | `microservices-version` |
| Month 3 | Loan status events on Kafka + `notification-service`, Redis cache for users, Dockerfiles + docker-compose | `month3-version` (this version, on `main`) |

## Tech

Java 17, Spring Boot 3.5, Spring Web, Spring Data JPA (Hibernate), MySQL 8, Bean Validation, springdoc (Swagger UI),
Spring `RestClient`, Spring Kafka, Spring Cache + Redis, Spring Boot Actuator, Docker + docker-compose,
Spring Modulith (module boundary checks), JUnit 5 + Mockito + MockMvc + MockRestServiceServer + Embedded Kafka.

## Month 3 at a glance

```
                                      Kafka topic: loan-status-changed (3 partitions, key = userId)
client ─▶ loan-application-service :8082 ──publish──▶ ════════════ ──consume──▶ notification-service :8084
                 │  GET /api/users/{id}                       │ failures after 3 retries        │
                 ▼                                            ▼                                 ▼
          user-service :8083 ──▶ Redis (cache "users")   loan-status-changed.DLT          notification_db
                 │
              user_db              loan_db                 (everything starts with: docker compose up -d --build)
```

- **Loan status notifications.** After a decision is saved, `LoanApplicationService` publishes a `LoanStatusChangedEvent`
  through the `LoanEventPublisher` interface; `KafkaLoanEventPublisher` sends it with `KafkaTemplate` (key = userId, so one
  user's events stay in order; `acks=all`, idempotent producer). If Kafka is down the loan is still saved and the error is logged.
- **notification-service.** `LoanStatusListener` (`@KafkaListener`, group `notification-service`) reads each event,
  `NotificationService` logs a "NOTIFY user ..." line (a stand-in for SMS/email) and saves it in `notification_db`.
  At-least-once delivery + a unique `event_id` = each event is notified once. Offsets are committed after processing.
  Failures are retried 3 times (1 s apart), then sent to `loan-status-changed.DLT`; broken messages go there at once.
- **User profile caching.** `GET /api/users/{id}` uses `@Cacheable("users")` (cache-aside) in Redis, TTL 10 minutes,
  values as JSON (`users::5`). `PUT` and `DELETE` use `@CacheEvict`. If Redis is down, requests fall back to MySQL.
- **Containers.** Each service has a two-stage `Dockerfile` (Maven build, then a Java 17 runtime image, non-root user).
  `docker-compose.yml` runs MySQL, Kafka, Kafka UI, Redis and the three services.
- **Monitoring basics.** `/actuator/health` (database, and Redis in user-service) and `/actuator/metrics` (including
  `kafka.producer.*` / `kafka.consumer.*`) on every service; Kafka UI on http://localhost:8090 shows topics, messages and
  consumer lag.

## The services

```
LoanApplication/
├── pom.xml                       aggregator: builds and tests all three services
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
        ├── events/               LoanStatusChangedEvent, LoanEventPublisher, KafkaLoanEventPublisher, KafkaTopicConfig
        └── userclient/           UserLookup, UserSummary, RestUserLookup (calls user-service), UserClientConfig
notification-service/             port 8084, database notification_db
    └── com.loanapp
        ├── NotificationServiceApplication
        ├── common/               PageResponse, CommonExceptionHandler, OpenApiConfig
        └── notification/         LoanStatusListener, NotificationService, Notification, NotificationRepository,
                                  KafkaConsumerConfig (retries + DLT), NotificationController, LoanStatusChangedEvent
docker-compose.yml, .env.example  the whole stack in Docker
```

user-service also has `UserCacheConfig` (Redis cache settings) in its `user` package.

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
- The loan service tells the world about each decision through Kafka instead of calling notification-service directly,
  so it never waits for, or depends on, the notification side.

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

notification-service (http://localhost:8084/swagger-ui.html):

| Method | Path | Does | Success |
|---|---|---|---|
| GET | `/api/notifications?userId=&page=&size=` | Notifications created from loan events, newest first | 200 |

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

## Run everything with Docker (easiest)

Needs Docker Desktop running.

```powershell
Copy-Item .env.example .env      # then set MYSQL_ROOT_PASSWORD in .env (any password; .env is git-ignored)
docker compose up -d --build     # MySQL, Kafka, Kafka UI, Redis + the three services
docker compose ps                # all 7 should be running
docker compose logs -f notification-service
docker compose down              # stop (add -v to delete the MySQL data too)
```

| What | URL |
|---|---|
| user-service | http://localhost:8083/swagger-ui.html |
| loan-application-service | http://localhost:8082/swagger-ui.html |
| notification-service | http://localhost:8084/swagger-ui.html |
| Kafka UI | http://localhost:8090 |
| Health | http://localhost:8083/actuator/health (same path on 8082, 8084) |
| MySQL in Docker | `localhost:3307`, user `root`, password from `.env` |

See the cache: `docker exec -it loanapp-redis redis-cli KEYS "users::*"`

## Run from IntelliJ

1. MySQL 8 running locally. The databases `user_db`, `loan_db` and `notification_db` are created on first start.
2. Kafka and Redis from Docker: `docker compose up -d kafka kafka-ui redis`
3. All three services read the same environment variables (never put the password in a file in Git):
   `LOANAPP_DB_USERNAME=root;LOANAPP_DB_PASSWORD=<your password>`
4. Start `UserServiceApplication` (8083), `LoanServiceApplication` (8082) and `NotificationServiceApplication` (8084).
5. Create a user in user-service's Swagger, apply for a loan with that user's id, then see the notification in
   notification-service's Swagger.

Optional overrides: `USER_SERVICE_URL` (default `http://localhost:8083`), `KAFKA_BOOTSTRAP_SERVERS` (default
`localhost:9092`), `REDIS_HOST` / `REDIS_PORT` (default `localhost:6379`).

## Test

From this folder, `mvn test` tests all three services (databases `user_db_test`, `loan_db_test` and
`notification_db_test`, same environment variables). 39 tests. Docker is **not** needed: Kafka tests use Embedded Kafka,
the cache tests use an in-memory cache, and user-service is replaced with fakes.

| Service | Test | Checks |
|---|---|---|
| user | `UserValidatorTest` (unit, Mockito) | duplicate email (case-insensitive), old version refused before any DB call, can't take another user's email |
| user | `UserApiIntegrationTest` (MockMvc + MySQL) | create + read back, 400 per field, 409 duplicate email, 404, update + stale version, delete, paging |
| user | `UserCacheTest` | second read comes from the cache, update and delete evict, a 404 is never cached |
| loan | `ModularityTests` (Spring Modulith) | modules inside the service only use each other's public API; no cycles |
| loan | `LoanApprovalServiceTest` (plain JUnit) | EMI formula, each approval rule, the 40× boundary |
| loan | `RestUserLookupTest` (MockRestServiceServer) | 200 read (extra fields ignored), 404 → empty, 500 and no connection → unavailable |
| loan | `LoanApplicationApiIntegrationTest` (MockMvc + MySQL, `@MockitoBean UserLookup` and `LoanEventPublisher`) | approved and rejected, each decision published, unknown user 404, user-service down 503 (nothing published), invalid fields 400, list by user |
| loan | `KafkaLoanEventPublisherTest` (Embedded Kafka) | applying puts the event on the topic, key = userId, plain JSON without type headers |
| notification | `NotificationFlowTest` (Embedded Kafka + MySQL) | event → notification; the same event twice → one notification; broken messages → `loan-status-changed.DLT` |
