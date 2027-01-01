package com.university.model;

import com.university.enums.CourseStatus;

public record Course(long courseId, String code, String name, int credits,
                     int maxCapacity, Long facultyId, long departmentId,
                     String departmentName, CourseStatus status) {
}
