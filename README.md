# Student Management System

A Spring Boot REST API with a web page for every role, for running a school: students, teachers, courses, classes, grades and GPA, attendance, timetable, exams, assignments, fees, reports, email alerts, audit log, backups and at-risk detection.

Built for the **Fundamentals of Programming** group project.

| | |
|---|---|
| Language | Java 17+ (tested on 17 and 21) |
| Framework | Spring Boot 3.5 (Web, Data JPA, Security, Validation, Mail, AOP) |
| Database | MySQL 8 (H2 in-memory for tests and quick demos) |
| Build | Maven (wrapper included: `mvnw` / `mvnw.cmd`) |
| Auth | JWT tokens, BCrypt password hashing, 4 roles |
| Extras | OpenPDF (report cards), Commons CSV, Chart.js dashboard, Swagger UI |

---

## Contents
1. [Features](#1-features)
2. [Software to install](#2-software-to-install)
3. [Step-by-step: run it in IntelliJ IDEA](#3-step-by-step-run-it-in-intellij-idea)
4. [Sample login accounts](#4-sample-login-accounts)
5. [Testing the API (browser, Swagger, Postman)](#5-testing-the-api)
6. [Running the automated tests](#6-running-the-automated-tests)
7. [Optional: email, Docker, GitHub + CI](#7-optional-extras)
8. [Project structure](#8-project-structure)
9. [Business rules](#9-business-rules)
10. [API reference](#10-api-reference)
11. [Troubleshooting](#11-troubleshooting)

---

## 1. Features

1. **Login with roles** - ADMIN, TEACHER, STUDENT, PARENT. Passwords hashed with BCrypt; every request carries a JWT.
2. **Full CRUD** for students, teachers, courses and classes with **search, sorting, filtering and pagination**.
3. **Enrollment, grade entry, automatic GPA** (credit weighted, 4.0 scale) and **class / course rankings**.
4. **Attendance tracking** with an **alert email when a student falls below 75%**.
5. **Timetable with clash detection** (same class, same teacher or same room at overlapping times), **exams** (also clash-checked) and **assignment file uploads**.
6. **Fees and payments** (partial payments, balance, overdue, summary).
7. **Web page with forms for every role** (see section 5.1), **dashboard with charts** (grade spread, attendance trend, GPA by class), **PDF report cards** and **CSV export**.
8. **Email notifications** for new results and low attendance (works without SMTP: emails are printed to the console).
9. **Audit log** of who changed what, and **database backup & restore**.
10. **At-risk student detection** based on GPA, attendance and failing courses.

Also: clean layers (controller / service / repository / model / dto), validation with clear JSON error messages, sample data on first start, 67 automated tests, Dockerfile, docker-compose and a GitHub Actions workflow.

---

## 2. Software to install

Install these once. Free versions are enough.

| # | Software | Why | Download |
|---|---|---|---|
| 1 | **JDK 21** (or 17) - Eclipse Temurin recommended | Runs Java | https://adoptium.net |
| 2 | **IntelliJ IDEA** (Community is fine) | Code editor / runner | https://www.jetbrains.com/idea/download |
| 3 | **MySQL Server 8** + **MySQL Workbench** | The database + a GUI to look at it | https://dev.mysql.com/downloads/installer/ (Windows) or https://dev.mysql.com/downloads/mysql/ (macOS/Linux) and https://dev.mysql.com/downloads/workbench/ |
| 4 | **Postman** | Send requests to the API | https://www.postman.com/downloads/ |
| 5 | **Git** | Version control, share the project with your group | https://git-scm.com/downloads |
| 6 | Docker Desktop *(optional)* | Run everything with one command | https://www.docker.com/products/docker-desktop/ |

You do **not** need to install Maven: the project contains the Maven Wrapper (`mvnw`), and IntelliJ has Maven built in.

**While installing MySQL**, you will be asked for a **root password**. Write it down. The project assumes `root` / `root`; if you choose another password you will set it in step 3.4.

Check Java in a terminal (Command Prompt / PowerShell / Terminal):
```bash
java -version      # should print 17 or 21
```

---

## 3. Step-by-step: run it in IntelliJ IDEA

### 3.1 Get the project
* Unzip `student-management-system.zip` somewhere simple, e.g. `C:\projects\student-management-system` or `~/projects/student-management-system`.
* (Or, if your group put it on GitHub: `git clone <your-repo-url>`.)

### 3.2 Open it in IntelliJ
1. Start IntelliJ IDEA -> **Open** -> select the `student-management-system` folder (the one containing `pom.xml`) -> **OK**.
2. If asked "Trust project?", click **Trust Project**.
3. IntelliJ detects Maven and downloads the libraries (progress bar at the bottom). The first time this takes a few minutes. Wait until it finishes.
4. Set the JDK: **File -> Project Structure -> Project -> SDK** -> choose your JDK 21 (or 17). If none is listed: **Add SDK -> Download JDK -> Version 21, Vendor Eclipse Temurin**.
5. Lombok: IntelliJ includes the Lombok plugin. If you see a popup "Enable annotation processing", click **Enable**.

### 3.3 Create the database
The app creates the database automatically (`createDatabaseIfNotExist=true`) and creates all tables on first start. If you prefer to create it yourself, open **MySQL Workbench**, connect to `localhost` as `root`, and run:
```sql
CREATE DATABASE student_management CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
*(Optional, better practice: a dedicated user instead of root)*
```sql
CREATE USER 'sms_user'@'localhost' IDENTIFIED BY 'sms_password';
GRANT ALL PRIVILEGES ON student_management.* TO 'sms_user'@'localhost';
FLUSH PRIVILEGES;
```

### 3.4 Configure the database password
Open `src/main/resources/application.properties`. The important lines are:
```properties
spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/student_management?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC}
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:root}
```
`${DB_PASSWORD:root}` means "use the environment variable `DB_PASSWORD`, otherwise `root`". Choose **one** way:

* **Easiest:** change `root` after the colon to your MySQL password, e.g. `${DB_PASSWORD:MyPass123}`.
* **Better (keeps passwords out of Git):** in IntelliJ, **Run -> Edit Configurations -> StudentManagementApplication -> Environment variables** and add `DB_PASSWORD=MyPass123` (and `DB_USERNAME=sms_user` if you created that user).

### 3.5 Run
1. Open `src/main/java/com/university/sms/StudentManagementApplication.java`.
2. Click the green **Run** arrow next to `public class StudentManagementApplication`.
3. Watch the **Run** window. Success looks like:
   ```
   Started StudentManagementApplication in 8.1 seconds
   Sample data ready: 12 students, 3 teachers, 6 courses. Log in as admin / admin123.
   ```
4. Open **http://localhost:8080** in your browser and sign in.

### 3.6 No MySQL yet? Quick demo mode
Run with the **h2** profile to use an in-memory database (data is lost when you stop):
**Run -> Edit Configurations -> StudentManagementApplication -> Environment variables** -> add `SPRING_PROFILES_ACTIVE=h2` -> Run.
From a terminal: `./mvnw spring-boot:run -Dspring-boot.run.profiles=h2` (Windows: `mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=h2`).
The H2 console is at http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:sms`, user `sa`, empty password).

### 3.7 Look at the data in MySQL Workbench
Refresh the **Schemas** panel -> `student_management` -> **Tables**. Right-click `students` -> **Select Rows**.

---

## 4. Sample login accounts

Created automatically on the first start (only when the `users` table is empty):

| Role | Username | Password | Can do |
|---|---|---|---|
| Admin | `admin` | `admin123` | Everything, in every course (grades, attendance and assignments through the API, the rest on the web page) |
| Teacher | `teacher1` / `teacher2` | `teacher123` | Grades, attendance, exams and assignments of the courses they teach; students (read), dashboard, CSV |
| Student | `student1` | `student123` | Own record, GPA, attendance, fees, report card, upload assignments |
| Parent | `parent1` | `parent123` | Their children (student1 and Kwame Johnson): grades, attendance, fees, report card |

Sample data: 2 classes, 3 teachers, 6 courses, 12 students with grades, 20 days of attendance, a timetable, exams, assignments, fees and payments. Two students (Zainab Okoro and Mia Novak) are deliberately weak so the at-risk and low-attendance features have something to show.

To start again from fresh sample data: drop the database in Workbench (`DROP DATABASE student_management;`) and restart the app.

---

## 5. Testing the API

### 5.1 Web page
http://localhost:8080 - the tabs depend on who signs in:

| Role | Tabs |
|---|---|
| Admin | Dashboard, Students, Teachers, Courses (**Students** button = who takes the course), Classes, Timetable, Exams, Accounts, Fees (and payments) |
| Teacher | Dashboard, Grades, Attendance, Assignments (with submissions and marks), Exams, for the courses they teach |
| Student | My record (grades, attendance, fees, payments, report card), Timetable and exams (view only), Assignments (hand in a file) |
| Parent | My children (the same record page), Timetable and exams; both view only |

**Adding a new student from start to finish** (as admin): **Accounts** -> add the parent (optional) -> **Students** -> **Add student**, choose the class and parent, and fill in a username and password -> **Courses** -> **Students** -> add them to their courses. Never type accounts straight into MySQL: passwords must be stored hashed, and the app does that for you.

**Timetable and exams** (as admin): **Timetable** -> **Add lesson** or **Edit**. When you choose a course, its class is filled in and its own teacher is used. If the class, teacher or room is already busy, the form says what it clashes with and nothing is saved. Teachers add and edit exams on their own **Exams** tab.

### 5.2 Swagger UI (in the browser, no install)
1. Open http://localhost:8080/swagger-ui.html
2. Find **auth-controller -> POST /api/auth/login -> Try it out**, body:
   ```json
   { "username": "admin", "password": "admin123" }
   ```
   Click **Execute** and copy the `token` value from the response.
3. Click **Authorize** (top right), paste the token, **Authorize**. Now every endpoint can be tried.

### 5.3 Postman
1. Postman -> **Import** -> choose `postman/StudentManagementSystem.postman_collection.json`.
2. Open folder **1. Auth** -> **Login as admin** -> **Send**. The token is saved automatically into the collection variable `token`.
3. Every other request now works. Try **2. Students -> Search students**, **6. ... -> Add slot (CLASH -> 409)**, **8. ... -> Report card PDF** (use **Send and Download**).
4. To test permissions, run **Login as student1** and then try **Search students** - you get `403 Forbidden`.

### 5.4 curl (terminal)
```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' | python -c "import sys,json;print(json.load(sys.stdin)['token'])")
curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/students?q=jo&page=0&size=5&sort=lastName,asc"
```

### 5.5 What errors look like
```json
{
  "timestamp": "2026-12-16T15:15:11.55",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed: please correct the highlighted fields",
  "path": "/api/students",
  "fieldErrors": { "firstName": "First name is required", "email": "Email must be a valid email address" }
}
```
Status codes: 400 invalid input, 401 not logged in / bad password, 403 not allowed for your role (or a teacher changing a course they do not teach), 404 not found, 409 duplicate or timetable clash.

---

## 6. Running the automated tests

* **IntelliJ:** right-click the `src/test/java` folder -> **Run 'All Tests'**.
* **Terminal:** `./mvnw verify` (Windows: `mvnw.cmd verify`).

The tests use the in-memory H2 database, so MySQL does not need to be running.

| Test class | What it checks |
|---|---|
| `GradeCalculatorTest` | Score -> letter/points, weighted GPA, tie ranking |
| `GradeServiceTest` | Grade entry + notification, GPA, class and course rankings |
| `AttendanceServiceTest` | Percentage rule, alert when dropping below 75%, no repeated alerts, not-enrolled check |
| `TimetableServiceTest` | Class / teacher / room clashes, back-to-back slots allowed |
| `FeeServiceTest` | Partial and full payments, overpayment rejected, summary |
| `RiskServiceTest` | LOW / MEDIUM / HIGH rules |
| `StudentServiceTest`, `UserServiceTest` | Duplicates, login accounts, BCrypt hashing, edit, delete |
| `BackupServiceTest` | SQL escaping and statement splitting |
| `ApplicationIntegrationTest` | Whole app: login, paging, permissions, teachers limited to their own courses, validation, clash 409, PDF/CSV, audit log, backup + restore |

---

## 7. Optional extras

### 7.1 Real emails (Gmail example)
By default `app.mail.enabled=false` and emails are only printed to the console like:
`[EMAIL - not sent, SMTP disabled] To: ... | Subject: New result: CSC101 ...`

To send real emails:
1. Google Account -> Security -> turn on **2-Step Verification** -> create an **App password**.
2. Set environment variables in the IntelliJ run configuration:
   ```
   MAIL_ENABLED=true
   MAIL_USERNAME=yourname@gmail.com
   MAIL_PASSWORD=<the 16-character app password>
   MAIL_FROM=yourname@gmail.com
   ```
3. Restart. Enter a grade (`PUT /api/enrollments/{id}/grade`) and the student (and parent) receive an email. If SMTP fails, the app logs a warning and keeps working.

### 7.2 Docker (app + MySQL with one command)
```bash
docker compose up --build
```
Open http://localhost:8080. MySQL is exposed on port **3307** (so it does not clash with a local MySQL). Stop with `Ctrl+C`; remove everything with `docker compose down -v`.

Only the app image: `docker build -t sms .` then `docker run -p 8080:8080 -e DB_URL=... -e DB_PASSWORD=... sms`.

### 7.3 GitHub and CI
```bash
git init
git add .
git commit -m "Student Management System"
git branch -M main
git remote add origin https://github.com/<you>/<repo>.git
git push -u origin main
```
`.github/workflows/ci.yml` then runs on every push and pull request: builds and tests on Java 17 and 21, uploads the test reports, and builds the Docker image. See the **Actions** tab on GitHub.

---

## 8. Project structure

```
src/main/java/com/university/sms
├── StudentManagementApplication.java   <- main class (Run this)
├── config/        AppProperties, AuditAspect (audit log), DataSeeder (sample data), OpenApiConfig
├── security/      SecurityConfig, JwtService, JwtAuthenticationFilter, AccessGuard (row-level checks)
├── controller/    REST endpoints only: parse request, call service, return DTO
├── service/       Business logic (GPA, clashes, alerts, risk, PDF/CSV, backup, email)
├── repository/    Spring Data JPA interfaces + Specs (dynamic search filters)
├── model/         JPA entities (tables) and enums
├── dto/           Request / response records with validation annotations
├── exception/     Custom exceptions + GlobalExceptionHandler (JSON errors)
└── util/          GradeCalculator (grading scale, GPA, ranking)
src/main/resources
├── application.properties       <- MySQL settings (main)
├── application-h2.properties    <- in-memory database profile
└── static/                      <- web page: index.html, app.js (sign in, tabs), style.css, Chart.js
    └── js/                      <- ui.js (shared helpers), dashboard.js, admin.js, teacher.js, schedule.js (timetable, exams), family.js
src/test/java/...                <- unit + integration tests
postman/                         <- Postman collection
Dockerfile, docker-compose.yml, .github/workflows/ci.yml
```

**Request flow:** HTTP request -> `JwtAuthenticationFilter` (who are you?) -> `@PreAuthorize` (are you allowed?) -> Controller -> `@Valid` DTO -> Service (rules, `@Transactional`) -> Repository -> MySQL. Errors anywhere become JSON in `GlobalExceptionHandler`. After a successful POST/PUT/PATCH/DELETE, `AuditAspect` writes an audit log row.

**Tables:** users, students, teachers, school_classes, courses, enrollments (grades), attendance, timetable_entries, exams, assignments, submissions, fees, payments, audit_logs.

---

## 9. Business rules

**Grading scale (4.0)**

| Score | 90-100 | 85-89 | 80-84 | 75-79 | 70-74 | 65-69 | 60-64 | 0-59 |
|---|---|---|---|---|---|---|---|---|
| Grade | A | B+ | B | C+ | C | D+ | D | F |
| Points | 4.0 | 3.5 | 3.0 | 2.5 | 2.0 | 1.5 | 1.0 | 0.0 |

**GPA** = sum(credits x points) / sum(credits) over graded courses. **Ranking:** equal values share a rank (1, 2, 2, 4).

**Attendance %** = (PRESENT + LATE) / (PRESENT + LATE + ABSENT) x 100; EXCUSED is not counted. An alert email is sent once, when a new record takes a student from >= 75% to below 75% (after at least 4 records).

**At risk:** one factor each for GPA < 2.0, attendance < 75%, failing any course (score < 60). 1 factor = MEDIUM, 2+ factors (or GPA < 1.0, or attendance < 50%) = HIGH.

**Timetable clash:** same day, overlapping times (touching ends are fine) and the same class, teacher or room -> 409 Conflict with a description.

**Own courses only:** a teacher can enroll students, enter grades, mark attendance, and change exams, assignments and marks only in courses where they are the course teacher. Other courses answer 403 Forbidden, also through Swagger and Postman (`AccessGuard.requireOwnCourse`). An admin can change every course.

All thresholds are in `application.properties` under `app.*`.

**Backup & restore:** `POST /api/admin/backups` writes `backups/backup-<date>.sql` (INSERT statements for every table, created with plain JDBC so it works on MySQL and H2 without extra tools). `POST /api/admin/backups/{file}/restore` replaces all data in one transaction (if anything fails, nothing changes). For a full schema dump you can also use MySQL Workbench -> **Server -> Data Export**.

---

## 10. API reference

Full interactive list: http://localhost:8080/swagger-ui.html. Main endpoints:

| Area | Method & path | Roles |
|---|---|---|
| Auth | `POST /api/auth/login` | public |
| | `GET /api/auth/me`, `POST /api/auth/change-password` | any |
| | `POST /api/auth/register`, `GET /api/auth/users?role=`, `PUT /api/auth/users/{id}` (name, email, new password), `PATCH /api/auth/users/{id}/enabled?value=`, `DELETE /api/auth/users/{id}` | ADMIN |
| Students | `GET /api/students?q=&classId=&status=&gender=&page=&size=&sort=` | ADMIN, TEACHER |
| | `GET /api/students/mine` | STUDENT, PARENT |
| | `GET /api/students/{id}` (+ `/enrollments`, `/gpa`, `/attendance`, `/attendance/history`, `/fees`, `/payments`, `/submissions`) | ADMIN, TEACHER, own student, own parent |
| | `GET /api/students/{id}/risk` | ADMIN, TEACHER |
| | `POST`, `PUT /{id}`, `DELETE /{id}` | ADMIN |
| Teachers | `GET /api/teachers?q=&department=` , `GET /{id}`, `GET /{id}/timetable` | any |
| | `GET /api/teachers/me` | TEACHER |
| | `POST`, `PUT /{id}`, `DELETE /{id}` | ADMIN |
| Courses | `GET /api/courses?q=&teacherId=&classId=&credits=`, `GET /{id}` | any |
| | `GET /{id}/enrollments`, `GET /{id}/ranking` | ADMIN, TEACHER |
| | `POST`, `PUT /{id}`, `DELETE /{id}` | ADMIN |
| Classes | `GET /api/classes?q=&gradeLevel=&academicYear=`, `GET /{id}`, `GET /{id}/timetable` | any |
| | `GET /{id}/students`, `GET /{id}/ranking` | ADMIN, TEACHER |
| | `POST`, `PUT /{id}`, `DELETE /{id}` | ADMIN |
| Enrollment & grades | `POST /api/enrollments`, `DELETE /{id}`, `PUT /{id}/grade` | ADMIN, TEACHER (own courses) |
| Attendance | `POST /api/attendance`, `POST /bulk`, `GET ?courseId=&date=`, `GET /alerts` | ADMIN, TEACHER (marking: own courses) |
| Timetable | `GET /api/timetable?classId=&teacherId=` | any |
| | `POST`, `PUT /{id}`, `DELETE /{id}` | ADMIN |
| Exams | `GET /api/exams?courseId=`, `GET /{id}` | any |
| | `POST`, `PUT /{id}`, `DELETE /{id}` | ADMIN, TEACHER (own courses) |
| Assignments | `GET /api/assignments?courseId=`, `GET /{id}` | any |
| | `POST`, `PUT /{id}`, `DELETE /{id}`, `GET /{id}/submissions`, `PUT /submissions/{id}/grade` | ADMIN, TEACHER (changes: own courses) |
| | `POST /{id}/submissions` (multipart `file`, `studentId` for staff) | ADMIN, TEACHER (own courses), STUDENT |
| | `GET /submissions/{id}/file` | staff, own student, own parent |
| Fees | `GET /api/fees?studentId=&status=`, `GET /summary`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`, `POST /{id}/payments`, `GET /{id}/payments` | ADMIN |
| Dashboard | `GET /api/dashboard/summary`, `/grade-distribution`, `/attendance-trend?days=30`, `/gpa-by-class`, `/at-risk` | ADMIN, TEACHER |
| Reports | `GET /api/reports/report-card/{studentId}` (PDF) | staff, own student, own parent |
| | `GET /api/reports/students.csv`, `/grades.csv`, `/attendance.csv` | ADMIN, TEACHER |
| | `GET /api/reports/fees.csv` | ADMIN |
| Audit | `GET /api/audit-logs?username=&entityType=&action=` | ADMIN |
| Backup | `POST /api/admin/backups`, `GET /api/admin/backups`, `GET /{file}`, `DELETE /{file}`, `POST /{file}/restore`, `POST /restore-upload` | ADMIN |

Paging parameters on list endpoints: `page` (from 0), `size` (max 100), `sort=field,asc|desc` (repeatable). Dates `yyyy-MM-dd`, times `HH:mm`, date-times `yyyy-MM-ddTHH:mm:ss`.

---

## 11. Troubleshooting

| Problem | Fix |
|---|---|
| `Access denied for user 'root'@'localhost'` | Wrong MySQL password: see step 3.4. |
| `Communications link failure` / `Connection refused` | MySQL is not running. Windows: Services -> MySQL80 -> Start. macOS: System Settings -> MySQL -> Start. Or use the `h2` profile. |
| `Public Key Retrieval is not allowed` | Keep `allowPublicKeyRetrieval=true` in the URL (already there). |
| `Port 8080 was already in use` | Stop the other program, or add `PORT=8081` as an environment variable and use http://localhost:8081. |
| Red imports / "cannot find symbol getFirstName" | Maven not loaded or Lombok off: Maven tool window -> **Reload All Maven Projects**; Settings -> Build -> Compiler -> Annotation Processors -> **Enable**. |
| `invalid target release: 17` | Project SDK is older than 17: step 3.2.4. |
| 401 on every request | Log in again (tokens last 24 h) and send `Authorization: Bearer <token>`. |
| 403 Forbidden | That role is not allowed (see API reference), or a teacher tried to change a course they do not teach. Log in as `admin`. |
| Sample data missing | It is only inserted when the `users` table is empty and `app.seed.enabled=true`. |
| Emails not arriving | See 7.1; check the console for `Could not send email`. |
