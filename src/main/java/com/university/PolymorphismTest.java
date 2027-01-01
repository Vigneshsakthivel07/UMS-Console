package com.university;

import com.university.model.*;

import java.util.ArrayList;
import java.util.List;

public class PolymorphismTest {

    public static void main(String[] args) {

        List<User> users = new ArrayList<>();

        users.add(new Admin(
                1,
                "admin",
                "hash1",
                "Admin User",
                "admin@gmail.com"
        ));

        users.add(new Faculty(
                2,
                "faculty",
                "hash2",
                "Faculty User",
                "faculty@gmail.com",
                1001,
                "IT"
        ));

        users.add(new Student(
                3,
                "student",
                "hash3",
                "Student User",
                "student@gmail.com",
                5001,
                "IT",
                5
        ));

        users.add(new Accountant(
                4,
                "accountant",
                "hash4",
                "Accountant User",
                "accountant@gmail.com",
                2001
        ));

        System.out.println("================================");
        System.out.println(" UNIVERSITY MANAGEMENT SYSTEM");
        System.out.println("================================");

        for (User user : users) {

            System.out.println("Name: " +
                    user.getFullName());

            System.out.println("Username: " +
                    user.getUsername());

            System.out.println("Role: " +
                    user.getRole());

            System.out.println("Dashboard: " +
                    user.getDashboardName());

            System.out.println("Active: " +
                    user.isActive());

            System.out.println("---------------------------");
        }
    }
}