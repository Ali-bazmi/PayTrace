package com.paytrace.dao;

import com.paytrace.models.ServiceQuote;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface ServiceQuoteDAO {
    void save(ServiceQuote quote) throws SQLException;
    Optional<ServiceQuote> findById(String quoteId) throws SQLException;
    Optional<ServiceQuote> findByService(String serviceId) throws SQLException;
    List<ServiceQuote> findByUser(String userId) throws SQLException;
    void updateStatus(String quoteId, ServiceQuote.Status status) throws SQLException;
    void linkInvoice(String quoteId, String invoiceId) throws SQLException;
}