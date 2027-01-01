package com.university.model;

import com.university.enums.UserRole;
import java.time.LocalDateTime;

public class Student extends User {

    private long studentId;
    private String registerNumber;
    private String phone;
    private long departmentId;
    private int academicYear;
    private LocalDateTime createdAt;
    private String departmentName;
    private int semester;

    public Student() {
    }

    public Student(long userId, String registerNumber,
                   String fullName, String email,
                   String phone, long departmentId,
                   int academicYear) {
        super(userId, null, null, fullName, email);
        this.registerNumber = registerNumber;
        this.phone = phone;
        this.departmentId = departmentId;
        this.academicYear = academicYear;
        this.semester = academicYear;
    }

    public Student(long userId, String username, String passwordHash,
                   String fullName, String email, long departmentId,
                   String departmentName, int academicYear) {
        super(userId, username, passwordHash, fullName, email);
        this.registerNumber = "REG-" + userId;
        this.phone = "";
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.academicYear = academicYear;
        this.semester = academicYear;
    }

    public long getStudentId() {
        return studentId;
    }

    public void setStudentId(long studentId) {
        this.studentId = studentId;
    }

    public long getUserId() {
        return super.getUserId();
    }

    public void setUserId(long userId) {
        super.setUserId(userId);
    }

    public String getRegisterNumber() {
        return registerNumber;
    }

    public void setRegisterNumber(String registerNumber) {
        this.registerNumber = registerNumber;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(long departmentId) {
        this.departmentId = departmentId;
    }

    public int getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(int academicYear) {
        this.academicYear = academicYear;
        this.semester = academicYear;
    }

    public int getSemester() {
        return academicYear;
    }

    public void setSemester(int semester) {
        this.academicYear = semester;
        this.semester = semester;
    }

    public String getDepartment() {
        return departmentName;
    }

    public void setDepartment(String department) {
        this.departmentName = department;
    }

    public String getUsername() {
        return super.getUsername();
    }

    public void setUsername(String username) {
        super.setUsername(username);
    }

    @Override
    public UserRole getRole() {
        return UserRole.STUDENT;
    }

    @Override
    public String getDashboardName() {
        return "Student Dashboard";
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "Student{" +
                "studentId=" + studentId +
                ", userId=" + super.getUserId() +
                ", registerNumber='" + registerNumber + '\'' +
                ", fullName='" + getFullName() + '\'' +
                ", email='" + getEmail() + '\'' +
                ", phone='" + phone + '\'' +
                ", departmentId=" + departmentId +
                ", academicYear=" + academicYear +
                ", active=" + isActive() +
                '}';
    }
}