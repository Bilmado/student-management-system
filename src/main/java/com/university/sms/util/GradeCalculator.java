package com.university.sms.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Grading rules in one place (4.0 scale).
 * <pre>
 *  Score    Letter  Points
 *  90-100   A       4.0
 *  85-89    B+      3.5
 *  80-84    B       3.0
 *  75-79    C+      2.5
 *  70-74    C       2.0
 *  65-69    D+      1.5
 *  60-64    D       1.0
 *  0-59     F       0.0
 * </pre>
 */
public final class GradeCalculator {

    public static final List<String> LETTERS = List.of("A", "B+", "B", "C+", "C", "D+", "D", "F");
    private static final double[] MIN_SCORE = {90, 85, 80, 75, 70, 65, 60, 0};
    private static final double[] POINTS = {4.0, 3.5, 3.0, 2.5, 2.0, 1.5, 1.0, 0.0};

    private GradeCalculator() {
    }

    private static int band(double score) {
        if (score < 0 || score > 100) {
            throw new IllegalArgumentException("Score must be between 0 and 100");
        }
        for (int i = 0; i < MIN_SCORE.length; i++) {
            if (score >= MIN_SCORE[i]) return i;
        }
        return MIN_SCORE.length - 1;
    }

    public static String letterGrade(double score) {
        return LETTERS.get(band(score));
    }

    public static double gradePoint(double score) {
        return POINTS[band(score)];
    }

    /** Credit-weighted average of grade points, rounded to 2 decimals. Returns 0 when there are no credits. */
    public static double weightedGpa(List<double[]> creditAndPoints) {
        double credits = 0, total = 0;
        for (double[] cp : creditAndPoints) {
            credits += cp[0];
            total += cp[0] * cp[1];
        }
        return credits == 0 ? 0.0 : round2(total / credits);
    }

    public static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    /**
     * "Competition" ranking (1, 2, 2, 4): items with an equal value share a rank.
     * Returns the items sorted from highest to lowest paired with their rank.
     */
    public static <T> List<Ranked<T>> rank(List<T> items, ToDoubleFunction<T> value) {
        List<T> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparingDouble(value).reversed());
        List<Ranked<T>> out = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            int rank = (i > 0 && value.applyAsDouble(sorted.get(i)) == value.applyAsDouble(sorted.get(i - 1)))
                    ? out.get(i - 1).rank() : i + 1;
            out.add(new Ranked<>(rank, sorted.get(i)));
        }
        return out;
    }

    public record Ranked<T>(int rank, T item) {
    }
}
