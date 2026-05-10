# PayTrace — Multivendor Payment Reconciliation System

**Software Design & Architecture · Final Project**

| | |
|---|---|
| **Team** | Ali Bazmi · Muhammad Hassaan ul Mustafa · Muhammad Taha |
| **Stack** | Java 21 · JavaFX 21 · SQL Server · Maven multi-module |
| **Patterns** | Strategy · Factory · Command · Observer · DAO · MVC · Singleton |
| **Companion docs** | [`SETUP.md`](SETUP.md) · [`USE_CASE_MAPPING.md`](USE_CASE_MAPPING.md) |

---

## What it does

PayTrace automates the painful spreadsheet-driven workflow of reconciling vendor invoices against bank payment records for small and medium-sized enterprises. An administrator imports invoice and bank-statement files; the engine walks four matching strategies (exact → vendor reference → tolerant → partial-payment) to pair invoices with payments automatically; anything that can't be matched lands in a manual reconciliation queue with confidence-ranked candidates and split-payment support; every action is undoable; users get real email notifications when their invoices are reconciled, partially paid, fully paid, refunded for overpayment, or overdue beyond tolerance.

---

## The 12 Use Cases

| # | Use Case | Actor | Where |
|---|----------|-------|-------|
| UC-01 | Login & Authenticate | Admin / Administrator / User | `Login.fxml` + `LoginController` + `AuthService` |
| UC-02 | Import Vendor Invoice File | Administrator | `Import.fxml` + `ImportController` + `ImportService` |
| UC-03 | Import Bank Statement File | Administrator | same screen, different action |
| UC-04 | Run Automatic Reconciliation | Administrator | `Reconciliation.fxml` + `ReconciliationService` |
| UC-05 | Apply Matching Strategy | Engine (sub) | `patterns/strategy/*` + `StrategyFactory` |
| UC-06 | Handle Partial Payments | Engine (sub) | `PartialPaymentStrategy` |
| UC-07 | Perform Manual Reconciliation | Administrator | `ManualReconciliation.fxml` |
| UC-08 | Split Payment Across Invoices | Administrator | `SplitPayment.fxml` + `SplitPaymentController` |
| UC-09 | Approve Invoices for Payment | Admin only | `InvoiceApproval.fxml` |
| UC-10 | Manage Connections / Master | Admin / Administrator | `ConnectionRequests.fxml` + `MyInvoices.fxml` |
| UC-11 | Generate Reports | Admin / Administrator | `Reports.fxml` + `ReportService` |
| UC-12 | View Dashboard & Analytics | All roles | `DashboardHome.fxml` |

A full file-by-file mapping with line references lives in [`USE_CASE_MAPPING.md`](USE_CASE_MAPPING.md).

---

## Three actors, three login flows

| Role | Why they exist | Login |
|------|---------------|-------|
| **Admin** | System-wide oversight + invoice approval (UC-09) | email + password |
| **Administrator** | Owns one Vendor; runs reconciliation, imports, reports for their vendor | email + password + 4-digit vendor code |
| **User** | Customer of a vendor — sees their invoices, pays, gets receipts | email + password + 4-digit access code OR submits a connection request |

---

## Quick Start

### 1 · Database

Open SSMS and run, in order:

```
database/migrations/V1__create_schema.sql
database/migrations/V2__seed_data.sql
```

The seed creates an Admin (`admin@paytrace.com`), one Administrator who owns vendor "Hat Vendor", and three test User accounts demonstrating fully-paid / partially-paid / overpaid / refunded / unpaid flows. Default password for every seeded account is `Password123!`.

### 2 · Configure DB credentials

`backend/src/main/resources/db.properties`:

```properties
db.url=jdbc:sqlserver://localhost:1433;databaseName=PayTraceDB;encrypt=true;trustServerCertificate=true
db.username=YOUR_SQL_USER
db.password=YOUR_SQL_PASSWORD

# Optional — real SMTP for payment / overdue / refund emails
mail.smtp.host=smtp.gmail.com
mail.smtp.port=587
mail.smtp.username=YOUR_GMAIL@gmail.com
mail.smtp.password=YOUR_GMAIL_APP_PASSWORD
mail.smtp.from.name=PayTrace
```

If SMTP isn't configured, in-app notifications still work; only the email branch silently fails.

### 3 · Build & Run

```bash
mvn -pl backend install            # builds + installs the backend jar
mvn -pl frontend javafx:run        # launches the desktop client
```

For full setup (JDK install, SQL Server install, Gmail App Password setup) see [`SETUP.md`](SETUP.md).

---

## Project layout

```
PayTrace/
├── README.md                     ← you are here
├── SETUP.md                      ← step-by-step environment setup
├── USE_CASE_MAPPING.md           ← every UC mapped to specific files & lines
├── pom.xml                       ← parent POM
│
├── database/
│   ├── config/db.properties      ← reference copy
│   ├── migrations/V1__create_schema.sql
│   ├── migrations/V2__seed_data.sql
│   └── sample-data/bank_test.csv
│
├── backend/                      ← business logic, DAOs, patterns
│   └── src/main/java/com/paytrace/
│       ├── config/               ← JDBC connection pool
│       ├── models/               ← domain entities + enums
│       ├── dao/                  ← data access (one class per table)
│       ├── services/             ← business logic boundary
│       ├── patterns/
│       │   ├── strategy/         ← Strategy pattern (4 matchers)
│       │   ├── factory/          ← Factory pattern (strategy creation)
│       │   ├── command/          ← Command pattern (undo / redo)
│       │   └── observer/         ← Observer pattern (alerts)
│       └── utils/                ← BCrypt, code generator, fuzzy match
│
└── frontend/                     ← JavaFX UI
    └── src/main/
        ├── java/com/paytrace/ui/
        │   ├── MainApp.java                ← entry point
        │   ├── controllers/                ← one per FXML
        │   └── utils/                      ← SceneNavigator, SessionManager
        └── resources/
            ├── fxml/                       ← 15 screens
            └── css/paytrace.css            ← single design system
```

---

## Design Patterns — where & why

| Pattern | Where | Why |
|---------|-------|-----|
| **Strategy** | `patterns/strategy/*` | Four interchangeable matching algorithms. Engine doesn't know which one is running. Adding a fifth strategy (e.g. ML-based) means adding one class — no other file changes. |
| **Factory** | `StrategyFactory` (Singleton) | Produces strategies in canonical order without exposing concrete classes to the engine. |
| **Command** | `patterns/command/*` | Every match (auto, manual, split) is wrapped in `MatchCommand` and pushed onto `CommandHistory`. Undo / redo is free. |
| **Observer** | `patterns/observer/*` + `AlertService` | Sidebar badge counts, dashboard tiles, and the alerts screen all subscribe to alert changes. Adding a new observer (e.g. a Slack webhook) means one new class — no service changes. |
| **DAO** | `dao/*` | Database details live in one class per entity. Services stay JDBC-free. Swap SQL Server for MySQL by editing those classes only. |
| **MVC** | FXML (V) ↔ Controller (C) ↔ Service+Model (M) | UI never touches DAOs directly — controllers delegate to services. |
| **Singleton** | `DatabaseConnection`, `SessionManager`, `AlertService`, `StrategyFactory`, `CommandHistory` | Single source of truth for cross-cutting state. |

---

## OOP — what to grade

* **Inheritance & polymorphism** — `User` is abstract; `AdminUser`, `AdministratorUser`, `RegularUser` extend it. Each overrides `canAccessVendor()`. `Notification` is abstract; `InAppNotification` and `EmailNotification` override `deliver()` for polymorphic dispatch.
* **Encapsulation** — every model is bean-style with private fields and getters/setters. DAOs are the only way to touch the DB.
* **Abstraction** — controllers depend on `ReconciliationService`, not on JDBC, the strategies, or the command history. Services depend on `MatchingStrategy`, not on its four implementations.
* **Composition over inheritance** — `ReconciliationContext` is composed inside the engine; strategies receive it rather than subclassing each other.

---

## Email notifications (real SMTP)

Sent to the User's registered Gmail address — runs on a background thread so the UI never blocks:

| Event | Type | Trigger |
|-------|------|---------|
| Partial payment received | `PAYMENT_RECEIVED` | Auto / manual reconciliation match where `amount < remaining` |
| Invoice fully paid | `PAYMENT_COMPLETED` | Match clears the remaining balance |
| Overpayment refunded | `REFUND_ISSUED` | Engine detects `paid > due`; refund persisted, email sent |
| Overdue invoice | `OVERDUE_WARNING` | Auto-recon run finishes with an unmatched invoice past `due_date + tolerance` |
| Connection approved | `CONNECTION_APPROVED` | Administrator approves a User's request — email contains the 4-digit access code |

---

## License & Acknowledgements

Submitted as coursework for the Software Design & Architecture course. Patterns based on the Gang of Four; fully-dressed use cases follow Alistair Cockburn's methodology.
