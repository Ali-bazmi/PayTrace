# PayTrace — Setup Guide

A complete walkthrough from a fresh Windows / macOS / Linux machine to running the desktop app. Allow ~30 minutes the first time.

---

## 1 · Prerequisites

| Tool | Version | Why |
|------|---------|-----|
| **JDK** | 21 (LTS) | Build & run |
| **Maven** | 3.8+ | Dependency management |
| **SQL Server** | 2019+ (or Express / Developer Edition — both free) | Database |
| **SQL Server Management Studio (SSMS)** | latest | Run schema scripts |
| **Gmail account** *(optional)* | — | Real email notifications |

### Verify each tool

```bash
java --version       # should print 21.x
mvn --version        # should print 3.8.x or newer
```

If `java` reports an older version, install JDK 21 from https://adoptium.net and add it to `JAVA_HOME`.

---

## 2 · Database setup

### 2a · Create the database

In SSMS, connect to your local SQL Server and run:

```sql
CREATE DATABASE PayTraceDB;
GO
USE PayTraceDB;
GO
```

### 2b · Run the migrations

Open a new query window connected to **PayTraceDB** and execute the two migration files **in order**:

1. `database/migrations/V1__create_schema.sql` — creates 12 tables, foreign keys, and check constraints
2. `database/migrations/V2__seed_data.sql` — seeds 1 Admin, 1 Administrator owning a vendor, 3 demo Users, 5 invoices and 4 payments illustrating each match scenario

You'll see a "✓ Seed data inserted" message at the end of step 2.

### 2c · Verify

```sql
SELECT COUNT(*) FROM users;      -- expect 5
SELECT COUNT(*) FROM vendors;    -- expect 1
SELECT COUNT(*) FROM invoices;   -- expect 5
SELECT COUNT(*) FROM payments;   -- expect 4
```

### 2d · Default credentials

| Email | Password | Role |
|-------|----------|------|
| `admin@paytrace.com` | `Password123!` | Admin (no code needed) |
| `nemoknight5@gmail.com` | `Password123!` | Administrator (vendor code: `1234`) |
| `mhassaan890638@gmail.com` | `Password123!` | User (code: `1234`) — fully paid demo |
| `muhammadhassaanulmustafa@gmail.com` | `Password123!` | User (code: `1234`) — partial pay demo |
| `tahatasleem7@gmail.com` | `Password123!` | User (code: `1234`) — unpaid demo |

---

## 3 · Configure the app

Open `backend/src/main/resources/db.properties` and fill in:

```properties
# REQUIRED — JDBC
db.url=jdbc:sqlserver://localhost:1433;databaseName=PayTraceDB;encrypt=true;trustServerCertificate=true
db.username=YOUR_SQL_USER
db.password=YOUR_SQL_PASSWORD

# OPTIONAL — leave blank to skip real email and use in-app notifications only
mail.smtp.host=smtp.gmail.com
mail.smtp.port=587
mail.smtp.username=YOUR_GMAIL@gmail.com
mail.smtp.password=YOUR_GMAIL_APP_PASSWORD
mail.smtp.from.name=PayTrace
```

### Gmail App Password (only if you want real emails)

Regular Gmail passwords don't work with SMTP after May 2022. You need an **App Password**:

1. https://myaccount.google.com/security
2. Enable 2-Step Verification if you haven't already
3. Search "App passwords" → create one for "PayTrace"
4. Copy the 16-character password (no spaces) into `mail.smtp.password`

---

## 4 · Build & run

From the project root:

```bash
mvn -pl backend install -DskipTests       # ~1 min first time, downloads Maven deps
mvn -pl frontend javafx:run               # opens the app
```

A login window appears. Log in with `admin@paytrace.com` / `Password123!` to see the Admin dashboard, or with the Administrator account + code `1234` to see the per-vendor dashboard with Reconciliation, Reports, Alerts, etc.

---

## 5 · Demo flow (5 minutes)

The seeded demo invoices showcase each reconciliation outcome.

1. **Log in as the Administrator** (`nemoknight5@gmail.com` / `Password123!` / `1234`)
2. Open **Reconciliation** → **Run Auto Reconciliation**. The log shows each strategy executing.
3. Watch the dashboard refresh: the **Hassaan (Full Pay)** invoice is matched exactly; the **partial-pay** invoice is partially matched with a remaining balance; the overpayment invoice triggers a refund and a `REFUND_ISSUED` email; the unpaid one (Taha) still shows in the unmatched queue.
4. Open **Manual Reconciliation** to clear the unmatched queue, or **Split Payment** to allocate one bank deposit across multiple invoices.
5. **Reports** generates PDF (iText) or Excel (Apache POI) outputs for any of the five report types.

---

## Troubleshooting

| Symptom | Fix |
|---------|-----|
| `Cannot connect to JDBC URL` | Confirm SQL Server is running and TCP/IP is enabled in SQL Server Configuration Manager. Restart the service after changing. |
| `Login failed for user` | Switch to SQL Server Authentication mode (mixed mode) and reset the password in SSMS → Security → Logins. |
| `JavaFX runtime components are missing` | Run via `mvn -pl frontend javafx:run` (not the bare jar) — the plugin handles the module path automatically. |
| `Authentication failed` (SMTP) | Use a **Gmail App Password**, not your regular password. |
| App opens but dashboards are empty | You logged in as an Administrator who isn't the seeded one. Re-run V2 seed, or import your own invoices/payments via the Import screen. |
