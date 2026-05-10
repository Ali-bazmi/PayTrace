package com.paytrace.dao;

import com.paytrace.config.DatabaseConnection;
import com.paytrace.models.ServiceQuote;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ServiceQuoteDAOImpl implements ServiceQuoteDAO {

    private Connection getConn() throws SQLException {
        try { return DatabaseConnection.getInstance().getConnection(); }
        catch (Exception e) { throw new SQLException(e.getMessage(), e); }
    }
    private void releaseConn(Connection c) {
        if (c != null) try { DatabaseConnection.getInstance().releaseConnection(c); }
        catch (Exception ignored) {}
    }

    @Override
    public void save(ServiceQuote q) throws SQLException {
        String sql = "INSERT INTO service_quotes (quote_id, service_id, quoted_amount, " +
                "quote_notes, quoted_by, status) VALUES (NEWID(),?,?,?,?,?)";
        Connection c = getConn();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, q.getServiceId());
            ps.setBigDecimal(2, q.getQuotedAmount());
            ps.setString(3, q.getQuoteNotes());
            ps.setString(4, q.getQuotedBy());
            ps.setString(5, q.getStatus() != null
                    ? q.getStatus().name() : ServiceQuote.Status.PENDING.name());
            ps.executeUpdate();
        } finally { releaseConn(c); }
    }

    @Override
    public Optional<ServiceQuote> findById(String quoteId) throws SQLException {
        return one("SELECT * FROM service_quotes WHERE quote_id = ?", quoteId);
    }

    @Override
    public Optional<ServiceQuote> findByService(String serviceId) throws SQLException {
        return one("SELECT TOP 1 * FROM service_quotes WHERE service_id = ? ORDER BY quoted_at DESC", serviceId);
    }

    @Override
    public List<ServiceQuote> findByUser(String userId) throws SQLException {
        String sql = "SELECT q.* FROM service_quotes q " +
                "JOIN services s ON s.service_id = q.service_id " +
                "WHERE s.user_id = ? ORDER BY q.quoted_at DESC";
        List<ServiceQuote> list = new ArrayList<>();
        Connection c = getConn();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } finally { releaseConn(c); }
        return list;
    }

    @Override
    public void updateStatus(String quoteId, ServiceQuote.Status status) throws SQLException {
        String sql = "UPDATE service_quotes SET status = ?, decided_at = GETDATE() WHERE quote_id = ?";
        Connection c = getConn();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, quoteId);
            ps.executeUpdate();
        } finally { releaseConn(c); }
    }

    @Override
    public void linkInvoice(String quoteId, String invoiceId) throws SQLException {
        String sql = "UPDATE service_quotes SET invoice_id = ? WHERE quote_id = ?";
        Connection c = getConn();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, invoiceId);
            ps.setString(2, quoteId);
            ps.executeUpdate();
        } finally { releaseConn(c); }
    }

    private Optional<ServiceQuote> one(String sql, String param) throws SQLException {
        Connection c = getConn();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } finally { releaseConn(c); }
        return Optional.empty();
    }

    private ServiceQuote map(ResultSet rs) throws SQLException {
        ServiceQuote q = new ServiceQuote();
        q.setQuoteId(rs.getString("quote_id"));
        q.setServiceId(rs.getString("service_id"));
        q.setQuotedAmount(rs.getBigDecimal("quoted_amount"));
        q.setQuoteNotes(rs.getString("quote_notes"));
        q.setQuotedBy(rs.getString("quoted_by"));
        Timestamp t1 = rs.getTimestamp("quoted_at");
        if (t1 != null) q.setQuotedAt(t1.toLocalDateTime());
        q.setStatus(ServiceQuote.Status.valueOf(rs.getString("status")));
        Timestamp t2 = rs.getTimestamp("decided_at");
        if (t2 != null) q.setDecidedAt(t2.toLocalDateTime());
        q.setInvoiceId(rs.getString("invoice_id"));
        return q;
    }
}