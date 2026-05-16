package com.biddingapp.service;

import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Wallet;
import com.biddingapp.model.WalletTransaction;

import java.time.LocalDateTime;

public class WalletService {
    private final DemoDataStore store = DemoDataStore.getInstance();

    public synchronized void deposit(String userId, long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Số tiền nạp phải lớn hơn 0.");
        }
        Wallet wallet = wallet(userId);
        wallet.setBalance(wallet.getBalance() + amount);
        wallet.setTotalDeposit(wallet.getTotalDeposit() + amount);
        addTransaction(userId, DomainEnums.WalletTransactionType.DEPOSIT, amount, "Nạp tiền vào ví");
    }

    public synchronized void withdraw(String userId, long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Số tiền rút phải lớn hơn 0.");
        }
        Wallet wallet = wallet(userId);
        if (wallet.getBalance() < amount) {
            throw new IllegalArgumentException("Số dư khả dụng không đủ để rút tiền.");
        }
        wallet.setBalance(wallet.getBalance() - amount);
        wallet.setTotalWithdraw(wallet.getTotalWithdraw() + amount);
        addTransaction(userId, DomainEnums.WalletTransactionType.WITHDRAW, amount, "Rút tiền khỏi ví");
    }

    public synchronized void holdBid(String userId, long amount, String description) {
        Wallet wallet = wallet(userId);
        if (wallet.getBalance() < amount) {
            throw new IllegalArgumentException("Số dư khả dụng không đủ để tạm giữ giá bid.");
        }
        wallet.setBalance(wallet.getBalance() - amount);
        wallet.setFrozenBalance(wallet.getFrozenBalance() + amount);
        addTransaction(userId, DomainEnums.WalletTransactionType.BID_HOLD, amount, description);
    }

    public synchronized void releaseHold(String userId, long amount, String description) {
        Wallet wallet = wallet(userId);
        long releaseAmount = Math.min(amount, wallet.getFrozenBalance());
        wallet.setFrozenBalance(wallet.getFrozenBalance() - releaseAmount);
        wallet.setBalance(wallet.getBalance() + releaseAmount);
        addTransaction(userId, DomainEnums.WalletTransactionType.OUTBID_REFUND, releaseAmount, description);
    }

    public synchronized void capturePayment(String userId, long amount, String description) {
        Wallet wallet = wallet(userId);
        if (wallet.getFrozenBalance() >= amount) {
            wallet.setFrozenBalance(wallet.getFrozenBalance() - amount);
        } else if (wallet.getBalance() >= amount) {
            wallet.setBalance(wallet.getBalance() - amount);
        } else {
            throw new IllegalArgumentException("Số dư ví không đủ để thanh toán.");
        }
        wallet.setTotalSpent(wallet.getTotalSpent() + amount);
        addTransaction(userId, DomainEnums.WalletTransactionType.WIN_PAYMENT, amount, description);
    }

    public synchronized void refund(String userId, long amount, String description) {
        Wallet wallet = wallet(userId);
        wallet.setBalance(wallet.getBalance() + amount);
        addTransaction(userId, DomainEnums.WalletTransactionType.ORDER_REFUND, amount, description);
    }

    private Wallet wallet(String userId) {
        return store.walletByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy ví của người dùng."));
    }

    private void addTransaction(String userId, DomainEnums.WalletTransactionType type, long amount, String description) {
        store.walletTransactions().add(new WalletTransaction(store.nextId("tx"), userId, type, amount,
                description, LocalDateTime.now()));
    }
}
