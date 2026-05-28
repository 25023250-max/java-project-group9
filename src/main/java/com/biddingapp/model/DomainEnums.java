package com.biddingapp.model;

public final class DomainEnums {
    private DomainEnums() {
    }

    public enum Role {
        SELLER, BIDDER, ADMIN
    }

    public enum UserStatus {
        ACTIVE, LOCKED, WARNED
    }

    public enum ProductStatus {
        DRAFT, PENDING_APPROVAL, APPROVED, ACTIVE, ENDED, SOLD, UNSOLD, CANCELLED, REJECTED, DISPUTED
    }

    public enum AuctionStatus {
        DRAFT, PENDING_APPROVAL, APPROVED, ACTIVE, ENDED, AWAITING_PAYMENT, COMPLETED, CANCELLED, REJECTED, DISPUTED
    }

    public enum PaymentStatus {
        UNPAID, HELD, PAID, REFUNDED
    }

    public enum ShippingStatus {
        WAITING, PREPARING, SHIPPING, DELIVERED, RECEIVED
    }

    public enum OrderStatus {
        AWAITING_PAYMENT, PAID, SHIPPING, DELIVERED, COMPLETED, CANCELLED, DISPUTED
    }

    public enum WalletTransactionType {
        DEPOSIT, WITHDRAW, BID_HOLD, OUTBID_REFUND, WIN_PAYMENT, ORDER_REFUND, ADMIN_ADJUST
    }

    public enum NotificationType {
        PRODUCT, BID, AUCTION, PAYMENT, SHIPPING, REPORT, SYSTEM
    }

    public enum ReportStatus {
        PENDING, PROCESSING, RESOLVED, REJECTED
    }
}
