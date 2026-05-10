package com.paytrace.models;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ServiceQuote {
    public enum Status { PENDING, ACCEPTED, REJECTED }

    private String quoteId;
    private String serviceId;
    private BigDecimal quotedAmount;
    private String quoteNotes;
    private String quotedBy;
    private LocalDateTime quotedAt;
    private Status status;
    private LocalDateTime decidedAt;
    private String invoiceId;

    public ServiceQuote() {}

    public String getQuoteId()              { return quoteId; }
    public void   setQuoteId(String v)      { this.quoteId = v; }
    public String getServiceId()            { return serviceId; }
    public void   setServiceId(String v)    { this.serviceId = v; }
    public BigDecimal getQuotedAmount()     { return quotedAmount; }
    public void   setQuotedAmount(BigDecimal v) { this.quotedAmount = v; }
    public String getQuoteNotes()           { return quoteNotes; }
    public void   setQuoteNotes(String v)   { this.quoteNotes = v; }
    public String getQuotedBy()             { return quotedBy; }
    public void   setQuotedBy(String v)     { this.quotedBy = v; }
    public LocalDateTime getQuotedAt()      { return quotedAt; }
    public void   setQuotedAt(LocalDateTime v) { this.quotedAt = v; }
    public Status getStatus()               { return status; }
    public void   setStatus(Status v)       { this.status = v; }
    public LocalDateTime getDecidedAt()     { return decidedAt; }
    public void   setDecidedAt(LocalDateTime v) { this.decidedAt = v; }
    public String getInvoiceId()            { return invoiceId; }
    public void   setInvoiceId(String v)    { this.invoiceId = v; }
}