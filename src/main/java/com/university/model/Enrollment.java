package com.university.model;

import com.university.enums.EnrollmentStatus;

import java.time.LocalDate;

public record Enrollment(long enrollmentId, long studentId, String studentName,
                         long courseId, String courseCode, String courseName,
                         LocalDate enrollmentDate, EnrollmentStatus status) {
}
