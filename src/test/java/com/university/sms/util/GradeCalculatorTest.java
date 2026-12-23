package com.university.sms.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GradeCalculatorTest {

    @ParameterizedTest
    @CsvSource({"100,A,4.0", "90,A,4.0", "89.9,B+,3.5", "85,B+,3.5", "80,B,3.0", "75,C+,2.5", "70,C,2.0",
            "65,D+,1.5", "60,D,1.0", "59.9,F,0.0", "0,F,0.0"})
    void mapsScoresToLetterAndPoints(double score, String letter, double points) {
        assertThat(GradeCalculator.letterGrade(score)).isEqualTo(letter);
        assertThat(GradeCalculator.gradePoint(score)).isEqualTo(points);
    }

    @Test
    void rejectsScoresOutsideRange() {
        assertThatThrownBy(() -> GradeCalculator.letterGrade(101)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> GradeCalculator.letterGrade(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void gpaIsWeightedByCredits() {
        // (4 credits * 4.0 + 2 credits * 2.0) / 6 = 3.33
        assertThat(GradeCalculator.weightedGpa(List.of(new double[]{4, 4.0}, new double[]{2, 2.0}))).isEqualTo(3.33);
        assertThat(GradeCalculator.weightedGpa(List.of())).isZero();
    }

    @Test
    void equalValuesShareARank() {
        var ranked = GradeCalculator.rank(List.of(3.0, 4.0, 3.0, 2.0), Double::doubleValue);
        assertThat(ranked).extracting(GradeCalculator.Ranked::rank).containsExactly(1, 2, 2, 4);
        assertThat(ranked.get(0).item()).isEqualTo(4.0);
    }
}
