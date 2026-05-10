package com.paytrace.ui.controllers;

import com.paytrace.dao.ServiceDAOImpl;
import com.paytrace.dao.ServiceQuoteDAOImpl;
import com.paytrace.dao.UserDAO;
import com.paytrace.models.Notification;
import com.paytrace.models.Service;
import com.paytrace.models.ServiceQuote;
import com.paytrace.models.User;
import com.paytrace.services.NotificationService;
import com.paytrace.ui.utils.SessionManager;
import com.paytrace.ui.utils.ToastNotification;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ServiceRequestsController {

    @FXML private Label pendingCountLabel;
    @FXML private Label quotedCountLabel;
    @FXML private Label acceptedCountLabel;
    @FXML private Label rejectedCountLabel;
    @FXML private ComboBox<String> filterBox;
    @FXML private TableView<Service>           requestsTable;
    @FXML private TableColumn<Service, String> userCol;
    @FXML private TableColumn<Service, String> serviceCol;
    @FXML private TableColumn<Service, String> descCol;
    @FXML private TableColumn<Service, String> statusCol;
    @FXML private TableColumn<Service, String> dateCol;
    @FXML private Label statusLabel;

    private final ServiceDAOImpl      serviceDAO = new ServiceDAOImpl();
    private final ServiceQuoteDAOImpl quoteDAO   = new ServiceQuoteDAOImpl();
    private final UserDAO             userDAO    = new UserDAO();
    private final ObservableList<Service> rows   = FXCollections.observableArrayList();
    private final Map<String, User>    userCache = new HashMap<>();

    @FXML
    public void initialize() {
        filterBox.getItems().addAll("Pending", "Quoted", "Accepted", "Rejected", "All");
        filterBox.setValue("Pending");
        filterBox.setOnAction(e -> loadRequests());
        configureTable();
        loadRequests();
    }

    private void configureTable() {
        userCol.setCellValueFactory(d -> new SimpleStringProperty(resolveUserLabel(d.getValue().getUserId())));
        serviceCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getServiceName() == null ? "—" : d.getValue().getServiceName()));
        descCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getServiceDescription() == null ? "" : d.getValue().getServiceDescription()));
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus() == null ? "—" : d.getValue().getStatus().name()));
        dateCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRequestedAt() == null ? "—" : d.getValue().getRequestedAt().toString()));
        requestsTable.setItems(rows);
    }

    private String resolveUserLabel(String userId) {
        if (userId == null) return "—";
        if (userCache.containsKey(userId)) {
            User u = userCache.get(userId);
            return u.getFullName() + " (" + u.getEmail() + ")";
        }
        try {
            Optional<User> u = userDAO.findById(userId);
            if (u.isPresent()) { userCache.put(userId, u.get()); return u.get().getFullName() + " (" + u.get().getEmail() + ")"; }
        } catch (Exception ignored) {}
        return userId;
    }

    @FXML
    private void loadRequests() {
        try {
            String vendorId = SessionManager.getInstance().getContextId();
            if (vendorId == null) { showError("No vendor context."); return; }

            String choice = filterBox.getValue() == null ? "Pending" : filterBox.getValue();
            List<Service> list;
            switch (choice) {
                case "Pending":  list = serviceDAO.findByVendorAndStatus(vendorId, Service.Status.PENDING); break;
                case "Quoted":   list = serviceDAO.findByVendorAndStatus(vendorId, Service.Status.QUOTED); break;
                case "Accepted": list = serviceDAO.findByVendorAndStatus(vendorId, Service.Status.ACCEPTED); break;
                case "Rejected": list = serviceDAO.findByVendorAndStatus(vendorId, Service.Status.REJECTED); break;
                default:         list = serviceDAO.findByVendor(vendorId);
            }
            rows.setAll(list);
            updateKPIs(vendorId);
            statusLabel.setText(list.size() + " request(s) shown.");
            statusLabel.setStyle(null);
        } catch (Exception e) { showError("Load failed: " + e.getMessage()); }
    }

    private void updateKPIs(String vendorId) {
        try {
            pendingCountLabel.setText(String.valueOf(serviceDAO.findByVendorAndStatus(vendorId, Service.Status.PENDING).size()));
            quotedCountLabel.setText(String.valueOf(serviceDAO.findByVendorAndStatus(vendorId, Service.Status.QUOTED).size()));
            acceptedCountLabel.setText(String.valueOf(serviceDAO.findByVendorAndStatus(vendorId, Service.Status.ACCEPTED).size()));
            rejectedCountLabel.setText(String.valueOf(serviceDAO.findByVendorAndStatus(vendorId, Service.Status.REJECTED).size()));
        } catch (Exception e) { System.err.println("KPI error: " + e.getMessage()); }
    }

    @FXML
    private void openQuoteDialog() {
        Service sel = requestsTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Select a service request first."); return; }
        if (sel.getStatus() != Service.Status.PENDING) { showError("Only PENDING requests can be quoted."); return; }

        javafx.stage.Stage dlg = new javafx.stage.Stage();
        dlg.initModality(javafx.stage.Modality.APPLICATION_MODAL);
        dlg.setTitle("Send Quote — " + sel.getServiceName());

        VBox root = new VBox(12);
        root.setStyle("-fx-background-color: white;");
        root.setPadding(new javafx.geometry.Insets(20));
        root.setPrefWidth(420);

        Label header = new Label("Quote for: " + sel.getServiceName());
        header.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        Label userLine = new Label("From user: " + resolveUserLabel(sel.getUserId()));
        userLine.setStyle("-fx-text-fill: #64748b;");
        Label descBox = new Label("Description:\n" + (sel.getServiceDescription() == null ? "—" : sel.getServiceDescription()));
        descBox.setWrapText(true);
        descBox.setStyle("-fx-text-fill: #334155; -fx-padding: 8; -fx-background-color: #f1f5f9; -fx-background-radius: 6;");
        Label amtLbl = new Label("Quoted Amount (PKR):");
        TextField amtField = new TextField();
        amtField.setPromptText("e.g. 5000.00");
        Label notesLbl = new Label("Notes for user (optional):");
        TextArea notesField = new TextArea();
        notesField.setPromptText("Conditions, deliverables, deadlines...");
        notesField.setPrefRowCount(3);
        notesField.setWrapText(true);
        Label dlgStatus = new Label();
        dlgStatus.setWrapText(true);
        Button send = new Button("📤 Send Quote");
        send.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20;");
        Button cancel = new Button("Cancel");
        HBox btns = new HBox(8, send, cancel);
        cancel.setOnAction(e -> dlg.close());

        send.setOnAction(e -> {
            BigDecimal amt;
            try { amt = new BigDecimal(amtField.getText().trim()); if (amt.compareTo(BigDecimal.ZERO) <= 0) throw new NumberFormatException(); }
            catch (Exception ex) { dlgStatus.setText("Amount must be a positive number."); dlgStatus.setStyle("-fx-text-fill: #dc2626;"); return; }
            try {
                String adminId = SessionManager.getInstance().getCurrentUserId();
                ServiceQuote q = new ServiceQuote();
                q.setServiceId(sel.getServiceId());
                q.setQuotedAmount(amt);
                q.setQuoteNotes(notesField.getText());
                q.setQuotedBy(adminId);
                q.setStatus(ServiceQuote.Status.PENDING);
                quoteDAO.save(q);
                serviceDAO.updateStatus(sel.getServiceId(), Service.Status.QUOTED);
                String contextName = SessionManager.getInstance().getContextName();
                NotificationService.notify(sel.getUserId(), Notification.Type.QUOTE_RECEIVED,
                        "Quote received from " + (contextName != null ? contextName : "vendor"),
                        (contextName != null ? contextName : "Vendor") + " quoted PKR " + amt.toPlainString() + " for \"" + sel.getServiceName() + "\". Open My Quotes to accept.",
                        "ServiceQuote", null, true);
                dlg.close();
                statusLabel.setText("✓ Quote sent and user notified.");
                statusLabel.setStyle("-fx-text-fill: #16a34a;");
                ToastNotification.show(requestsTable.getScene().getWindow(), "✓ Quote sent", ToastNotification.ToastType.SUCCESS);
                loadRequests();
            } catch (Exception ex) { dlgStatus.setText("Failed: " + ex.getMessage()); dlgStatus.setStyle("-fx-text-fill: #dc2626;"); }
        });

        root.getChildren().addAll(header, userLine, descBox, amtLbl, amtField, notesLbl, notesField, dlgStatus, btns);
        dlg.setScene(new javafx.scene.Scene(root));
        dlg.showAndWait();
    }

    @FXML
    private void rejectSelected() {
        Service sel = requestsTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showError("Select a request first."); return; }
        if (sel.getStatus() != Service.Status.PENDING) { showError("Only PENDING requests can be rejected."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Reject Request");
        confirm.setContentText("Reject \"" + sel.getServiceName() + "\"? The user will be notified.");
        Optional<ButtonType> r = confirm.showAndWait();
        if (r.isEmpty() || r.get() != ButtonType.OK) return;

        try {
            serviceDAO.updateStatus(sel.getServiceId(), Service.Status.REJECTED);
            String contextName = SessionManager.getInstance().getContextName();
            NotificationService.notify(sel.getUserId(), Notification.Type.QUOTE_REJECTED,
                    "Service request rejected",
                    "Your request \"" + sel.getServiceName() + "\" was rejected by " + (contextName != null ? contextName : "the vendor") + ".",
                    "Service", null, true);
            statusLabel.setText("Request rejected. User notified.");
            statusLabel.setStyle("-fx-text-fill: #d97706;");
            ToastNotification.show(requestsTable.getScene().getWindow(), "Request rejected", ToastNotification.ToastType.WARNING);
            loadRequests();
        } catch (Exception e) { showError("Reject failed: " + e.getMessage()); }
    }

    private void showError(String msg) { statusLabel.setText(msg); statusLabel.setStyle("-fx-text-fill: #dc2626;"); }
}