package com.biddingapp.common.domain.account;

public class Bidder extends User {
    public Bidder() {
        super();
        this.setRole("BIDDER");
    }

    public Bidder(String username, String password) {
        super(username, password, "BIDDER");
    }
}