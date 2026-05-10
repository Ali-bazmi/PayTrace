package com.paytrace.models;

import java.time.LocalDateTime;

public class Service {
    public enum Status { PENDING, QUOTED, ACCEPTED, REJECTED, INVOICED }

    private String serviceId;
    private String userId;
    private String vendorId;
    private String serviceName;
    private String serviceDescription;
    private Status status;
    private LocalDateTime requestedAt;
    private LocalDateTime decidedAt;

    public Service() {}

    public String getServiceId()                { return serviceId; }
    public void   setServiceId(String v)        { this.serviceId = v; }
    public String getUserId()                   { return userId; }
    public void   setUserId(String v)           { this.userId = v; }
    public String getVendorId()                 { return vendorId; }
    public void   setVendorId(String v)         { this.vendorId = v; }
    public String getServiceName()              { return serviceName; }
    public void   setServiceName(String v)      { this.serviceName = v; }
    public String getServiceDescription()       { return serviceDescription; }
    public void   setServiceDescription(String v){ this.serviceDescription = v; }
    public Status getStatus()                   { return status; }
    public void   setStatus(Status v)           { this.status = v; }
    public LocalDateTime getRequestedAt()       { return requestedAt; }
    public void   setRequestedAt(LocalDateTime v){ this.requestedAt = v; }
    public LocalDateTime getDecidedAt()         { return decidedAt; }
    public void   setDecidedAt(LocalDateTime v) { this.decidedAt = v; }
}