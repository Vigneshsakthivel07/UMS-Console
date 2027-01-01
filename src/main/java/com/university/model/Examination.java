package com.university.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Examination(long examinationId, long courseId, String courseCode,
                          String name, BigDecimal maximumMarks,
                          LocalDate date, boolean published) {
}
