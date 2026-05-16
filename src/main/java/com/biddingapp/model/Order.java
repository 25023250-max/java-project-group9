package com.biddingapp.model;

import java.time.LocalDateTime;

public class Order {
    private final String id;
    private String auctionId;
    private String sellerId;
    private String buyerId;
    private long finalPrice;
    private DomainEnums.PaymentStatus paymentStatus;
    private DomainEnums.ShippingStatus shippingStatus;
    private DomainEnums.OrderStatus orderStatus;
    private LocalDateTime createdAt;

    public Order(String id, String auctionId, String sellerId, String buyerId, long finalPrice,
                 DomainEnums.PaymentStatus paymentStatus, DomainEnums.ShippingStatus shippingStatus,
                 DomainEnums.OrderStatus orderStatus, LocalDateTime createdAt) {
        this.id = id;
        this.auctionId = auctionId;
        this.sellerId = sellerId;
        this.buyerId = buyerId;
        this.finalPrice = finalPrice;
        this.paymentStatus = paymentStatus;
        this.shippingStatus = shippingStatus;
        this.orderStatus = orderStatus;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getAuctionId() { return auctionId; }
    public String getSellerId() { return sellerId; }
    public void setSellerId(String sellerId) { this.sellerId = sellerId; }
    public String getBuyerId() { return buyerId; }
    public void setBuyerId(String buyerId) { this.buyerId = buyerId; }
    public long getFinalPrice() { return finalPrice; }
    public void setFinalPrice(long finalPrice) { this.finalPrice = finalPrice; }
    public DomainEnums.PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(DomainEnums.PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public DomainEnums.ShippingStatus getShippingStatus() { return shippingStatus; }
    public void setShippingStatus(DomainEnums.ShippingStatus shippingStatus) { this.shippingStatus = shippingStatus; }
    public DomainEnums.OrderStatus getOrderStatus() { return orderStatus; }
    public void setOrderStatus(DomainEnums.OrderStatus orderStatus) { this.orderStatus = orderStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
