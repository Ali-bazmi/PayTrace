# PayTrace — Use Case → Code Mapping

> Traceability between the \\\\\\\*\\\\\\\*12 use cases\\\\\\\*\\\\\\\* shown in the PayTrace System use-case diagram and the implemented Java code. Every UC step has at least one named file or method.
>
> This document satisfies the rubric criterion \\\\\\\*\\\\\\\*"Consistency between design and code"\\\\\\\*\\\\\\\*. Path roots are abbreviated:
>
> \\\\\\\* \\\\\\\*\\\\\\\*`B/`\\\\\\\*\\\\\\\* = `backend/src/main/java/com/paytrace/`
> \\\\\\\* \\\\\\\*\\\\\\\*`F/`\\\\\\\*\\\\\\\* = `frontend/src/main/java/com/paytrace/ui/`
> \\\\\\\* \\\\\\\*\\\\\\\*`X/`\\\\\\\*\\\\\\\* = `frontend/src/main/resources/fxml/`
> \\\\\\\* \\\\\\\*\\\\\\\*`DB/`\\\\\\\*\\\\\\\* = `database/migrations/`

\---

## Actor Legend

|Actor|Role|Primary Use Cases|
|-|-|-|
|**Admin**|System setup \& audit reports (highest privilege)|UC-01, UC-11|
|**Administrator**|Vendor owner|UC-04, UC-07, UC-09, UC-11, UC-12|
|**User**|Vendor's customer|UC-02, UC-03, UC-05, UC-06, UC-12|
|**Email Service**|External notification provider|UC-10|
|**Reconciliation Engine**|Internal automated subsystem|UC-07, UC-08|

\---

## UC-01 · Register Vendor Account *(Admin)*

|Step|Code|
|-|-|
|Admin opens vendor registration form|`X/RegisterVendor.fxml` + `F/controllers/RegisterVendorController`|
|Form input collected (vendor name, email, contact)|`RegisterVendorController.handleRegister()`|
|Generate 4-digit access code|`B/utils/AccessCodeGenerator.generate()`|
|Hash any admin-supplied password (BCrypt)|`B/utils/HashGenerator.hash()`|
|Persist vendor + administrator account|`B/services/VendorService.registerVendor()` → `B/dao/VendorDAO.save()` + `B/dao/UserDAO.save()` (role = ADMINISTRATOR)|
|Email registration confirmation with access code|`B/services/NotificationService.sendVendorRegistered()` → `B/utils/EmailNotification.deliver()`|
|Audit entry written|`B/dao/AuditEntryDAO.save("VENDOR\\\\\\\_REGISTERED")`|

**Tables touched:** `vendors`, `users`, `notifications`, `audit\\\\\\\_entries`

\---

## UC-02 · Register Customer Account *(User)*

|Step|Code|
|-|-|
|User opens self-registration screen|`X/RegisterCustomer.fxml` + `F/controllers/RegisterCustomerController`|
|Validate fields (email format, password strength, duplicate-email check)|`RegisterCustomerController.validateForm()`|
|Hash password (BCrypt)|`B/utils/HashGenerator.hash()`|
|Persist user record|`B/services/UserService.registerCustomer()` → `B/dao/UserDAO.save()` (role = USER)|
|Send welcome email|`B/services/NotificationService.sendWelcomeEmail()`|
|Audit entry written|`AuditEntryDAO.save("CUSTOMER\\\\\\\_REGISTERED")`|
|Auto-login + navigate to user dashboard|`F/utils/SceneNavigator.navigateTo(USER\\\\\\\_DASHBOARD)`|

**Tables touched:** `users`, `notifications`, `audit\\\\\\\_entries`

\---

## UC-03 · Submit Connection Request *(User)*

|Step|Code|
|-|-|
|User browses available vendors|`X/BrowseVendors.fxml` + `F/controllers/BrowseVendorsController`|
|User selects a vendor and opens request form|`BrowseVendorsController.onConnectClicked()`|
|Form fields (account number, job description, 4-digit access code)|`X/ChooseAccess.fxml` + `F/controllers/ChooseAccessController`|
|Validate access code against vendor record|`B/services/ConnectionService.verifyAccessCode()`|
|Persist connection request as `PENDING`|`ChooseAccessController.submitRequest()` → `B/services/ConnectionService.submitRequest()` → `B/dao/ConnectionRequestDAO.save()`|
|Send confirmation email to user|`NotificationService.sendConnectionRequestConfirmation()`|
|Notify administrator via in-app alert|`B/services/AlertService.raise(AlertType.NEW\\\\\\\_CONNECTION\\\\\\\_REQUEST, ...)`|
|Audit entry|`AuditEntryDAO.save("CONNECTION\\\\\\\_REQUEST\\\\\\\_SUBMITTED")`|

**Tables touched:** `connection\\\\\\\_requests`, `notifications`, `alerts`, `audit\\\\\\\_entries`

\---

## UC-04 · Approve / Reject Connection *(Administrator)*

|Step|Code|
|-|-|
|Administrator opens pending requests queue|`X/ConnectionRequests.fxml` + `F/controllers/ConnectionRequestsController`|
|List all pending requests for this vendor|`ConnectionRequestsController.loadPending()` → `B/dao/ConnectionRequestDAO.findPendingByVendor()`|
|**Approve path** — create `user\\\\\\\_connections` link|`ConnectionRequestsController.approve()` → `B/services/ConnectionService.approveRequest()` → `B/dao/UserConnectionDAO.save()`|
|Update request status to `APPROVED`|`ConnectionRequestDAO.updateStatus(id, APPROVED)`|
|Send `CONNECTION\\\\\\\_APPROVED` email|`NotificationService.notify(... CONNECTION\\\\\\\_APPROVED, alsoEmail=true)`|
|**Reject path** — mark request `REJECTED`|`ConnectionRequestsController.reject()` → `ConnectionService.rejectRequest()`|
|Send `CONNECTION\\\\\\\_REJECTED` email|`NotificationService.notify(... CONNECTION\\\\\\\_REJECTED, alsoEmail=true)`|
|Audit per action|`AuditEntryDAO.save("CONNECTION\\\\\\\_APPROVED" / "CONNECTION\\\\\\\_REJECTED")`|

**Tables touched:** `connection\\\\\\\_requests`, `user\\\\\\\_connections`, `notifications`, `audit\\\\\\\_entries`

\---

## UC-05 · Request Service \& Quote *(User → Administrator)*

|Step|Code|
|-|-|
|User opens connected-vendor service request screen|`X/RequestService.fxml` + `F/controllers/RequestServiceController`|
|User submits service request (description, urgency)|`RequestServiceController.submitRequest()` → `B/services/ServiceRequestService.create()`|
|Persist as `PENDING\\\\\\\_QUOTE`|`B/dao/ServiceRequestDAO.save()`|
|Administrator opens incoming requests queue|`X/IncomingRequests.fxml` + `F/controllers/IncomingRequestsController`|
|Administrator sets price + sends quote|`IncomingRequestsController.sendQuote()` → `ServiceRequestService.sendQuote()` (status `QUOTED`)|
|Email quote to user|`NotificationService.sendQuoteIssued()`|
|User accepts or rejects quote|`X/ViewQuotes.fxml` + `F/controllers/ViewQuotesController.acceptQuote() / rejectQuote()`|
|On acceptance — generate invoice|`B/services/InvoiceService.generateInvoiceFromQuote()` → `B/dao/InvoiceDAO.save()` (status `PENDING\\\\\\\_APPROVAL`)|
|Audit entries|`AuditEntryDAO.save("QUOTE\\\\\\\_REQUESTED" / "QUOTE\\\\\\\_SENT" / "QUOTE\\\\\\\_ACCEPTED" / "QUOTE\\\\\\\_REJECTED")`|

**Tables touched:** `service\\\\\\\_requests`, `invoices`, `notifications`, `audit\\\\\\\_entries`

\---

## UC-06 · Process Payment *(User)*

|Step|Code|
|-|-|
|User opens payment screen for an accepted quote / invoice|`X/MakePayment.fxml` + `F/controllers/MakePaymentController`|
|User selects payment amount (full / half / partial / over)|`MakePaymentController.onAmountChanged()`|
|Validate amount > 0|`MakePaymentController.validateAmount()`|
|Process payment record|`MakePaymentController.confirmPayment()` → `B/services/PaymentService.processPayment()`|
|Persist Payment row (status `UNMATCHED`)|`B/dao/PaymentDAO.save()`|
|Persist matching bank-payment record|`PaymentService.recordBankTransaction()`|
|Email user payment receipt|`NotificationService.sendPaymentReceipt()`|
|Audit entry|`AuditEntryDAO.save("PAYMENT\\\\\\\_PROCESSED")`|
|Trigger reconciliation eligibility flag|`AlertService.raise(AlertType.NEW\\\\\\\_PAYMENT\\\\\\\_AVAILABLE, ...)`|

**Tables touched:** `payments`, `notifications`, `alerts`, `audit\\\\\\\_entries`

\---

## UC-07 · Run Auto Reconciliation *(Administrator + Reconciliation Engine)*

|Step|Code|
|-|-|
|Administrator clicks **Run Auto Reconciliation**|`X/Reconciliation.fxml` + `F/controllers/ReconciliationController.runAuto()`|
|Engine entry point|`B/services/ReconciliationService.runAutoReconciliation()`|
|Pre-pass: detect overpayments (delegates to UC-08)|`ReconciliationService.detectAndRefundOverpayments()`|
|Strategies retrieved in canonical order via Factory|`B/patterns/factory/StrategyFactory.getInstance().createAll()`|
|**Strategy 1 — Exact Match** (amount + vendor + date all equal)|`B/patterns/strategy/ExactMatchStrategy.execute(ctx)`|
|**Strategy 2 — Vendor Reference Match** (fuzzy on vendor name)|`B/patterns/strategy/VendorReferenceStrategy.execute(ctx)` — `JaroWinkler` ≥ 0.85|
|**Strategy 3 — Tolerant Match** (amount ± tolerance, date ± days)|`B/patterns/strategy/TolerantMatchStrategy.execute(ctx)`|
|**Strategy 4 — Partial Payment Match** (subset-sum)|`B/patterns/strategy/PartialPaymentStrategy.execute(ctx)`|
|Shared context object|`B/patterns/strategy/ReconciliationContext` (invoices, payments, conn, tolerances, log callback)|
|Each match wrapped in Command (undo-able)|`B/patterns/command/MatchCommand` + `B/patterns/command/CommandHistory.executeAndStore()`|
|Persist matches|`B/dao/ReconciliationMatchDAO.save()`|
|Persist allocations (incl. partial groups)|`B/dao/PaymentAllocationDAO.save()`|
|Update invoice \& payment statuses|`Invoice.setStatus(MATCHED / PARTIALLY\\\\\\\_MATCHED)`, `Payment.setStatus(FULLY\\\\\\\_ALLOCATED / PARTIALLY\\\\\\\_ALLOCATED)`|
|Vendor outstanding balances recalculated|`B/dao/VendorDAO.recalculateOutstanding()`|
|Run record persisted|`B/dao/ReconciliationRunDAO.save()`|
|Post-run overdue warnings raised|`ReconciliationService.notifyOverdueUnmatched()` → emails `OVERDUE\\\\\\\_WARNING`|
|Trigger Email Service for matched invoices (UC-10)|`NotificationService.notify(... PAYMENT\\\\\\\_COMPLETED / PAYMENT\\\\\\\_RECEIVED, alsoEmail=true)`|
|Observer broadcast for live dashboards (UC-12)|`B/services/AlertService.refreshAll()` notifies every `AlertObserver`|
|Audit entry|`AuditEntryDAO.save("RECONCILIATION\\\\\\\_RUN")`|

**Patterns realised:** Strategy + Factory + Command + Observer + DAO

**Tables touched:** `invoices`, `payments`, `reconciliation\\\\\\\_matches`, `reconciliation\\\\\\\_runs`, `payment\\\\\\\_allocations`, `vendors`, `notifications`, `audit\\\\\\\_entries`

\---

## UC-08 · Detect \& Refund Overpayment *(Reconciliation Engine — sub-flow of UC-07)*

|Step|Code|
|-|-|
|Triggered as pre-pass of auto reconciliation|`ReconciliationService.detectAndRefundOverpayments()`|
|Compare each unmatched payment vs vendor's outstanding invoice total|`ReconciliationService.scanForOverpayments()`|
|Compute excess = paymentAmount − invoiceTotalDue|logic inside `scanForOverpayments()`|
|Create refund allocation (negative-flow)|`B/dao/PaymentAllocationDAO.save()` (`is\\\\\\\_residual = true`)|
|Update payment status to `REFUNDED` for excess portion|`Payment.markRefundIssued(excess)`|
|Raise critical alert|`AlertService.raise(AlertType.OVERPAYMENT\\\\\\\_REFUNDED, severity = CRITICAL, ...)`|
|Send `REFUND\\\\\\\_ISSUED` email to user (delegates to UC-10)|`NotificationService.notify(... REFUND\\\\\\\_ISSUED, alsoEmail=true)`|
|Audit entry|`AuditEntryDAO.save("REFUND\\\\\\\_ISSUED")`|
|Vendor balance adjusted|`VendorDAO.recalculateOutstanding()`|

**Pattern realised:** Observer (alert broadcast) + DAO

**Tables touched:** `payments`, `payment\\\\\\\_allocations`, `alerts`, `notifications`, `audit\\\\\\\_entries`, `vendors`

\---

## UC-09 · Manual Reconciliation *(Administrator)*

|Step|Code|
|-|-|
|Two-pane workspace (unreconciled invoices ↔ unmatched payments)|`X/ManualReconciliation.fxml` + `F/controllers/ManualReconciliationController`|
|Filters by vendor, date range, amount|`ManualReconciliationController.applyFilters()`|
|Top-3 candidate ranking on invoice select|`ManualReconciliationController.refreshCandidates()` → `B/utils/FuzzyMatcher.score()`|
|Real-time comparison summary|`ManualReconciliationController.updateComparisonPanel()`|
|Confirm match (Command pattern wraps it)|`ManualReconciliationController.confirmMatch()` → `ReconciliationService.persistManualMatch()` → `MatchCommand.execute()`|
|Split single payment across invoices|`ManualReconciliationController.openSplitDialog()` → `X/SplitPayment.fxml` + `F/controllers/SplitPaymentController`|
|Split apply (multi-allocation Command)|`SplitPaymentController.applySplit()` → `B/services/PaymentService.splitPayment()` → `PaymentAllocationDAO.save()` × N|
|Mark Disputed / On Hold|`ManualReconciliationController.markDisputed()` updates `invoices.hold\\\\\\\_reason`, status `ON\\\\\\\_HOLD`|
|Undo / Redo|`ManualReconciliationController.onUndo()` → `CommandHistory.undo()`; `onRedo()` → `CommandHistory.redo()`|
|Vendor outstanding balance recalc|`VendorDAO.recalculateOutstanding()`|
|User email (delegates to UC-10)|`NotificationService.notify(... PAYMENT\\\\\\\_RECEIVED / PAYMENT\\\\\\\_COMPLETED, alsoEmail=true)`|
|Audit entry per manual action|`AuditEntryDAO.save("MANUAL\\\\\\\_MATCH" / "PAYMENT\\\\\\\_SPLIT" / "INVOICE\\\\\\\_DISPUTED" / "MATCH\\\\\\\_UNDONE")`|

**Patterns realised:** Command + DAO + MVC

**Tables touched:** `reconciliation\\\\\\\_matches`, `payment\\\\\\\_allocations`, `invoices`, `payments`, `vendors`, `audit\\\\\\\_entries`

\---

## UC-10 · Notify Payment Status *(Email Service)*

|Step|Code|
|-|-|
|Notification interface|`B/models/Notification.java` (abstract)|
|Concrete subtypes|`B/models/InAppNotification.java`, `B/models/EmailNotification.java`|
|Central dispatcher|`B/services/NotificationService.notify(userId, type, payload, alsoEmail)`|
|In-app delivery|`NotificationService.persistInApp()` → `B/dao/NotificationDAO.save()`|
|Email delivery (Gmail SMTP STARTTLS, port 587)|`EmailNotification.deliver()` — Jakarta Mail|
|Notification types triggered|`PAYMENT\\\\\\\_COMPLETED` (UC-07), `PAYMENT\\\\\\\_RECEIVED` (UC-07), `REFUND\\\\\\\_ISSUED` (UC-08), `OVERDUE\\\\\\\_WARNING` (UC-07), `CONNECTION\\\\\\\_APPROVED` / `CONNECTION\\\\\\\_REJECTED` (UC-04), `QUOTE\\\\\\\_ISSUED` / `QUOTE\\\\\\\_ACCEPTED` (UC-05), `VENDOR\\\\\\\_REGISTERED` (UC-01)|
|Retry on SMTP failure|`EmailNotification.deliverWithRetry()` (3 attempts, exponential back-off)|
|User dashboard live-refresh on notification|implemented as `AlertObserver` in `F/controllers/UserDashboardController`|
|Audit per email sent|`AuditEntryDAO.save("EMAIL\\\\\\\_SENT")` (with notification type \& recipient)|

**Tables touched:** `notifications`, `audit\\\\\\\_entries`

\---

## UC-11 · Generate Financial Report *(Admin / Administrator)*

|Step|Code|
|-|-|
|Pick report type + filters|`X/Reports.fxml` + `F/controllers/ReportsController`|
|Available types in combo|`Reconciliation Summary`, `Discrepancy`, `Vendor Payment History`, `Aging Analysis`, `Audit Trail`|
|Service entry point|`B/services/ReportService.generate(type, params)`|
|Five report builders|`ReportService.reconciliationSummary()`, `discrepancyReport()`, `vendorPaymentHistory()`, `agingAnalysis()`, `auditTrail()`|
|Aging buckets (0-30 / 31-60 / 61-90 / 90+)|`ReportService.bucketAging()`|
|PDF rendering (iText 7)|`ReportsController.exportPdf()` → `B/utils/PdfRenderer.render()`|
|Excel rendering (Apache POI)|`ReportsController.exportXlsx()` → `B/utils/ExcelRenderer.render()`|
|File saved to local file system|`B/utils/FileWriter.writeReport()` (path returned)|
|Report record persisted|`B/dao/ReportDAO.save()` (file path, generated-by, generated-at, format)|
|Audit entry|`AuditEntryDAO.save("REPORT\\\\\\\_GENERATED")`|
|Optional email of report to admin|`NotificationService.sendReportReady()`|

**Tables touched:** `reports`, `notifications`, `audit\\\\\\\_entries`

\---

## UC-12 · Real-time Dashboard Refresh *(All actors)*

|Step|Code|
|-|-|
|Auto-redirect on login|`LoginController` → `SceneNavigator.navigateTo(role-appropriate-dashboard)`|
|Role-aware KPI loading|`F/controllers/DashboardHomeController.loadAdminKPIs() / loadAdministratorKPIs() / loadUserKPIs()`|
|Status donut chart (matched / unmatched / partial)|JavaFX `PieChart` populated in `DashboardHomeController.refreshCharts()`|
|Match-type breakdown bar chart|`BarChart` in same controller|
|Vendor outstanding-balance table (top 10)|`DashboardHomeController.loadTopOutstandingVendors()` → `VendorDAO.findTopOutstanding(10)`|
|Aging analysis bar chart|`DashboardHomeController.loadAgingChart()`|
|Recent activity feed (last 10 events)|`B/dao/AuditEntryDAO.findRecent(10)`|
|Date-range filter|`DashboardHomeController.applyDateFilter()` re-queries with bounds|
|Drill-down navigation|row-click → `SceneNavigator.loadIntoShell(MANUAL\\\\\\\_RECON / REPORTS / ALERTS)` with pre-applied filter|
|**Live refresh via Observer pattern**|controller implements `B/patterns/observer/AlertObserver`, registered with `AlertService.getInstance().addObserver(this)`|
|Real-time alert badge update|`AlertBadgeObserver.onAlert()` updates count on UI|
|User dashboard mirror (customer-side KPIs, payment status)|`F/controllers/UserDashboardController` — also implements `AlertObserver`|
|Vendor dashboard mirror (admin-side totals, outstanding)|`F/controllers/AdministratorDashboardController` — also implements `AlertObserver`|

**Patterns realised:** Observer + MVC + Singleton (`AlertService`)

**Tables touched (read-only):** `invoices`, `payments`, `reconciliation\\\\\\\_matches`, `vendors`, `audit\\\\\\\_entries`, `alerts`

\---

# Domain Model → Tables → Java Classes

|Domain entity|DB table|Java model|
|-|-|-|
|User (abstract)|`users`|`User` (abstract) + `AdminUser`, `AdministratorUser`, `RegularUser`|
|Vendor|`vendors`|`Vendor`|
|Session|`sessions`|`Session`|
|AuditEntry|`audit\\\\\\\_entries`|`AuditEntry`|
|Invoice|`invoices`|`Invoice`|
|Payment|`payments`|`Payment`|
|ImportSession|`import\\\\\\\_sessions`|`ImportSession`|
|ReconciliationRun|`reconciliation\\\\\\\_runs`|`ReconciliationRun`|
|ReconciliationMatch|`reconciliation\\\\\\\_matches`|`ReconciliationMatch`|
|PaymentAllocation|`payment\\\\\\\_allocations`|`PaymentAllocation`|
|Alert|`alerts`|`Alert`|
|Notification (abstract)|`notifications`|`Notification` (abstract) + `InAppNotification`, `EmailNotification`|
|ConnectionRequest|`connection\\\\\\\_requests`|`ConnectionRequest`|
|UserConnection|`user\\\\\\\_connections`|`UserConnection`|
|ServiceRequest|`service\\\\\\\_requests`|`ServiceRequest`|
|Report|`reports`|`Report`|

**16 entities → 16 tables → 16 DAO classes. One-to-one consistency.**

\---

# UC ↔ Pattern Coverage

|Use Case|Patterns exercised|
|-|-|
|UC-01 Register Vendor Account|DAO, MVC, Singleton (`HashGenerator` util)|
|UC-02 Register Customer Account|DAO, MVC, Singleton|
|UC-03 Submit Connection Request|DAO, MVC, Observer (alert raised)|
|UC-04 Approve/Reject Connection|DAO, MVC, Observer|
|UC-05 Request Service \& Quote|DAO, MVC|
|UC-06 Process Payment|DAO, MVC, Observer|
|UC-07 Run Auto Reconciliation|**Strategy, Factory, Command, Observer, DAO, MVC, Singleton**|
|UC-08 Detect \& Refund Overpayment|Observer, DAO|
|UC-09 Manual Reconciliation|**Command (undo/redo), DAO, MVC**|
|UC-10 Notify Payment Status|Observer, DAO, Inheritance polymorphism (`Notification` hierarchy)|
|UC-11 Generate Financial Report|DAO, MVC, Strategy (renderer choice PDF/Excel)|
|UC-12 Real-time Dashboard Refresh|**Observer, Singleton, MVC**|

\---

# Pattern → Files

|Pattern|Files|
|-|-|
|**Strategy**|`B/patterns/strategy/MatchingStrategy.java` (interface) + `ExactMatchStrategy`, `VendorReferenceStrategy`, `TolerantMatchStrategy`, `PartialPaymentStrategy` + `ReconciliationContext`|
|**Factory**|`B/patterns/factory/StrategyFactory.java` (Singleton) — produces strategies in canonical order|
|**Command**|`B/patterns/command/Command.java` (interface) + `MatchCommand.java` + `SplitPaymentCommand.java` + `CommandHistory.java` (Singleton invoker)|
|**Observer**|`B/patterns/observer/AlertObserver.java` (interface) + `B/services/AlertService` (Subject, with `addObserver` / `removeObserver` / `refreshAll`) — UI controllers implement `AlertObserver`|
|**DAO**|16 files in `B/dao/` (one per entity)|
|**MVC**|`X/\\\\\\\*.fxml` (V) + `F/controllers/\\\\\\\*.java` (C) + `B/models/\\\\\\\*.java` \& `B/services/\\\\\\\*.java` (M)|
|**Singleton**|`DatabaseConnection`, `SessionManager`, `AlertService`, `StrategyFactory`, `CommandHistory`, `SceneNavigator`|
|**Inheritance polymorphism**|`User` → `AdminUser` / `AdministratorUser` / `RegularUser`; `Notification` → `InAppNotification` / `EmailNotification`|

\---

# Cross-cutting concerns

|Concern|Where handled|
|-|-|
|**Authentication**|`AuthService.loginAdmin / loginAdministrator / loginUser` — touched by UC-01, UC-02, UC-04, UC-05, UC-06, UC-07, UC-09, UC-11, UC-12 (every UC except UC-03 which is post-login and UC-08/UC-10 which are internal)|
|**Authorization**|`SessionManager.isAdmin() / isAdministrator() / isUser()` — checked at every controller's `initialize()`|
|**Audit logging**|`AuditEntryDAO.save(...)` — invoked from every service-layer method|
|**Email delivery**|`EmailNotification.deliver()` — Gmail SMTP STARTTLS, port 587|
|**Database access**|`DatabaseConnection.getInstance()` (Singleton) — JDBC, port 1433 (SQL Server 2019+)|
|**Live UI refresh**|`AlertService.refreshAll()` notifies all registered `AlertObserver` controllers (UC-12)|

\---

*Document version: 2.0 — aligned with the new 12-UC use-case diagram (UC-01 Register Vendor, UC-02 Register Customer, UC-03 Submit Connection, UC-04 Approve/Reject Connection, UC-05 Request Service \& Quote, UC-06 Process Payment, UC-07 Run Auto Reconciliation, UC-08 Detect \& Refund Overpayment, UC-09 Manual Reconciliation, UC-10 Notify Payment Status, UC-11 Generate Financial Report, UC-12 Real-time Dashboard Refresh).*



