package com.university.util;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;

public final class GradeScale {

    private GradeScale() {
    }

    public static String gradeFor(BigDecimal marks, BigDecimal maximumMarks) {
        String definition = System.getenv("UMS_GRADE_BANDS");
        if (definition == null) {
            Properties properties = new Properties();
            try (InputStream input = GradeScale.class.getClassLoader()
                    .getResourceAsStream("db.properties")) {
                if (input != null) properties.load(input);
            } catch (IOException e) {
                throw new IllegalStateException("Unable to load grade scale configuration", e);
            }
            definition = properties.getProperty("grade.bands");
        }
        if (definition == null || definition.isBlank()) {
            throw new IllegalStateException(
                    "Configure grade bands with UMS_GRADE_BANDS or grade.bands");
        }
        return gradeFor(definition, marks, maximumMarks);
    }

    public static String gradeFor(String definition, BigDecimal marks,
                                  BigDecimal maximumMarks) {
        if (maximumMarks == null || maximumMarks.signum() <= 0
                || marks == null || marks.signum() < 0
                || marks.compareTo(maximumMarks) > 0) {
            throw new IllegalArgumentException("Marks must be between zero and the maximum");
        }
        BigDecimal percentage = marks.multiply(BigDecimal.valueOf(100))
                .divide(maximumMarks, 4, java.math.RoundingMode.HALF_UP);
        List<Band> bands = parse(definition);
        return bands.stream()
                .filter(band -> percentage.compareTo(band.minimumPercentage()) >= 0)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No grade band covers " + percentage))
                .grade();
    }

    private static List<Band> parse(String definition) {
        List<Band> bands = new ArrayList<>();
        for (String token : definition.split(",")) {
            String[] parts = token.trim().split(":", 2);
            if (parts.length != 2 || parts[1].isBlank()) {
                throw new IllegalArgumentException("Invalid grade band: " + token);
            }
            BigDecimal minimum;
            try {
                minimum = new BigDecimal(parts[0].trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid grade cutoff: " + parts[0], e);
            }
            String grade = parts[1].trim();
            if (minimum.signum() < 0 || minimum.compareTo(BigDecimal.valueOf(100)) > 0) {
                throw new IllegalArgumentException("Grade cutoffs must be between 0 and 100");
            }
            if (grade.length() > 5 || grade.isBlank()) {
                throw new IllegalArgumentException("Grade labels must contain 1 to 5 characters");
            }
            bands.add(new Band(minimum, grade));
        }
        bands.sort(Comparator.comparing(Band::minimumPercentage).reversed());
        for (int i = 1; i < bands.size(); i++) {
            if (bands.get(i - 1).minimumPercentage()
                    .compareTo(bands.get(i).minimumPercentage()) == 0) {
                throw new IllegalArgumentException("Grade cutoffs must be unique");
            }
        }
        if (bands.isEmpty()
                || bands.get(bands.size() - 1).minimumPercentage().signum() != 0) {
            throw new IllegalArgumentException("Grade bands must include a 0% lower bound");
        }
        return bands;
    }

    private record Band(BigDecimal minimumPercentage, String grade) {
    }
}
