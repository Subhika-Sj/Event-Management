# 🎟️ Event Management System

-A backend system for managing events end-to-end from creation
and capacity control to registrations, ticketing, and automated
notifications. Built with Java 17 + Spring Boot 3.5, PostgreSQL,
and Redis. Handles real-world engineering challenges including
concurrent seat reservation with row-level locking, waitlist
promotion, JWT-based stateless authentication with token
blacklisting, async email processing with retry queue, and
role-based access control for Admin, Organiser, and Attendee.

## 🏗️ System Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                        CLIENT (Swagger UI)                       │
└──────────────────────────────┬──────────────────────────────────┘
                               │ HTTP Requests
                               ▼
┌─────────────────────────────────────────────────────────────────┐
│                     SECURITY LAYER                               │
│   JwtAuthenticationFilter → SecurityConfig → Role Validation     │
└──────────────────────────────┬──────────────────────────────────┘
                               │
                               ▼
┌─────────────────────────────────────────────────────────────────┐
│                     CONTROLLER LAYER                             │
│   AuthController │ EventController │ RegistrationController      │
│   TicketController │ AdminController                             │
└──────────────────────────────┬──────────────────────────────────┘
                               │
                               ▼
┌─────────────────────────────────────────────────────────────────┐
│                      SERVICE LAYER                               │
│   AuthService │ EventService │ RegistrationService               │
│   TicketService │ AdminService │ EmailService                    │
└────────────┬──────────────────────────────────┬─────────────────┘
             │                                  │
             ▼                                  ▼
┌────────────────────────┐        ┌─────────────────────────────┐
│    REPOSITORY LAYER    │        │       ASYNC / SCHEDULED      │
│  UserRepository        │        │  @Async Email Notifications  │
│  EventRepository       │        │  @Scheduled 24hr Reminders   │
│  RegistrationRepository│        │  Email Retry Queue (5 min)   │
│  TicketRepository      │        └──────────────┬──────────────┘
│  EmailRetryQueue       │                       │
└────────────┬───────────┘                       │
             │                                   │
             ▼                                   ▼
┌────────────────────────┐        ┌─────────────────────────────┐
│      PostgreSQL         │        │           Redis              │
│  users                 │        │  email:verify:{token} 15min  │
│  events                │        │  password:reset:{token} 15min│
│  registrations         │        │  refresh:{email} 7days       │
│  tickets               │        │  blacklist:{token} 24hr      │
│  team_registrations    │        └─────────────────────────────┘
│  email_retry_queue     │
└────────────────────────┘
```

---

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

## ⚙️ Non-Trivial Engineering Decisions

| Decision | Why |
|---|---|
| **Row-level locking** on seat reservation | Naive save-check-save causes race conditions at scale. `SELECT FOR UPDATE` prevents overselling without distributed locks |
| **Waitlist promotion inside cancellation transaction** | Ensures exactly one promotion per cancellation — no race condition |
| **Redis for token storage** (email verify, password reset, refresh token, blacklist) | Automatic TTL expiry without scheduled cleanup jobs |
| **Idempotent check-in** | Prevents double-scan errors at event entry without adding extra state |
| **Async email with retry queue** | `@Async` keeps registration response fast. Failed emails log to DB table for scheduled reprocessor |
| **Token blacklisting on logout** | Stateless JWT cannot be invalidated natively — Redis blacklist solves this cleanly |
| **BCrypt password hashing** | Industry standard — salted, one-way hash |
| **DTO pattern** | Entities never exposed directly in API responses — separates DB schema from API contract |
| **Constructor injection** | Over field injection — allows final fields, easier unit testing, Spring recommended |
| **Soft delete on events** | Historical data retained for analytics and reporting |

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

## 📁 Project Structure

```
src/main/java/com/eventmanager/eventmanagement/
│
├── config/
│   ├── SecurityConfig.java         # Spring Security + JWT + CORS
│   ├── SwaggerConfig.java          # OpenAPI + Bearer auth
│   └── RequestLoggingConfig.java   # Request/Response logging filter
│
├── controller/
│   ├── AuthController.java
│   ├── EventController.java
│   ├── RegistrationController.java
│   ├── TicketController.java
│   └── AdminController.java
│
├── service/
│   ├── AuthService.java
│   ├── EventService.java
│   ├── RegistrationService.java    # Row locking + waitlist logic
│   ├── TicketService.java
│   ├── AdminService.java
│   └── EmailService.java           # Async + Scheduled + Retry
│
├── entity/
│   ├── User.java
│   ├── Event.java
│   ├── Registration.java
│   ├── Ticket.java
│   ├── TeamRegistration.java
│   └── EmailRetryQueue.java
│
├── repository/
│   ├── UserRepository.java
│   ├── EventRepository.java        # Row lock query + search query
│   ├── RegistrationRepository.java # Waitlist query
│   ├── TicketRepository.java
│   └── EmailRetryQueueRepository.java
│
├── dto/
│   ├── auth/                       # RegisterRequest, LoginRequest, AuthResponse
│   ├── event/                      # CreateEventRequest, EventResponse, PagedEventResponse
│   ├── registration/               # RegistrationResponse
│   ├── ticket/                     # TicketResponse
│   └── admin/                      # EventStatsResponse, OrganiserRevenueResponse
│
├── security/
│   ├── JwtService.java             # Token generation + validation
│   ├── JwtAuthenticationFilter.java # Token extraction + blacklist check
│   └── UserDetailsServiceImpl.java
│
└── exception/
    ├── GlobalExceptionHandler.java  # @RestControllerAdvice
    └── ErrorResponse.java
```

---

## 🔒 Security Flow

```
Request → JwtAuthenticationFilter
              │
              ├── No token? → Continue (public endpoints)
              │
              ├── Token blacklisted in Redis? → 401 Unauthorized
              │
              ├── Token valid? → Extract email → Load user
              │
              └── Set SecurityContext → Continue to Controller
                          │
                          └── @PreAuthorize("hasRole('X')") → 403 if wrong role
```

---

## 📧 Email Flow

```
Registration confirmed
        │
        ├── @Async sendEmail() called → returns immediately
        │         │
        │         ├── Success → email delivered
        │         │
        │         └── Failure → saved to email_retry_queue
        │                           │
        │                    @Scheduled every 5 mins
        │                           │
        │                    Retry up to 3 attempts
        │                           │
        │                    Mark FAILED after 3rd attempt
        │
        └── API response returned instantly (not waiting for email)
```

---

## 🎯 Concurrency Flow (Seat Reservation)

```
User A ──────────────────────────────────────────────────────┐
User B ──────────────────────────┐                           │
                                 ▼                           ▼
                    findByIdWithLock(eventId)   findByIdWithLock(eventId)
                    [PostgreSQL ROW LOCK]        [WAITS...]
                                 │
                    countConfirmed = 99 (1 seat left)
                                 │
                    confirmed < maxCapacity? YES
                                 │
                    Save CONFIRMED + generate ticket
                                 │
                    COMMIT → lock released ──────────────────▶ User B proceeds
                                                              countConfirmed = 100
                                                              confirmed < maxCapacity? NO
                                                              Save WAITLISTED ✅
```

---

## 👨‍💻 Author 

Built as a portfolio project demonstrating production-grade Spring Boot backend development with real-world engineering patterns.

---

## 📄 License

MIT License
