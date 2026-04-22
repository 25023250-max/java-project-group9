package com.biddingapp.common.domain.account;

public class Seller extends User {
    private String storeName;
    private double rating;

    public Seller() {
        super();
        this.setRole("SELLER");
    }

    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }
}