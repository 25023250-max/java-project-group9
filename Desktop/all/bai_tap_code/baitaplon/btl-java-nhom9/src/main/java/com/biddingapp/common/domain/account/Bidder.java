package com.biddingapp.common.domain.account;

public class Bidder extends User {
    private double balance; // Số dư tài khoản để đặt giá

    public Bidder() {
        super();
        this.setRole("BIDDER");
    }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }

    public void deposit(double amount) {
        this.balance += amount;
    }
}