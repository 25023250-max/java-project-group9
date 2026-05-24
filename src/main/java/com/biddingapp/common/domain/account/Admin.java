package com.biddingapp.common.domain.account;

public class Admin extends User {
    private int roleLevel;

    public Admin() {}

    public Admin(String username, String password, double balance, int roleLevel) {
        super(username, password, balance, Role.ADMIN);
        this.roleLevel = roleLevel;
    }

    public int getRoleLevel() { return roleLevel; }
    public void setRoleLevel(int roleLevel) { this.roleLevel = roleLevel; }
}
