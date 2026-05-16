package com.biddingapp.model;

import java.time.LocalDateTime;

public class Review {
    private final String id;
    private String orderId;
    private String reviewerId;
    private String reviewedUserId;
    private int rating;
    private String comment;
    private LocalDateTime createdAt;

    public Review(String id, String orderId, String reviewerId, String reviewedUserId, int rating,
                  String comment, LocalDateTime createdAt) {
        this.id = id;
        this.orderId = orderId;
        this.reviewerId = reviewerId;
        this.reviewedUserId = reviewedUserId;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getOrderId() { return orderId; }
    public String getReviewerId() { return reviewerId; }
    public String getReviewedUserId() { return reviewedUserId; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
