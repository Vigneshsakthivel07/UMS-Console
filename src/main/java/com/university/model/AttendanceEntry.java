package com.university.model;

import com.university.enums.AttendanceStatus;

import java.time.LocalDate;

public record AttendanceEntry(long attendanceId, long enrollmentId,
                              LocalDate date, AttendanceStatus status) {
}
