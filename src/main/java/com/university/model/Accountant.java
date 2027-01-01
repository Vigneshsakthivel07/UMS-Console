package com.university.model;

import com.university.enums.UserRole;

public class Accountant extends User {

    private int accountantId;

    public Accountant(int userId,
                      String username,
                      String passwordHash,
                      String fullName,
                      String email,
                      int accountantId) {

        super(userId, username, passwordHash,
                fullName, email);

        this.accountantId = accountantId;
    }

    public int getAccountantId() {
        return accountantId;
    }

    public void setAccountantId(int accountantId) {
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

    public void managePayments() {
        System.out.println("Managing student fee payments...");
    }
}