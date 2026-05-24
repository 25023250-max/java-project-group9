package com.biddingapp.common.domain.account;

import com.biddingapp.common.domain.BaseEntity;

public abstract class User extends BaseEntity {
    public enum Role { BIDDER, SELLER, ADMIN }

    private String username;
    private String password;
    private double balance;
    private Role role;

    public User() {}

    public User(String username, String password, double balance, Role role) {
        super();
        this.username = username;
        this.password = password;
        this.balance = balance;
        this.role = role;
    }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
}
