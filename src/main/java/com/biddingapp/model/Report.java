package com.biddingapp.model;

import java.time.LocalDateTime;

public class Report {
    private final String id;
    private String reporterId;
    private String targetUserId;
    private String productId;
    private String auctionId;
    private String reason;
    private DomainEnums.ReportStatus status;
    private LocalDateTime createdAt;

    public Report(String id, String reporterId, String targetUserId, String productId, String auctionId,
                  String reason, DomainEnums.ReportStatus status, LocalDateTime createdAt) {
        this.id = id;
        this.reporterId = reporterId;
        this.targetUserId = targetUserId;
        this.productId = productId;
        this.auctionId = auctionId;
        this.reason = reason;
        this.status = status;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getReporterId() { return reporterId; }
    public String getTargetUserId() { return targetUserId; }
    public String getProductId() { return productId; }
    public String getAuctionId() { return auctionId; }
    public String getReason() { return reason; }
    public DomainEnums.ReportStatus getStatus() { return status; }
    public void setStatus(DomainEnums.ReportStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
