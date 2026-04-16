# 🐛 Bug Tracking System
### Spring Boot 3 · MySQL 8 · Jira API · Gmail SMTP · Google Chat Webhooks

A production-ready enterprise bug tracking system with full REST API, Jira integration, email & Google Chat notifications, AI-powered fix suggestions, advanced search with pagination, and a dark-themed Thymeleaf dashboard.

---

## ✨ Features

| Feature | Details |
|---|---|
| **Bug CRUD** | Create, read, update, delete bugs |
| **Developer Management** | Manage dev profiles linked to Jira accounts |
| **Jira Integration** | Auto-creates Jira ticket on bug creation; auto-assigns to developer |
| **Email Notifications** | Styled HTML emails via Gmail SMTP on assignment & status change |
| **Google Chat** | Formatted webhook messages on bug events |
| **AI Fix Suggestions** | Keyword analysis generates debugging hints on bug creation |
| **Advanced Search** | Full-text keyword search + multi-criteria filters + pagination |
| **Dashboard UI** | Dark-themed Thymeleaf UI with stat cards, filters, and bug table |
| **Dashboard Stats** | Live bug counts per developer and per status |
| **Async Notifications** | Email and chat sent in background thread pool |
| **Graceful Degradation** | App runs fine when Jira/Email/Chat are not configured |

---

## 🏗 Architecture

```
┌──────────────────────────────────────────────────────────────────┐
│  Thymeleaf UI  │  REST API (Postman / Frontend)                  │
└────────────────┴───────────────┬────────────────────────────────┘
                                 │ HTTP
         ┌───────────────────────▼───────────────────────┐
         │          Spring MVC Controllers                │
         │  BugController · DeveloperController           │
         │  DashboardController                           │
         └───────────────────────┬───────────────────────┘
                                 │
         ┌───────────────────────▼───────────────────────┐
         │              Service Layer                     │
         │  BugService · DeveloperService                 │
         │  JiraService · AiSuggestionService             │
         └────┬──────────────────┬──────────────────┬────┘
              │                  │                  │
    ┌─────────▼──────┐  ┌────────▼───────┐  ┌──────▼─────────┐
    │  JPA Repository│  │  EmailService  │  │ GoogleChat     │
    │  (MySQL 8)     │  │  (Gmail SMTP)  │  │ (Webhook)      │
    └────────────────┘  └────────────────┘  └────────────────┘
              │
    ┌─────────▼─────────────────────┐
    │        Jira REST API          │
    │  (create ticket, assign dev)  │
    └───────────────────────────────┘
```

---

## ⚙️ Prerequisites

| Tool | Version | Notes |
|---|---|---|
| Java | 17+ | `java -version` to check |
| Maven | 3.8+ | `mvn -version` to check |
| MySQL | 8.0+ | Must be running |
| Jira | Cloud or Server | Optional — app degrades gracefully |
| Gmail account | Any | Optional — needs App Password |
| Google Chat space | Any | Optional — needs webhook URL |

---

## 🚀 Step-by-Step Setup

### 1 · Extract the project

```bash
unzip bug-tracking-system.zip
cd bugtracker
```

### 2 · Create the database

```bash
# Option A — run the schema script (creates DB + tables + sample data)
mysql -u root -p < schema.sql

# Option B — let Spring Boot create tables automatically
# (sample data will be seeded by DataInitializer on first run)
mysql -u root -p -e "CREATE DATABASE bug_tracker_db CHARACTER SET utf8mb4;"
```

### 3 · Configure `application.properties`

Open `src/main/resources/application.properties` and set **at minimum** the database password:

```properties
# ── Required ──────────────────────────────────────────────────────
spring.datasource.password=YOUR_MYSQL_PASSWORD

# ── Email (Gmail) — optional ──────────────────────────────────────
spring.mail.username=your_email@gmail.com
spring.mail.password=abcd_efgh_ijkl_mnop   # 16-char App Password

# ── Jira — optional ───────────────────────────────────────────────
jira.base-url=https://your-domain.atlassian.net
jira.username=your-jira-email@example.com
jira.api-token=your_jira_api_token
jira.project-key=BUG

# ── Google Chat — optional ────────────────────────────────────────
google.chat.webhook-url=https://chat.googleapis.com/v1/spaces/...
```

### 4 · Gmail App Password (if using email)

1. Enable **2-Step Verification** on your Google account
2. Go to **Google Account → Security → App passwords**
3. Create a new App Password → copy the 16-character code
4. Paste it into `spring.mail.password` — **do not use your Gmail login password**

### 5 · Jira API Token (if using Jira)

1. Go to: https://id.atlassian.com/manage-profile/security/api-tokens
2. Click **Create API token** → give it a name → copy it
3. Paste into `jira.api-token`
4. To enable per-developer Jira assignment, find each developer's Jira Account ID:
   - Open Jira → Profile → copy `accountId=XXXXX` from the URL
   - Set it on the developer via `PUT /api/developers/{id}` with `jiraAccountId`

### 6 · Google Chat Webhook (if using chat)

1. Open Google Chat → your Space → ⚙️ → **Manage webhooks**
2. Click **Add webhook** → name it → copy the URL
3. Paste into `google.chat.webhook-url`

---

## ▶️ Running the Application

```bash
# 1. Build (skips tests for speed on first run)
mvn clean install -DskipTests

# 2. Run
mvn spring-boot:run

# 3. Run tests
mvn test
```

Application starts at **http://localhost:8080**

| URL | What you see |
|---|---|
| `http://localhost:8080/` | Bug dashboard with stats, filters, bug list |
| `http://localhost:8080/bugs/new` | Report a new bug |
| `http://localhost:8080/developers` | Developer management |
| `http://localhost:8080/api/bugs` | JSON REST API |

---

## 📡 Full API Reference

### Bugs — `POST /api/bugs`

```json
{
  "title": "NullPointerException on user login",
  "description": "NPE thrown at UserService.getProfileImage() when user has no avatar.",
  "priority": "CRITICAL",
  "developerId": 1
}
```

**Priority values:** `LOW` · `MEDIUM` · `HIGH` · `CRITICAL`

---

### All Bug Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/bugs` | Create bug (auto-creates Jira ticket + sends notifications if assigned) |
| `GET` | `/api/bugs` | List all bugs, newest first |
| `GET` | `/api/bugs?status=OPEN` | Filter by status |
| `GET` | `/api/bugs?priority=HIGH` | Filter by priority |
| `GET` | `/api/bugs?developerId=1` | Filter by developer |
| `GET` | `/api/bugs/{id}` | Get single bug |
| `GET` | `/api/bugs/search` | Advanced search (see params below) |
| `GET` | `/api/bugs/stats` | Dashboard stats |
| `PUT` | `/api/bugs/{id}` | Full update |
| `PATCH` | `/api/bugs/{bugId}/assign/{devId}` | Assign to developer |
| `PATCH` | `/api/bugs/{id}/unassign` | Remove assignment |
| `PATCH` | `/api/bugs/{id}/status?status=RESOLVED` | Update status only |
| `DELETE` | `/api/bugs/{id}` | Delete bug |

### Search Query Parameters

```
GET /api/bugs/search?keyword=login&priority=CRITICAL&status=OPEN
                    &developerId=2&unassigned=false
                    &page=0&size=20&sortBy=createdAt&sortDir=desc
```

| Param | Type | Description |
|---|---|---|
| `keyword` | string | Full-text search in title + description |
| `status` | enum | `OPEN` / `IN_PROGRESS` / `RESOLVED` / `CLOSED` |
| `priority` | enum | `LOW` / `MEDIUM` / `HIGH` / `CRITICAL` |
| `developerId` | long | Filter by assigned developer ID |
| `unassigned` | boolean | `true` = only bugs with no developer |
| `page` | int | Page index (0-based) |
| `size` | int | Page size (default 20) |
| `sortBy` | string | `createdAt` / `updatedAt` / `priority` / `status` |
| `sortDir` | string | `asc` / `desc` |

---

### Developer Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/developers` | Register developer |
| `GET` | `/api/developers` | List all (includes bug counts) |
| `GET` | `/api/developers/{id}` | Get by ID |
| `GET` | `/api/developers/email/{email}` | Get by email |
| `GET` | `/api/developers/{id}/bugs` | Get all bugs for developer |
| `PUT` | `/api/developers/{id}` | Update developer |
| `DELETE` | `/api/developers/{id}` | Delete developer |

### Developer Request Body

```json
{
  "name": "Alice Johnson",
  "email": "alice@example.com",
  "team": "Backend",
  "jiraAccountId": "5f3a2b1c9d8e7f6a5b4c3d2e"
}
```

---

### Sample API Response

```json
{
  "success": true,
  "message": "Bug created successfully",
  "timestamp": "2025-04-16T10:30:00",
  "data": {
    "id": 1,
    "title": "NullPointerException on user login",
    "description": "NPE thrown at UserService.getProfileImage()...",
    "priority": "CRITICAL",
    "status": "OPEN",
    "developerId": 1,
    "developerName": "Alice Johnson",
    "developerEmail": "alice@example.com",
    "jiraTicketId": "BUG-1001",
    "jiraTicketUrl": "https://your-domain.atlassian.net/browse/BUG-1001",
    "aiSuggestion": "💡 Suggested Fixes:\n• Check for null values before dereferencing...",
    "createdAt": "2025-04-16T10:30:00",
    "updatedAt": "2025-04-16T10:30:00"
  }
}
```

---

## 📁 Complete Project Structure

```
bugtracker/
├── pom.xml
├── schema.sql                                      ← DB schema + sample data
├── README.md
├── BugTracker.postman_collection.json              ← 16 ready-to-run API requests
│
└── src/
    ├── main/
    │   ├── java/com/bugtracker/
    │   │   ├── BugTrackingApplication.java         ← @SpringBootApplication + @EnableAsync
    │   │   ├── config/
    │   │   │   ├── AppConfig.java                  ← RestTemplate bean
    │   │   │   ├── AsyncConfig.java                ← Thread pool (4–10 threads)
    │   │   │   ├── DataInitializer.java            ← Seeds sample data on first run
    │   │   │   ├── JacksonConfig.java              ← ObjectMapper with Java Time support
    │   │   │   └── JiraConfig.java                 ← Jira credentials
    │   │   ├── controller/
    │   │   │   ├── BugController.java              ← Full REST API for bugs
    │   │   │   ├── DeveloperController.java        ← REST API for developers
    │   │   │   └── DashboardController.java        ← Thymeleaf page routes
    │   │   ├── service/
    │   │   │   ├── BugService.java                 ← Core business logic
    │   │   │   ├── DeveloperService.java           ← Developer CRUD
    │   │   │   ├── JiraService.java                ← Jira REST API client
    │   │   │   └── AiSuggestionService.java        ← Keyword-based fix suggestions
    │   │   ├── notification/
    │   │   │   ├── EmailNotificationService.java   ← @Async HTML email via SMTP
    │   │   │   └── GoogleChatNotificationService   ← @Async webhook messages
    │   │   ├── repository/
    │   │   │   ├── BugRepository.java              ← JPA + JpaSpecificationExecutor
    │   │   │   ├── BugSpecification.java           ← Dynamic multi-criteria queries
    │   │   │   └── DeveloperRepository.java
    │   │   ├── model/
    │   │   │   ├── Bug.java                        ← @Entity with Priority/Status enums
    │   │   │   └── Developer.java                  ← @Entity
    │   │   ├── dto/
    │   │   │   ├── BugDTO.java
    │   │   │   ├── BugSearchDTO.java               ← Pagination + filter params
    │   │   │   ├── DeveloperDTO.java
    │   │   │   └── ApiResponse.java                ← Uniform JSON wrapper
    │   │   └── exception/
    │   │       ├── BugNotFoundException.java
    │   │       ├── DeveloperNotFoundException.java
    │   │       ├── JiraIntegrationException.java
    │   │       └── GlobalExceptionHandler.java     ← @RestControllerAdvice
    │   └── resources/
    │       ├── application.properties
    │       ├── templates/
    │       │   ├── dashboard.html                  ← Stats cards + bug table + filters
    │       │   ├── bug-detail.html                 ← Detail view + assign + status update
    │       │   ├── bug-form.html                   ← New bug report form
    │       │   ├── developers.html                 ← Add/view/delete developers
    │       │   └── error.html                      ← Custom error page
    │       └── static/
    │           ├── css/styles.css                  ← Full dark-theme stylesheet
    │           └── js/app.js                       ← Toast helper + filter util
    └── test/
        ├── java/com/bugtracker/
        │   ├── BugServiceTest.java                 ← 7 unit tests (Mockito)
        │   └── BugControllerIntegrationTest.java   ← 9 integration tests (MockMvc + H2)
        └── resources/
            └── application-test.properties         ← H2 in-memory config for tests
```

---

## 🧪 Running Tests

```bash
# All tests (unit + integration, uses H2 in-memory — no MySQL needed)
mvn test

# Only unit tests
mvn test -Dtest=BugServiceTest

# Only integration tests
mvn test -Dtest=BugControllerIntegrationTest
```

---

## 🔧 Troubleshooting

| Problem | Fix |
|---|---|
| `Communications link failure` | MySQL not running: `sudo systemctl start mysql` |
| `Access denied for user 'root'` | Wrong password in `application.properties` |
| `Unknown database 'bug_tracker_db'` | Run `mysql -u root -p < schema.sql` first |
| Email `AuthenticationFailedException` | Use Gmail **App Password**, not your account password |
| Jira returns 401 | Check `jira.username` (must be email) and `jira.api-token` |
| `Port 8080 already in use` | Add `server.port=8081` to `application.properties` |
| Google Chat 403 | Webhook URL may have expired — regenerate in Google Chat |
| AI suggestion is generic | Normal for bugs without recognisable keywords |
