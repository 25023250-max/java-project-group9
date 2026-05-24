package com.biddingapp.common.domain.account;

public class Seller extends User {
    private String storeName;
    private double rating;

    public Seller() {}

    public Seller(String username, String password, double balance, String storeName, double rating) {
        super(username, password, balance, Role.SELLER);
        this.storeName = storeName;
        this.rating = rating;
    }

    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }
    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }
}
