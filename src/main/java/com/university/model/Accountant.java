package com.university.model;

import com.university.enums.UserRole;

public class Accountant extends User {

    private long accountantId;

    public Accountant() {
    }

    public Accountant(long userId,
                      String username,
                      String passwordHash,
                      String fullName,
                      String email,
                      long accountantId) {

        super(userId, username, passwordHash,
                fullName, email);

        this.accountantId = accountantId;
    }

    public long getAccountantId() {
        return accountantId;
    }

    public void setAccountantId(long accountantId) {
        this.accountantId = accountantId;
    }

    @Override
    public UserRole getRole() {
        return UserRole.ACCOUNTANT;
    }

    @Override
    public String getDashboardName() {
        return "Accountant Dashboard";
    }

}