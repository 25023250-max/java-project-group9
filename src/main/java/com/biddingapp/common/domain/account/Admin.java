package com.biddingapp.common.domain.account;

interface Account {
    double getBalance();
}

class CheckAccount implements Account {
    private double balance;

    public CheckAccount(double balance) {
        this.balance = balance;
    }

    @Override
    public double getBalance() {
        return this.balance;
    }
}

class SavingAccount {
    private double savingBalance;

    public SavingAccount(double balance) {
        this.savingBalance = balance;
    }

    public double getSavingBalance() {
        return this.savingBalance;
    }
}

class AccountAdapter implements Account {
    private SavingAccount savingAccount;

    public AccountAdapter(SavingAccount savingAccount) {
        this.savingAccount = savingAccount;
    }

    @Override
    public double getBalance() {
        return savingAccount.getSavingBalance();
    }
}

public class Admin {
    public static void main(String[] args) {
        Account myCheckAcc = new CheckAccount(1000.0);

        SavingAccount mySavingAcc = new SavingAccount(5000.0);
        Account myAdaptedAcc = new AccountAdapter(mySavingAcc);

        System.out.println("CheckAccount: " + myCheckAcc.getBalance());
        System.out.println("SavingAccount: " + myAdaptedAcc.getBalance());

        double total = myCheckAcc.getBalance() + myAdaptedAcc.getBalance();
        System.out.println("Total: " + total);
    }
}