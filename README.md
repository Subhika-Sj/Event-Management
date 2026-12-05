# 🎟️ Event Management System

-A Java-based backend application built using Spring Boot to manage events, user registrations, ticket generation and attendee check-ins.


## System Architecture

Client (Swagger UI)
       |
Security Layer (JWT)
       |
Controller Layer
       |
Service Layer
       |
Repository Layer
       |
PostgreSQL Database

Redis - Token Management
Email Service - Notifications


## 🚀 Tech Stack

| Category | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.5 |
| Security | Spring Security + JWT (JJWT 0.11.5) |
| Database | PostgreSQL 16 |
| Cache / Token Store | Redis |
| ORM | Hibernate / Spring Data JPA |
| Email | JavaMailSender + Gmail SMTP |
| Documentation | SpringDoc OpenAPI (Swagger UI) |
| Build Tool | Maven |

---

## 📦 Modules

### 1. 🔐 User & Auth Module
- JWT-based authentication with **refresh token rotation**
- Role-based access control: `ADMIN`, `ORGANISER`, `ATTENDEE`
- Email verification on signup via **tokenized link (15-min TTL in Redis)**
- Password reset flow with **single-use token stored in Redis**
- **Token blacklisting on logout** — invalidated tokens rejected via Redis
- BCrypt password hashing

### 2. 📅 Event Management Module
- Organiser creates events: title, description, venue, date/time, capacity, price
- **Event State Machine:** `DRAFT → PUBLISHED → ONGOING → COMPLETED / CANCELLED`
- Publish, unpublish, cancel events
- **Soft delete** — historical data retained for reporting
- Admin can feature or suppress events platform-wide
- Pagination + sorting on event listing

### 3. 🎟️ Registration & Capacity Module
- **Atomic seat reservation using database-level row locking (`SELECT FOR UPDATE`)** — prevents overselling under concurrent load
- **Waitlist auto-enrolment** when event is full
- **Waitlist promotion is synchronous within the cancellation transaction** — ensures exactly one promotion per cancellation
- **Duplicate registration guard** — one active registration per user per event (DB unique constraint)
- Automatic ticket generation on confirmed registration

### 4. 🎫 Ticketing Module
- **Unique UUID-based QR token** generated per confirmed registration
- Ticket statuses: `CONFIRMED`, `USED`, `CANCELLED`
- **Idempotent check-in endpoint** — double scan returns 200, not error
- Attendee can view all their tickets via API

### 5. 📧 Notification Module
- **Async email notifications** via Spring `@Async` + JavaMailSender
- Triggers: registration confirmed, waitlisted, waitlist promoted, event cancelled, password reset, email verification
- **24-hour reminder** via `@Scheduled` cron — queries events in next 24 hours and batches emails
- **Email retry queue** (DB table) — failed emails retried every 5 minutes, max 3 attempts

### 6. 📊 Admin & Analytics Module
- Event dashboard: total registrations, confirmed count, waitlist count, check-in rate
- **Revenue summary per organiser** (price × confirmed registrations)
- **Bulk cancel event** with notification to all registered attendees
- Feature / unfeature events platform-wide

### 7. 🔍 Search & Filter
- Search published events by **title, venue, price range, date range**
- Full pagination support with configurable **sort by field and direction**

### 8. 🏥 Health & Monitoring
- **Spring Boot Actuator** exposes health endpoint at `/actuator/health`
- Automatically monitors:
    - PostgreSQL database connectivity
    - Redis connectivity
    - Disk space
    - Application status
- Returns `UP` or `DOWN` per component — useful for load balancers
  and deployment pipelines to verify service health before routing traffic

**Sample Response:**
```json
{
    "status": "UP",
    "components": {
        "db": { "status": "UP" },
        "redis": { "status": "UP" },
        "diskSpace": { "status": "UP" }
    }
}
```
---

## 🗄️ Database Schema

```
users
  id, name, email, password_hash, role, is_verified, created_at

events
  id, organiser_id(FK), title, description, venue, event_date,
  max_capacity, price, status, is_featured, is_deleted, created_at

registrations
  id, user_id(FK), event_id(FK), status, registered_at
  UNIQUE(user_id, event_id)

tickets
  id, registration_id(FK), token(UUID), status, issued_at

team_registrations
  id, lead_user_id(FK), event_id(FK), member_count, group_token, created_at

email_retry_queue
  id, recipient, subject, body, attempts, next_retry_at, status, created_at
```

---

## 🔑 Key API Endpoints

| Method | Endpoint | Role | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register user |
| POST | `/api/auth/login` | Public | Login, return JWT + refresh token |
| GET | `/api/auth/verify-email` | Public | Verify email via token |
| POST | `/api/auth/forgot-password` | Public | Send password reset email |
| POST | `/api/auth/reset-password` | Public | Reset password with token |
| POST | `/api/auth/logout` | All | Blacklist token, logout |
| POST | `/api/events` | ORGANISER | Create event (DRAFT) |
| PATCH | `/api/events/{id}/publish` | ORGANISER | Publish event |
| PATCH | `/api/events/{id}/unpublish` | ORGANISER | Unpublish event |
| PATCH | `/api/events/{id}/cancel` | ORGANISER | Cancel event |
| DELETE | `/api/events/{id}` | ORGANISER | Soft delete event |
| GET | `/api/events` | All | Get published events (paginated) |
| GET | `/api/events/search` | All | Search + filter events |
| GET | `/api/events/featured` | All | Get featured events |
| POST | `/api/registrations/events/{id}` | ATTENDEE | Register for event (capacity + waitlist) |
| DELETE | `/api/registrations/{id}` | ATTENDEE | Cancel registration (triggers waitlist promotion) |
| GET | `/api/tickets/my-tickets` | ATTENDEE | Get all my tickets |
| POST | `/api/tickets/{token}/checkin` | ORGANISER | Check in attendee (idempotent) |
| GET | `/api/admin/events/{id}/stats` | ADMIN | Event registration analytics |
| GET | `/api/admin/events/stats` | ADMIN | All events analytics |
| GET | `/api/admin/organisers/revenue` | ADMIN | Revenue summary per organiser |
| DELETE | `/api/admin/events/{id}/cancel` | ADMIN | Bulk cancel + notify all attendees |
| PATCH | `/api/admin/events/{id}/feature` | ADMIN | Feature event |

---

## 🏃 Running Locally

### Prerequisites
- Java 17
- Maven 3.9+
- PostgreSQL 16
- Redis

### Steps

**1. Clone the repository:**
```bash
git clone https://github.com/Nandu0905/event-management-system.git
cd event-management-system
```

**2. Create PostgreSQL database:**
```sql
CREATE DATABASE eventmanagement;
```

**3. Update `application.yml`:**
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/eventmanagement
    username: postgres
    password: yourpassword
  mail:
    username: your-email@gmail.com
    password: your-app-password
```

**4. Run the application:**
```bash
mvn spring-boot:run
```

**5. Access Swagger UI:**
```
http://localhost:8080/swagger-ui/index.html
```

---

## 🧪 Testing the APIs

Use the built-in **Swagger UI** at `/swagger-ui/index.html`

**Quick test flow:**
1. Register as ORGANISER → verify email → login → copy token
2. Authorize Swagger with token
3. Create event → publish event
4. Register new ATTENDEE → verify → login → register for event
5. Get my tickets → copy token
6. Login as ORGANISER → check in attendee
7. Login as ADMIN → view stats and revenue

---

## 👨‍💻 Author 

Built as a portfolio project demonstrating production-grade Spring Boot backend development with real-world engineering patterns.

---

## 📄 License

MIT License
