package com.university.model;

import java.math.BigDecimal;

public record ExamResult(long resultId, long examinationId, long studentId,
                         String studentName, BigDecimal marksObtained,
                         String grade) {
}
