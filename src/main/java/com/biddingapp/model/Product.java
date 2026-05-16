package com.biddingapp.model;

import java.time.LocalDateTime;

public class Product {
    private final String id;
    private String sellerId;
    private String categoryId;
    private String name;
    private String description;
    private String image;
    private String condition;
    private DomainEnums.ProductStatus status;
    private Long buyNowPrice;
    private String shippingInfo;
    private String buyerNote;
    private LocalDateTime createdAt;

    public Product(String id, String sellerId, String categoryId, String name, String description, String image,
                   String condition, DomainEnums.ProductStatus status, Long buyNowPrice, String shippingInfo,
                   String buyerNote, LocalDateTime createdAt) {
        this.id = id;
        this.sellerId = sellerId;
        this.categoryId = categoryId;
        this.name = name;
        this.description = description;
        this.image = image;
        this.condition = condition;
        this.status = status;
        this.buyNowPrice = buyNowPrice;
        this.shippingInfo = shippingInfo;
        this.buyerNote = buyerNote;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getSellerId() { return sellerId; }
    public void setSellerId(String sellerId) { this.sellerId = sellerId; }
    public String getCategoryId() { return categoryId; }
    public void setCategoryId(String categoryId) { this.categoryId = categoryId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }
    public DomainEnums.ProductStatus getStatus() { return status; }
    public void setStatus(DomainEnums.ProductStatus status) { this.status = status; }
    public Long getBuyNowPrice() { return buyNowPrice; }
    public void setBuyNowPrice(Long buyNowPrice) { this.buyNowPrice = buyNowPrice; }
    public String getShippingInfo() { return shippingInfo; }
    public void setShippingInfo(String shippingInfo) { this.shippingInfo = shippingInfo; }
    public String getBuyerNote() { return buyerNote; }
    public void setBuyerNote(String buyerNote) { this.buyerNote = buyerNote; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
