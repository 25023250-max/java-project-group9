package com.biddingapp.common.domain.account;

public class Admin extends User {
    public Admin() {
        super();
        this.setRole("ADMIN");
    }

    public Admin(String username, String password) {
        super(username, password, "ADMIN");
    }
}