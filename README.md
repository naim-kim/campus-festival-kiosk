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

![Customer flow on a phone: menu, payment, waiting, order number](docs/screenshots/customer-flow-phone.png)

| Menu and cart (desktop) | Kitchen board and pickup SMS (staff phone) |
|---|---|
| <img src="docs/screenshots/menu-cart-desktop.png" width="420"> | <img src="docs/screenshots/kitchen-board-phone.png" width="420"> |

<sub>Screenshots from a local run with sample orders. The payment QR is a placeholder.</sub>

## How it works

```
Customer (/menu)          Staff (/cook)
     │ POST /api/orders
     ▼
 PENDING_PAYMENT ──(staff press "결제 확인")──▶ PAID
                                               │ issues waiting ticket
                                               ▼
             CONFIRMED ─▶ COOKED ─▶ PICKED_UP
                 ▲           │          │
                 └── reopen ─┴──────────┘
```

- The customer pays by QR and shows the order number; the page picks up the waiting number once staff confirm
- "조리 완" opens a dialog that can text the customer a pre-filled pickup message
- Status changes are defined in one place (`StatusTransition`); anything else returns `409`
- One ticket per order, enforced by a row lock and a unique key on `order_id`
- The server prices orders from its own menu (`MenuItem`) and rejects options that are not on it
- Orders with toppings (`Order → OrderItem → OrderItemTopping`), transactional state changes
- Cooked or picked-up tickets can be **reopened** after a mistake
- **Revenue** view for the booth (`GET /api/cook/revenue`)
- Global API exception handler with a consistent error body

The staff payment step, the `409` checks, the one-ticket rule and server-side prices were added after the festival (December 2026). In the May 2026 code, the customer page marked its own order as paid.

## API

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/orders` | Create order |
| `GET` | `/api/orders/{orderId}` | Order detail |
| `GET` | `/api/orders/{orderId}/ticket` | Waiting ticket (`404` until paid) |
| `POST` | `/api/orders/{orderId}/paid` | Staff confirm payment → issue waiting ticket |
| `GET` | `/api/waiting/current` · `/api/waiting/pending-count` | Current number / queue size |
| `POST` | `/api/waiting/{ticketId}/confirm` | Save the customer's phone number (optional) |
| `GET` | `/api/cook/orders/pending` | Today's unpaid orders |
| `GET` | `/api/cook/tickets?status=` | Kitchen board |
| `POST` | `/api/cook/tickets/{id}/cooked` · `/picked-up` · `/reopen` | Ticket transitions |
| `GET` | `/api/cook/revenue` | Sales summary |

Swagger UI: `/swagger-ui/index.html`

## Run locally

```bash
# MySQL schema
mysql -u root -p -e "CREATE DATABASE menu DEFAULT CHARACTER SET utf8mb4"
mysql -u root -p menu < docs/MENU_DB.sql
# add src/main/resources/application.yml with your MySQL datasource
./gradlew bootRun
open http://localhost:8080/menu
```

Build a WAR for Tomcat: `./gradlew bootWar`

## What I'd improve next
- Login for staff pages and endpoints (there is none today)
- Server-sent events instead of manual refresh for the kitchen board
- Load the menu page from the server menu instead of a second copy in `menu.html`
- Optimistic locking on ticket transitions when several staff use `/cook` at once
