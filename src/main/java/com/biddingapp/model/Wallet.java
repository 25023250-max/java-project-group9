package com.biddingapp.model;

import java.time.LocalDateTime;

public class Wallet {
    private final String id;
    private String userId;
    private long balance;
    private long frozenBalance;
    private long totalDeposit;
    private long totalWithdraw;
    private long totalSpent;
    private LocalDateTime createdAt;

    public Wallet(String id, String userId, long balance, long frozenBalance, long totalDeposit,
                  long totalWithdraw, long totalSpent, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.balance = balance;
        this.frozenBalance = frozenBalance;
        this.totalDeposit = totalDeposit;
        this.totalWithdraw = totalWithdraw;
        this.totalSpent = totalSpent;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public long getBalance() { return balance; }
    public void setBalance(long balance) { this.balance = balance; }
    public long getFrozenBalance() { return frozenBalance; }
    public void setFrozenBalance(long frozenBalance) { this.frozenBalance = frozenBalance; }
    public long getTotalDeposit() { return totalDeposit; }
    public void setTotalDeposit(long totalDeposit) { this.totalDeposit = totalDeposit; }
    public long getTotalWithdraw() { return totalWithdraw; }
    public void setTotalWithdraw(long totalWithdraw) { this.totalWithdraw = totalWithdraw; }
    public long getTotalSpent() { return totalSpent; }
    public void setTotalSpent(long totalSpent) { this.totalSpent = totalSpent; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
