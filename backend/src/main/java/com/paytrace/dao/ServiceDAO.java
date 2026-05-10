package com.paytrace.dao;

import com.paytrace.models.Service;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface ServiceDAO {
    void save(Service service) throws SQLException;
    Optional<Service> findById(String serviceId) throws SQLException;
    List<Service> findByUser(String userId) throws SQLException;
    List<Service> findByVendor(String vendorId) throws SQLException;
    List<Service> findByVendorAndStatus(String vendorId, Service.Status status) throws SQLException;
    void updateStatus(String serviceId, Service.Status status) throws SQLException;
}