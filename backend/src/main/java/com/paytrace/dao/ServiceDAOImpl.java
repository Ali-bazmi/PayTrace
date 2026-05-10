package com.paytrace.dao;

import com.paytrace.config.DatabaseConnection;
import com.paytrace.models.Service;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ServiceDAOImpl implements ServiceDAO {

    private Connection getConn() throws SQLException {
        try { return DatabaseConnection.getInstance().getConnection(); }
        catch (Exception e) { throw new SQLException(e.getMessage(), e); }
    }
    private void releaseConn(Connection c) {
        if (c != null) try { DatabaseConnection.getInstance().releaseConnection(c); }
        catch (Exception ignored) {}
    }

    @Override
    public void save(Service s) throws SQLException {
        String sql = "INSERT INTO services (service_id, user_id, vendor_id, " +
                "service_name, service_description, status) " +
                "VALUES (NEWID(),?,?,?,?,?)";
        Connection c = getConn();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.getUserId());
            ps.setString(2, s.getVendorId());
            ps.setString(3, s.getServiceName());
            ps.setString(4, s.getServiceDescription());
            ps.setString(5, s.getStatus() != null
                    ? s.getStatus().name() : Service.Status.PENDING.name());
            ps.executeUpdate();
        } finally { releaseConn(c); }
    }

    @Override
    public Optional<Service> findById(String serviceId) throws SQLException {
        return one("SELECT * FROM services WHERE service_id = ?", serviceId);
    }

    @Override
    public List<Service> findByUser(String userId) throws SQLException {
        return many("SELECT * FROM services WHERE user_id = ? ORDER BY requested_at DESC", userId);
    }

    @Override
    public List<Service> findByVendor(String vendorId) throws SQLException {
        return many("SELECT * FROM services WHERE vendor_id = ? ORDER BY requested_at DESC", vendorId);
    }

    @Override
    public List<Service> findByVendorAndStatus(String vendorId, Service.Status status) throws SQLException {
        String sql = "SELECT * FROM services WHERE vendor_id = ? AND status = ? ORDER BY requested_at DESC";
        List<Service> list = new ArrayList<>();
        Connection c = getConn();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, vendorId);
            ps.setString(2, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } finally { releaseConn(c); }
        return list;
    }

    @Override
    public void updateStatus(String serviceId, Service.Status status) throws SQLException {
        String sql = "UPDATE services SET status = ?, decided_at = GETDATE() WHERE service_id = ?";
        Connection c = getConn();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, serviceId);
            ps.executeUpdate();
        } finally { releaseConn(c); }
    }

    private Optional<Service> one(String sql, String param) throws SQLException {
        Connection c = getConn();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } finally { releaseConn(c); }
        return Optional.empty();
    }

    private List<Service> many(String sql, String param) throws SQLException {
        List<Service> list = new ArrayList<>();
        Connection c = getConn();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } finally { releaseConn(c); }
        return list;
    }

    private Service map(ResultSet rs) throws SQLException {
        Service s = new Service();
        s.setServiceId(rs.getString("service_id"));
        s.setUserId(rs.getString("user_id"));
        s.setVendorId(rs.getString("vendor_id"));
        s.setServiceName(rs.getString("service_name"));
        s.setServiceDescription(rs.getString("service_description"));
        s.setStatus(Service.Status.valueOf(rs.getString("status")));
        Timestamp t1 = rs.getTimestamp("requested_at");
        if (t1 != null) s.setRequestedAt(t1.toLocalDateTime());
        Timestamp t2 = rs.getTimestamp("decided_at");
        if (t2 != null) s.setDecidedAt(t2.toLocalDateTime());
        return s;
    }
}