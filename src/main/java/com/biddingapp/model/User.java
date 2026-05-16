package com.biddingapp.model;

import java.time.LocalDateTime;

public class User {
    private final String id;
    private String fullName;
    private String email;
    private String password;
    private String phone;
    private String address;
    private DomainEnums.Role role;
    private DomainEnums.UserStatus status;
    private LocalDateTime createdAt;

    public User(String id, String fullName, String email, String password, String phone, String address,
                DomainEnums.Role role, DomainEnums.UserStatus status, LocalDateTime createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.phone = phone;
        this.address = address;
        this.role = role;
        this.status = status;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public DomainEnums.Role getRole() { return role; }
    public void setRole(DomainEnums.Role role) { this.role = role; }
    public DomainEnums.UserStatus getStatus() { return status; }
    public void setStatus(DomainEnums.UserStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
