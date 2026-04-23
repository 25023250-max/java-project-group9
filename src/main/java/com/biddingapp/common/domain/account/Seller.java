package com.biddingapp.common.domain.account;

public class Seller extends User {
    private String storeName;

    public Seller() {
        super();
        this.setRole("SELLER");
    }

    public Seller(String username, String password, String storeName) {
        super(username, password, "SELLER");
        this.storeName = storeName;
    }

    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }
}