package com.paytrace.ui.controllers;

import com.paytrace.dao.InvoiceDAO;
import com.paytrace.dao.ServiceDAOImpl;
import com.paytrace.dao.ServiceQuoteDAOImpl;
import com.paytrace.dao.UserDAO;
import com.paytrace.dao.VendorDAO;
import com.paytrace.models.Invoice;
import com.paytrace.models.Notification;
import com.paytrace.models.Service;
import com.paytrace.models.ServiceQuote;
import com.paytrace.models.User;
import com.paytrace.models.Vendor;
import com.paytrace.models.enums.InvoiceStatus;
import com.paytrace.services.NotificationService;
import com.paytrace.ui.utils.SessionManager;
import com.paytrace.ui.utils.ToastNotification;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Controller for MyQuotes.fxml
 *
 * Loaded when a regular user clicks "My Quotes" in the sidebar.
 * Shows all price quotes the user has received from vendors.
 *
 * ACCEPT  → creates a PENDING invoice on the vendor side (status = APPROVED so it
 *            appears in My Invoices ready for payment), updates the quote status to
 *            ACCEPTED, the service status to INVOICED, and notifies the vendor admin.
 *
 * REJECT  → marks the quote REJECTED and notifies the vendor admin.
 */
public class MyQuotesController {

    // ── FXML bindings (must match MyQuotes.fxml exactly) ──────────────────────
    @FXML private Label    pendingCountLabel;
    @FXML private Label    acceptedCountLabel;
    @FXML private Label    rejectedCountLabel;

    @FXML private ComboBox<String>          filterBox;
    @FXML private TableView<QuoteRow>       quotesTable;
    @FXML private TableColumn<QuoteRow, String> serviceCol;
    @FXML private TableColumn<QuoteRow, String> amountCol;
    @FXML private TableColumn<QuoteRow, String> notesCol;
    @FXML private TableColumn<QuoteRow, String> statusCol;
    @FXML private TableColumn<QuoteRow, String> dateCol;
    @FXML private Label    statusLabel;

    // ── DAOs ──────────────────────────────────────────────────────────────────
    private final ServiceQuoteDAOImpl quoteDAO   = new ServiceQuoteDAOImpl();
    private final ServiceDAOImpl      serviceDAO = new ServiceDAOImpl();
    private final InvoiceDAO          invoiceDAO = new InvoiceDAO();
    private final VendorDAO           vendorDAO  = new VendorDAO();
    private final UserDAO             userDAO    = new UserDAO();

    private final ObservableList<QuoteRow> rows = FXCollections.observableArrayList();

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @FXML
    public void initialize() {
        filterBox.getItems().addAll("Pending", "Accepted", "Rejected", "All");
        filterBox.setValue("Pending");
        filterBox.setOnAction(e -> loadQuotes());

        configureTable();
        loadQuotes();
    }

    private void configureTable() {
        serviceCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().serviceName));
        amountCol .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().amount));
        notesCol  .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().notes));
        statusCol .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().status));
        dateCol   .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().date));
        quotesTable.setItems(rows);
    }

    // ── Data loading ──────────────────────────────────────────────────────────

    @FXML
    private void loadQuotes() {
        try {
            String userId = SessionManager.getInstance().getCurrentUserId();
            if (userId == null) { showError("No session. Please re-login."); return; }

            List<ServiceQuote> all = quoteDAO.findByUser(userId);
            String filter = filterBox.getValue() == null ? "Pending" : filterBox.getValue();

            int pending = 0, accepted = 0, rejected = 0;
            List<QuoteRow> built = new ArrayList<>();

            for (ServiceQuote q : all) {
                String status = q.getStatus() == null ? "PENDING" : q.getStatus().name();
                if ("PENDING".equals(status))  pending++;
                if ("ACCEPTED".equals(status)) accepted++;
                if ("REJECTED".equals(status)) rejected++;

                boolean show = "All".equals(filter)
                        || ("Pending".equals(filter)  && "PENDING".equals(status))
                        || ("Accepted".equals(filter) && "ACCEPTED".equals(status))
                        || ("Rejected".equals(filter) && "REJECTED".equals(status));
                if (!show) continue;

                Optional<Service> sOpt = serviceDAO.findById(q.getServiceId());
                Service s = sOpt.orElse(null);

                QuoteRow row = new QuoteRow();
                row.quoteId     = q.getQuoteId();
                row.serviceId   = q.getServiceId();
                row.serviceName = s != null ? s.getServiceName() : "(unknown)";
                row.vendorId    = s != null ? s.getVendorId()    : null;
                row.amount      = q.getQuotedAmount() == null
                        ? "—" : "PKR " + q.getQuotedAmount().toPlainString();
                row.notes       = q.getQuoteNotes()  == null ? "" : q.getQuoteNotes();
                row.status      = status;
                row.date        = q.getQuotedAt()    == null ? "—" : q.getQuotedAt().toString();
                row.rawAmount   = q.getQuotedAmount();
                built.add(row);
            }

            rows.setAll(built);
            pendingCountLabel .setText(String.valueOf(pending));
            acceptedCountLabel.setText(String.valueOf(accepted));
            rejectedCountLabel.setText(String.valueOf(rejected));
            statusLabel.setText(rows.size() + " quote(s) shown.");
            statusLabel.setStyle(null);

        } catch (Exception e) {
            showError("Load failed: " + e.getMessage());
        }
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    /**
     * Accept the selected quote.
     * Creates an APPROVED invoice in My Invoices (ready for payment),
     * updates quote → ACCEPTED, service → INVOICED, notifies vendor admin.
     */
    @FXML
    private void acceptSelected() {
        QuoteRow row = quotesTable.getSelectionModel().getSelectedItem();
        if (row == null)              { showError("Select a quote first.");              return; }
        if (!"PENDING".equals(row.status)) { showError("Only pending quotes can be accepted."); return; }

        try {
            // ── Load full objects ──────────────────────────────────────────────
            Optional<ServiceQuote> qOpt = quoteDAO.findById(row.quoteId);
            if (qOpt.isEmpty())    { showError("Quote not found.");         return; }
            ServiceQuote q = qOpt.get();

            Optional<Service> sOpt = serviceDAO.findById(q.getServiceId());
            if (sOpt.isEmpty())    { showError("Linked service missing.");  return; }
            Service s = sOpt.get();

            Optional<Vendor> vOpt = vendorDAO.findById(s.getVendorId());
            if (vOpt.isEmpty())    { showError("Vendor not found.");        return; }
            Vendor vendor = vOpt.get();

            String userId   = SessionManager.getInstance().getCurrentUserId();
            Optional<User> uOpt = userDAO.findById(userId);
            String userName = uOpt.map(User::getFullName).orElse("User");

            BigDecimal amount = q.getQuotedAmount();

            // ── Confirm dialog ─────────────────────────────────────────────────
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Accept Quote");
            confirm.setHeaderText("Accept quote for PKR " + amount.toPlainString() + "?");
            confirm.setContentText(
                    "An invoice will be created and will appear in My Invoices.\n"
                            + "Pay to: " + (vendor.getAccountNumber() != null ? vendor.getAccountNumber() : "(no account on file)")
            );
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) return;

            // ── Create invoice ─────────────────────────────────────────────────
            String invoiceNumber = "INV-" + LocalDate.now().getYear()
                    + "-" + String.format("%05d", System.currentTimeMillis() % 100000);

            Invoice inv = new Invoice();
            inv.setInvoiceNumber(invoiceNumber);
            inv.setOwnerType("VENDOR");
            inv.setOwnerId(vendor.getVendorId());
            inv.setUserId(userId);
            inv.setCounterparty(userName);
            inv.setDescription(
                    s.getServiceName()
                            + (q.getQuoteNotes() != null && !q.getQuoteNotes().isBlank()
                            ? " — " + q.getQuoteNotes() : "")
            );
            inv.setAmountDue(amount);
            inv.setRemainingBalance(amount);
            inv.setStatus(InvoiceStatus.APPROVED);          // immediately payable
            inv.setDueDate(LocalDate.now().plusDays(30));
            invoiceDAO.save(inv);

            // Retrieve saved invoice id so we can link it to the quote
            String savedInvoiceId = null;
            for (Invoice match : invoiceDAO.findByOwnerAndUser(vendor.getVendorId(), userId)) {
                if (invoiceNumber.equals(match.getInvoiceNumber())) {
                    savedInvoiceId = match.getInvoiceId();
                    break;
                }
            }

            // ── Update quote & service statuses ───────────────────────────────
            quoteDAO.updateStatus(q.getQuoteId(), ServiceQuote.Status.ACCEPTED);
            if (savedInvoiceId != null) quoteDAO.linkInvoice(q.getQuoteId(), savedInvoiceId);
            serviceDAO.updateStatus(s.getServiceId(), Service.Status.INVOICED);

            // ── Notify vendor administrator ────────────────────────────────────
            if (vendor.getAdministratorId() != null) {
                NotificationService.notify(
                        vendor.getAdministratorId(),
                        Notification.Type.QUOTE_ACCEPTED,
                        "Quote accepted — invoice " + invoiceNumber,
                        userName + " accepted your quote of PKR " + amount.toPlainString()
                                + " for \"" + s.getServiceName() + "\".",
                        "Invoice", savedInvoiceId, true
                );
            }

            statusLabel.setText("✓ Quote accepted. Invoice " + invoiceNumber
                    + " created — check My Invoices to pay.");
            statusLabel.setStyle("-fx-text-fill: #16a34a;");
            ToastNotification.show(
                    quotesTable.getScene().getWindow(),
                    "✓ Invoice " + invoiceNumber + " created",
                    ToastNotification.ToastType.SUCCESS
            );
            loadQuotes();

        } catch (Exception e) {
            showError("Accept failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Reject the selected quote.
     * Marks quote → REJECTED and notifies the vendor admin.
     */
    @FXML
    private void rejectSelected() {
        QuoteRow row = quotesTable.getSelectionModel().getSelectedItem();
        if (row == null)                    { showError("Select a quote first.");               return; }
        if (!"PENDING".equals(row.status))  { showError("Only pending quotes can be rejected."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Reject Quote");
        confirm.setContentText("Reject this quote? The vendor will be notified.");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) return;

        try {
            quoteDAO.updateStatus(row.quoteId, ServiceQuote.Status.REJECTED);

            // Notify vendor admin
            Optional<ServiceQuote> qOpt = quoteDAO.findById(row.quoteId);
            if (qOpt.isPresent()) {
                Optional<Service> sOpt = serviceDAO.findById(qOpt.get().getServiceId());
                if (sOpt.isPresent()) {
                    Optional<Vendor> vOpt = vendorDAO.findById(sOpt.get().getVendorId());
                    if (vOpt.isPresent() && vOpt.get().getAdministratorId() != null) {
                        NotificationService.notify(
                                vOpt.get().getAdministratorId(),
                                Notification.Type.QUOTE_REJECTED,
                                "Quote rejected",
                                "Your quote for \"" + sOpt.get().getServiceName()
                                        + "\" was rejected by the user.",
                                "ServiceQuote", row.quoteId, true
                        );
                    }
                }
            }

            statusLabel.setText("Quote rejected. Vendor has been notified.");
            statusLabel.setStyle("-fx-text-fill: #d97706;");
            ToastNotification.show(
                    quotesTable.getScene().getWindow(),
                    "Quote rejected.",
                    ToastNotification.ToastType.WARNING
            );
            loadQuotes();

        } catch (Exception e) {
            showError("Reject failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void showError(String msg) {
        statusLabel.setText(msg);
        statusLabel.setStyle("-fx-text-fill: #dc2626;");
    }

    // ── Row model for the TableView ───────────────────────────────────────────

    /** Flat row object bound to the TableView columns. */
    public static class QuoteRow {
        public String     quoteId;
        public String     serviceId;
        public String     vendorId;
        public String     serviceName;
        public String     amount;
        public String     notes;
        public String     status;
        public String     date;
        public BigDecimal rawAmount;   // kept for invoice creation, not displayed
    }
}