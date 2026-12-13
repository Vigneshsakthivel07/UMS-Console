package com.university.model;

import com.university.enums.UserRole;

public class Student extends User{

    private int studentId;
    private String department;
    private int semester;

    public Student(int userId, String username, String passwordHash, String fullName, String email, int studentId, String department, int semester) {
        super(userId, username, passwordHash, fullName, email);
        this.studentId = studentId;
        this.department =department;
        this.semester = semester;
    }

    public int getStudentId() {
        return studentId;
    }

    public String getDepartment() {
        return department;
    }

    public int getSemester() {
        return semester;
    }

    @Override
    public UserRole getRole() {
        return UserRole.STUDENT;
    }

    @Override
    public String getDashboardName() {
        return "Student Dashboard";
    }

    public void viewResults() {
        System.out.println("Viewing examination results...");
    }
}
