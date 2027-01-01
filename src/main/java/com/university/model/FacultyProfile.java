package com.university.model;

public record FacultyProfile(long facultyId, long userId, String username,
                             String employeeCode, String fullName,
                             String email, long departmentId,
                             String departmentName, boolean active) {
}
