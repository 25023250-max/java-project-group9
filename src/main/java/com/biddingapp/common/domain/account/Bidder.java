package com.biddingapp.common.domain.account;

public class Bidder extends User {
    private String shippingAddress;

    public Bidder() {}

    public Bidder(String username, String password, double balance, String shippingAddress) {
        super(username, password, balance, Role.BIDDER);
        this.shippingAddress = shippingAddress;
    }

    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
}
