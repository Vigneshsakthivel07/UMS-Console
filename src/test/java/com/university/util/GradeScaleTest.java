package com.university.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GradeScaleTest {

    @Test
    void mapsScoresToConfiguredCutoffs() {
        String bands = "90:A,80:B,70:C,60:D,0:F";
        assertEquals("A", GradeScale.gradeFor(bands, new BigDecimal("90"), new BigDecimal("100")));
        assertEquals("B", GradeScale.gradeFor(bands, new BigDecimal("89.99"), new BigDecimal("100")));
        assertEquals("F", GradeScale.gradeFor(bands, BigDecimal.ZERO, new BigDecimal("100")));
    }

    @Test
    void rejectsIncompleteOrDuplicateGradeScales() {
        assertThrows(IllegalArgumentException.class,
                () -> GradeScale.gradeFor("90:A,0:F,0:E", BigDecimal.ONE, BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class,
                () -> GradeScale.gradeFor("90:A,60:D", BigDecimal.ONE, BigDecimal.TEN));
    }
}
