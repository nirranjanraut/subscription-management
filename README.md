# Subscription Management System

A full-stack, SPA-style subscription management application built with **Java 17**, **Spring Boot 3.2**, **PostgreSQL**, and **Thymeleaf**.

---

## Features

| Feature | Detail |
|---|---|
| **Dashboard** | Live count of active/expired/inactive, expiring today & in next 3 days |
| **Subscriber enrollment** | Phone-number lookup pre-fills form, auto-calculates expiry |
| **Active subscribers list** | Sorted by nearest expiry date, paginated |
| **Subscription plans (admin)** | Create / edit / enable-disable plans with cost & duration |
| **Female extension** | Grant monthly-cycle extension days to female subscribers |
| **Reports** | Subscriber counts (live/ended), monthly trend, revenue by week/month/financial-year/custom range |
| **Batch job** | Daily midnight cron marks expired-active subscribers as INACTIVE |
| **Caching** | Caffeine in-process cache on plans, dashboard stats, active subscribers list, phone lookups |
| **DB indexes** | phone_number, enrollment_date, expiry_date, status |
| **SPA** | Single-page app via vanilla JS – no page reloads, all API calls are JSON |
| **CDN assets** | Bootstrap 5.3, Font Awesome 6.5, Chart.js 4.4 loaded from Cloudflare CDN with SRI hashes |

---

## Tech Stack

- Java 17
- Spring Boot 3.2.5
- Spring Data JPA (Hibernate)
- PostgreSQL 14+
- Thymeleaf (server-side initial render, SPA after load)
- Caffeine Cache
- Chart.js (via CDN)
- Bootstrap 5.3 (via CDN)

---

## Prerequisites

- JDK 17+
- Maven 3.8+
- PostgreSQL 14+

---

## Setup

### 1. Database

```bash
psql -U postgres -f src/main/resources/schema.sql
```

Or run the SQL manually:

```sql
CREATE DATABASE subscription_db;
```

Spring Boot's `ddl-auto=update` will create/update tables automatically on first run.

### 2. Configure Database

Edit `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/subscription_db
spring.datasource.username=postgres
spring.datasource.password=your_password
```

### 3. Build & Run

```bash
mvn clean package -DskipTests
java -jar target/subscription-mgmt-1.0.0.jar
```

Or with Maven directly:

```bash
mvn spring-boot:run
```

### 4. Open

```
http://localhost:8080
```

---

## Project Structure

```
src/main/java/com/subsmgmt/
├── SubscriptionMgmtApplication.java
├── config/
│   ├── CacheConfig.java               # Caffeine cache manager
│   └── GlobalExceptionHandler.java    # REST error handler
├── controller/
│   ├── HomeController.java            # Thymeleaf root route
│   ├── SubscriptionPlanController.java# /api/plans
│   ├── SubscriberController.java      # /api/subscribers
│   └── ReportController.java          # /api/dashboard, /api/reports
├── dto/
│   ├── ApiResponse.java
│   ├── DashboardDto.java
│   ├── ReportDto.java
│   ├── SubscriberDto.java
│   └── SubscriptionPlanDto.java
├── entity/
│   ├── Subscriber.java                # DB indexes defined here
│   └── SubscriptionPlan.java
├── repository/
│   ├── SubscriberRepository.java      # All JPA queries
│   └── SubscriptionPlanRepository.java
├── scheduler/
│   └── SubscriptionBatchJob.java      # @Scheduled cron midnight
└── service/
    ├── DashboardService.java
    ├── ReportService.java
    ├── SubscriberService.java
    └── SubscriptionPlanService.java

src/main/resources/
├── application.properties
├── schema.sql                         # Manual DB setup (optional)
├── static/
│   ├── css/app.css
│   └── js/app.js                      # SPA logic
└── templates/
    └── index.html                     # Single Thymeleaf template
```

---

## API Endpoints

### Plans
| Method | URL | Description |
|---|---|---|
| GET | /api/plans | All plans |
| GET | /api/plans/active | Active plans only (cached) |
| GET | /api/plans/{id} | Single plan |
| POST | /api/plans | Create plan |
| PUT | /api/plans/{id} | Update plan |
| PATCH | /api/plans/{id}/toggle | Enable/disable plan |

### Subscribers
| Method | URL | Description |
|---|---|---|
| GET | /api/subscribers/active | Paginated, sorted by nearest expiry |
| GET | /api/subscribers/lookup?phone= | Phone lookup (cached) |
| GET | /api/subscribers/{id} | Single subscriber |
| POST | /api/subscribers | Enroll new subscriber |
| PUT | /api/subscribers/{id} | Update subscriber |
| POST | /api/subscribers/{id}/extend | Grant female extension days |
| GET | /api/subscribers/expiring/today | Expiring today |
| GET | /api/subscribers/expiring/next3days | Expiring in next 3 days |

### Reports & Dashboard
| Method | URL | Description |
|---|---|---|
| GET | /api/dashboard | Dashboard stats (cached) |
| GET | /api/reports?period=MONTH | Report (WEEK/MONTH/FINANCIAL_YEAR/CUSTOM) |
| GET | /api/reports?period=CUSTOM&from=&to= | Custom date range report |

---

## Caching Strategy

| Cache Name | Evicted When |
|---|---|
| `subscriptionPlans` | Plan created / updated / toggled |
| `subscriberByPhone` | Subscriber enrolled with that phone |
| `activeSubscribers` | Subscriber enrolled, updated, or extended |
| `dashboardStats` | Subscriber enrolled, updated, extended, or batch run |

All caches expire after **5 minutes** (configurable in `CacheConfig.java`).

---

## Batch Job

`SubscriptionBatchJob` runs `@Scheduled(cron = "0 0 0 * * *")` — every day at midnight.

It executes a single bulk UPDATE:
```sql
UPDATE subscribers SET status = 'INACTIVE'
WHERE status = 'ACTIVE' AND expiry_date < TODAY
```

And evicts `activeSubscribers` and `dashboardStats` caches.

---

## Notes

- Financial year is April 1 – March 31 (Indian FY).
- Extension is restricted to `FEMALE` gender subscribers only.
- Static assets (CSS/JS) are served with content-hash versioning (`spring.web.resources.chain.strategy.content.enabled=true`) for CDN/browser cache busting.
- External assets (Bootstrap, Font Awesome, Chart.js) use Cloudflare CDN with SRI integrity hashes.
