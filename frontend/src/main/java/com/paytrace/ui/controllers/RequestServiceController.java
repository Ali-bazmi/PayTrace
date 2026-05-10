package com.paytrace.ui.controllers;

import com.paytrace.dao.ServiceDAOImpl;
import com.paytrace.dao.VendorDAO;
import com.paytrace.models.Notification;
import com.paytrace.models.Service;
import com.paytrace.models.Vendor;
import com.paytrace.services.NotificationService;
import com.paytrace.ui.utils.SessionManager;
import com.paytrace.ui.utils.ToastNotification;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.List;
import java.util.Optional;

public class RequestServiceController {

    @FXML private TextField serviceNameField;
    @FXML private TextArea  descriptionField;
    @FXML private Label     statusLabel;

    @FXML private TableView<Service>           pastTable;
    @FXML private TableColumn<Service, String> pastNameCol;
    @FXML private TableColumn<Service, String> pastDescCol;
    @FXML private TableColumn<Service, String> pastStatusCol;
    @FXML private TableColumn<Service, String> pastDateCol;

    private final ServiceDAOImpl serviceDAO = new ServiceDAOImpl();
    private final VendorDAO      vendorDAO  = new VendorDAO();

    private final ObservableList<Service> pastRows = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        configureTable();
        loadPastRequests();
    }

    private void configureTable() {
        pastNameCol.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getServiceName() == null ? "—" : d.getValue().getServiceName()));
        pastDescCol.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getServiceDescription() == null ? "" : d.getValue().getServiceDescription()));
        pastStatusCol.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getStatus() == null ? "—" : d.getValue().getStatus().name()));
        pastDateCol.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getRequestedAt() == null ? "—" : d.getValue().getRequestedAt().toString()));
        pastTable.setItems(pastRows);
    }

    @FXML
    private void loadPastRequests() {
        try {
            SessionManager sm = SessionManager.getInstance();
            String userId   = sm.getCurrentUserId();
            String vendorId = sm.getContextId();
            if (userId == null || vendorId == null) { statusLabel.setText("No session context."); return; }
            List<Service> all = serviceDAO.findByUser(userId);
            pastRows.setAll(all.stream().filter(s -> vendorId.equals(s.getVendorId())).toList());
        } catch (Exception e) {
            showError("Could not load past requests: " + e.getMessage());
        }
    }

    @FXML
    private void clearForm() {
        serviceNameField.clear();
        descriptionField.clear();
        statusLabel.setText("");
    }

    @FXML
    private void submitRequest() {
        statusLabel.setText("");
        statusLabel.setStyle(null);

        String name = serviceNameField.getText() == null ? "" : serviceNameField.getText().trim();
        String desc = descriptionField.getText() == null ? "" : descriptionField.getText().trim();

        if (name.isEmpty()) { showError("Service name is required."); return; }
        if (desc.isEmpty()) { showError("Description is required."); return; }

        SessionManager sm = SessionManager.getInstance();
        String userId   = sm.getCurrentUserId();
        String vendorId = sm.getContextId();
        if (userId == null || vendorId == null) { showError("No session context. Please re-login."); return; }

        try {
            Service s = new Service();
            s.setUserId(userId);
            s.setVendorId(vendorId);
            s.setServiceName(name);
            s.setServiceDescription(desc);
            s.setStatus(Service.Status.PENDING);
            serviceDAO.save(s);

            Optional<Vendor> v = vendorDAO.findById(vendorId);
            if (v.isPresent() && v.get().getAdministratorId() != null) {
                NotificationService.notify(
                        v.get().getAdministratorId(),
                        Notification.Type.SERVICE_REQUESTED,
                        "New service request",
                        "User has requested: \"" + name + "\". Open Service Requests to review.",
                        "Service", null, true
                );
            }

            statusLabel.setText("✓ Request submitted. Awaiting approval.");
            statusLabel.setStyle("-fx-text-fill: #16a34a;");
            ToastNotification.show(serviceNameField.getScene().getWindow(),
                    "✓ Service request submitted", ToastNotification.ToastType.SUCCESS);
            clearForm();
            loadPastRequests();
        } catch (Exception e) {
            showError("Failed to submit: " + e.getMessage());
        }
    }

    private void showError(String msg) {
        statusLabel.setText(msg);
        statusLabel.setStyle("-fx-text-fill: #dc2626;");
    }
}