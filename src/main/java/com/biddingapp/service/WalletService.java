package com.biddingapp.service;

import com.biddingapp.database.DatabaseSettings;
import com.biddingapp.database.DatabaseStore;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Wallet;
import com.biddingapp.model.WalletTransaction;

import java.time.LocalDateTime;

public class WalletService {
    private final DemoDataStore store = DemoDataStore.getInstance();

    public synchronized void deposit(String userId, long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("So tien nap phai lon hon 0.");
        }
        Wallet wallet = wallet(userId);
        wallet.setBalance(wallet.getBalance() + amount);
        wallet.setTotalDeposit(wallet.getTotalDeposit() + amount);
        persistWallet(wallet);
        addTransaction(userId, DomainEnums.WalletTransactionType.DEPOSIT, amount, "Nap tien vao vi");
    }

    public synchronized void withdraw(String userId, long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("So tien rut phai lon hon 0.");
        }
        Wallet wallet = wallet(userId);
        if (wallet.getBalance() < amount) {
            throw new IllegalArgumentException("So du kha dung khong du de rut tien.");
        }
        wallet.setBalance(wallet.getBalance() - amount);
        wallet.setTotalWithdraw(wallet.getTotalWithdraw() + amount);
        persistWallet(wallet);
        addTransaction(userId, DomainEnums.WalletTransactionType.WITHDRAW, amount, "Rut tien khoi vi");
    }

    public synchronized void holdBid(String userId, long amount, String description) {
        Wallet wallet = wallet(userId);
        if (wallet.getBalance() < amount) {
            throw new IllegalArgumentException("So du kha dung khong du de dat gia.");
        }
        // Bid validation only. Money is charged when the bidder pays after winning.
    }

    public synchronized void releaseHold(String userId, long amount, String description) {
        // No-op: the wallet no longer reserves bid money.
    }

    public synchronized void capturePayment(String userId, long amount, String description) {
        Wallet wallet = wallet(userId);
        if (wallet.getBalance() < amount) {
            throw new IllegalArgumentException("So du vi khong du de thanh toan.");
        }
        wallet.setBalance(wallet.getBalance() - amount);
        wallet.setTotalSpent(wallet.getTotalSpent() + amount);
        persistWallet(wallet);
        addTransaction(userId, DomainEnums.WalletTransactionType.WIN_PAYMENT, amount, description);
    }

    public synchronized void refund(String userId, long amount, String description) {
        Wallet wallet = wallet(userId);
        wallet.setBalance(wallet.getBalance() + amount);
        persistWallet(wallet);
        addTransaction(userId, DomainEnums.WalletTransactionType.ORDER_REFUND, amount, description);
    }

    private Wallet wallet(String userId) {
        Wallet wallet = store.walletByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay vi cua nguoi dung."));
        if (wallet.getFrozenBalance() > 0) {
            wallet.setBalance(wallet.getBalance() + wallet.getFrozenBalance());
            wallet.setFrozenBalance(0);
            persistWallet(wallet);
        }
        return wallet;
    }

    private void addTransaction(String userId, DomainEnums.WalletTransactionType type, long amount, String description) {
        WalletTransaction transaction = new WalletTransaction(store.nextId("tx"), userId, type, amount,
                description, LocalDateTime.now());
        store.walletTransactions().add(transaction);
        if (DatabaseSettings.isEnabled()) {
            DatabaseStore.getInstance().walletTransactions().insert(transaction);
        }
    }

    private void persistWallet(Wallet wallet) {
        if (DatabaseSettings.isEnabled()) {
            DatabaseStore.getInstance().wallets().save(wallet);
        }
    }
}
