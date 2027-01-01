package com.university.model;

import com.university.enums.UserRole;

public class Admin extends User {

    public Admin(int userId,
                 String username,
                 String passwordHash,
                 String fullName,
                 String email) {

        super(userId, username, passwordHash,
                fullName, email);
    }

    @Override
    public UserRole getRole() {
        return UserRole.ADMIN;
    }

    @Override
    public String getDashboardName() {
        return "Administrator Dashboard";
    }

    public void manageUsers() {
        System.out.println("Managing university users...");
    }
}