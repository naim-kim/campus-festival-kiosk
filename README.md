# 🌽 Campus Festival Kiosk

> A mobile ordering + waiting-number system I built solo for a campus festival food booth.
> 축제 부스용 모바일 주문·대기번호·주방 관리 웹 서비스 (1인 개발)

![Java](https://img.shields.io/badge/Java_8-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot_2.7-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-005F0F?style=flat-square&logo=thymeleaf&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-4479A1?style=flat-square&logo=mysql&logoColor=white)

**Period:** May 2026 · **Role:** solo (design, backend, frontend, deployment)

Built the core flow in one day before the festival, then ran it at our booth for 3 days (₩1.23M in sales).

## Why

Paper tickets and shouting numbers don't scale at a busy festival booth. Customers order from their phone, get a waiting number once paid, and staff run the kitchen from one dashboard — and can text the customer when the food is ready.

| Customer menu | Waiting number | Kitchen dashboard | Pickup SMS |
|---|---|---|---|
| <img src="docs/screenshots/customer-menu.png" width="200"> | <img src="docs/screenshots/waiting-number.png" width="200"> | <img src="docs/screenshots/cook-dashboard.png" width="200"> | <img src="docs/screenshots/customer-message.png" width="200"> |

## How it works

```
Customer (/menu)          Staff (/cook)
     │ POST /api/orders
     ▼
 PENDING_PAYMENT ──(staff confirms payment)──▶ PAID
                                               │ issues waiting ticket
                                               ▼
 ISSUED ─▶ CONFIRMED ─▶ COOKED ─▶ PICKED_UP
                           │
                           └─ "조리완" opens the phone's SMS app with the
                              customer's number + a pickup message pre-filled
```

- Orders with toppings (`Order → OrderItem → OrderItemTopping`), transactional state changes
- Tickets can be **reopened** if picked up by mistake
- **Revenue** view for the booth (`GET /api/cook/revenue`)
- Global API exception handler with a consistent error body

## API

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/orders` | Create order |
| `GET` | `/api/orders/{orderId}` | Order detail |
| `POST` | `/api/orders/{orderId}/paid` | Mark paid → issue waiting ticket |
| `GET` | `/api/waiting/current` · `/api/waiting/pending-count` | Current number / queue size |
| `POST` | `/api/waiting/{ticketId}/confirm` | Kitchen accepts ticket |
| `GET` | `/api/cook/tickets` | Kitchen board |
| `POST` | `/api/cook/tickets/{id}/cooked` · `/picked-up` · `/reopen` | Ticket transitions |
| `GET` | `/api/cook/revenue` | Sales summary |

Swagger UI: `/swagger-ui/index.html`

## Run locally

```bash
# MySQL schema & menu seed
mysql -u root -p < docs/MENU_DB.sql
# add src/main/resources/application.yml with your MySQL datasource
./gradlew bootRun
open http://localhost:8080/menu
```

Build a WAR for Tomcat: `./gradlew bootWar`

## What I'd improve next
- Server-sent events instead of polling for the kitchen board
- Optimistic locking on ticket transitions when several staff use `/cook` at once
