package com.university.model;

import com.university.enums.UserRole;

public class Faculty extends User {

    private int facultyId;
    private String department;

    public Faculty(int userId,
                   String username,
                   String passwordHash,
                   String fullName,
                   String email,
                   int facultyId,
                   String department) {

        super(userId, username, passwordHash,
                fullName, email);

        this.facultyId = facultyId;
        this.department = department;
    }

    public int getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(int facultyId) {
        this.facultyId = facultyId;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    @Override
    public UserRole getRole() {
        return UserRole.FACULTY;
    }

    @Override
    public String getDashboardName() {
        return "Faculty Dashboard";
    }

    public void markAttendance() {
        System.out.println("Marking student attendance...");
    }
}