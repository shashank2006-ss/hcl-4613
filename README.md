# FullStackJava_HCLTech

Repository for HCLTech Full Stack Java training modules, Core Java assessments, Spring Core & Spring Boot projects, HRMS microservices, React frontends, SQL scripts, testing demos, and certifications.

---

## Repository Structure

| Path | Description |
| --- | --- |
| [`Module1/`](Module1) | Core Java practice covering OOP, constructors, inheritance, abstraction, interfaces, generics, collections, exception handling, switch expressions, lambdas, and streams. |
| [`assignment/`](assignment) | Java & Spring Core assignments (`assignment1` employee bonus report, `assignment2` Spring annotation-based notification service). |
| [`HCL_Assessment_2_COREJAVA(2300320120233_SHASHANKSINGH)/`](HCL_Assessment_2_COREJAVA(2300320120233_SHASHANKSINGH)) | Core Java Assessment 2 — **College Library System** console app ([module README](HCL_Assessment_2_COREJAVA(2300320120233_SHASHANKSINGH)/README.md)). |
| [`SpringCoreFundamentals/`](SpringCoreFundamentals) | Spring Core (`spring-context` 6.2.13) examples for constructor, setter, and field dependency injection using the root [`pom.xml`](pom.xml). |
| [`SQL_hcl_training/`](SQL_hcl_training) | MySQL script [`hcl_training.sql`](SQL_hcl_training/hcl_training.sql) creating and querying `school_db` (`students` and `marks` tables). |
| [`BasicMockito/`](BasicMockito) | Spring Boot 4.2.0 (Java 21) unit testing project demonstrating JUnit 5 and Mockito (`@Mock`, `@InjectMocks`) with `StudentService`. |
| [`hclhrms/`](hclhrms) & [`hrms/`](hrms) | Starter Spring Boot WebMVC HRMS practice projects with employee controllers and repositories. |
| [`hrmsdatabase/`](hrmsdatabase) | HRMS Employee & Attendance service (Spring Boot 4.2.0, Java 21, Spring Security JWT, Spring Data JPA, MySQL, Eureka client). |
| [`hrms_microservices/`](hrms_microservices) | Multi-module Maven HRMS microservices suite (`hrmseurekaserver`, `hrmsapigateway`, `hrmspayroll`). |
| [`HRMSFRONTEND/`](HRMSFRONTEND) | Nexora HRMS React 19 + Vite + Bootstrap 5 frontend connected to the HRMS API Gateway. |
| [`jwtDemo/`](jwtDemo) | Full-stack JWT Auth & Posts app (Spring Boot + MySQL + React + Tailwind CSS + Docker Compose) and frontend testing demos ([README](jwtDemo/README.md)). |
| [`Certificates/`](Certificates) | Java certification PDFs (`InfosysSpringboardJava11.pdf`, `InfosysSpringboardJavaEssentials.pdf`, `java_basic certificate.pdf`). |

---

## Key Projects & How to Run

### 1. Nexora HRMS (Microservices + React Frontend)

The HRMS application is split into a service registry, API gateway, employee/attendance service, payroll service, and React frontend:

| Service / App | Directory | Port | Role |
| --- | --- | --- | --- |
| Eureka Server | `hrms_microservices/hrmseurekaserver` | `8031` | Service discovery registry |
| HRMS Database Service | `hrmsdatabase` | `8032` | Employee auth/directory & attendance APIs (`/v1/user/**`, `/v1/attendance/**`) |
| HRMS Payroll Service | `hrms_microservices/hrmspayroll` | `8033` | Salary structure & payroll calculation (`/api/payroll/**`, OpenFeign client) |
| API Gateway | `hrms_microservices/hrmsapigateway` | `8030` | Routes `/api/v1/**` → `hrmsdatabase` and `/api/payroll/**` → `hrmspayroll` |
| Nexora Frontend | `HRMSFRONTEND` | `5173` | React + Vite UI (proxies `/api/v1` and `/api/payroll` to `http://localhost:8030`) |

**Prerequisites:** Java 21, Maven, Node.js, and MySQL running on `localhost:3306` with schema `abeshclhrms`.

Set the shared environment variables before starting the backend services (see [`hrmsdatabase/SECURITY_SETUP.md`](hrmsdatabase/SECURITY_SETUP.md)):

```sh
export JWT_SECRET="replace-with-a-random-secret-at-least-32-bytes-long"
export DB_USERNAME="root"
export DB_PASSWORD="your-mysql-password"
```

Start the services in order:

```sh
# 1. Service Registry (port 8031)
cd hrms_microservices/hrmseurekaserver && ./mvnw spring-boot:run

# 2. Employee & Attendance Service (port 8032)
cd hrmsdatabase && ./mvnw spring-boot:run

# 3. Payroll Service (port 8033)
cd hrms_microservices/hrmspayroll && ./mvnw spring-boot:run

# 4. API Gateway (port 8030)
cd hrms_microservices/hrmsapigateway && ./mvnw spring-boot:run

# 5. Frontend (port 5173)
cd HRMSFRONTEND && npm install && npm run dev
```

---

### 2. JWT Demo (`jwtDemo/`)

A full-stack Spring Boot + React application with JWT authentication (`/api/v1/auth/register`, `/api/v1/auth/login`) and authenticated posts (`/api/v1/posts`), containerized with Docker Compose.

Provide `MYSQL_ROOT_PASSWORD`, `MYSQL_DATABASE`, and `JWT_SECRET` in `jwtDemo/.env`, then run:

```sh
cd jwtDemo
docker compose up --build
```

The frontend is served via Nginx on `http://localhost:80`.

#### Frontend Testing Demos (`jwtDemo/frontend-testing/`)

Includes three standalone testing setups documented in [`jwtDemo/frontend-testing/readme.md`](jwtDemo/frontend-testing/readme.md):

- `node-test/` — Node.js built-in `node:test` runner
- `jest-demo-react/` — Jest + Babel + React Testing Library
- `playwright-demo/` — Playwright end-to-end tests

---

### 3. Core Java Assessment 2 — College Library System

Console application built with Java 17+ (tested on Java 21) featuring books, magazines, DVDs, member registration, borrow/return workflows, waitlists, late-fee calculation, custom exceptions, a generic in-memory repository, and an LRU search cache.

```sh
cd "HCL_Assessment_2_COREJAVA(2300320120233_SHASHANKSINGH)"
javac -d out $(find src -name "*.java")
java -cp out com.hel.library.Main
```

---

### 4. BasicMockito (`BasicMockito/`)

Spring Boot unit testing example using JUnit 5 and Mockito to test `StudentService` with a mocked `StudentRepository`.

```sh
cd BasicMockito
./mvnw test
```

---

### 5. SQL Training (`SQL_hcl_training/`)

Run [`SQL_hcl_training/hcl_training.sql`](SQL_hcl_training/hcl_training.sql) in MySQL to create the `school_db` database, `students` and `marks` tables, indexes, and sample records.

---

## Tech Stack

- **Backend:** Java (17 / 21 / 27), Spring Core, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Spring Cloud Gateway, Netflix Eureka, OpenFeign, Maven
- **Frontend:** React 19, Vite, React Router, Bootstrap 5, Tailwind CSS, Axios
- **Database:** MySQL 8.4, H2
- **Testing & DevOps:** JUnit 5, Mockito, Jest, React Testing Library, Playwright, `node:test`, Docker, Docker Compose, Nginx
