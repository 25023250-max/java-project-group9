package com.biddingapp.common.domain.account;

import com.biddingapp.common.domain.BaseEntity;

/**
 * Lớp User đại diện cho người dùng chung trong hệ thống.
 * Chứa thông tin tài khoản và logic ví điện tử (E-wallet).
 */
public class User extends BaseEntity {
    private String username;
    private String password;
    private String fullName;
    private String email;
    private String role; // ADMIN, BIDDER, SELLER
    private double balance; // Số dư ví điện tử

    public User() {
        super();
        this.balance = 0.0;
    }

    public User(String username, String password, String role) {
        this();
        this.username = username;
        this.password = password;
        this.role = role;
    }

    // --- Logic Ví điện tử ---
    public void deposit(double amount) {
        if (amount > 0) {
            this.balance += amount;
        }
    }

    public boolean withdraw(double amount) {
        if (amount > 0 && this.balance >= amount) {
            this.balance -= amount;
            return true;
        }
        return false;
    }

    // --- Getters và Setters ---
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }
}