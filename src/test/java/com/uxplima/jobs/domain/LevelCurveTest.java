package com.uxplima.jobs.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class LevelCurveTest {

    private final LevelCurve linear = LevelCurve.of(new CurveShape.Linear(100, 50), 5);

    @Test
    void eachLevelCostsTheShapeOfTheLevelBefore() {
        assertThat(linear.costOf(1)).isEqualTo(100.0);
        assertThat(linear.costOf(2)).isEqualTo(150.0);
        assertThat(linear.costOf(5)).isZero();
        assertThat(linear.totalFor(3)).isEqualTo(250.0);
        assertThat(linear.totalFor(99)).isEqualTo(linear.totalFor(5));
    }

    @Test
    void aTotalReadsBackAsItsLevel() {
        assertThat(linear.levelFor(0)).isEqualTo(1);
        assertThat(linear.levelFor(99.9)).isEqualTo(1);
        assertThat(linear.levelFor(100)).isEqualTo(2);
        assertThat(linear.levelFor(1_000_000)).isEqualTo(5);
    }

    @Test
    void progressAndRemainingAreMeasuredInsideTheLevel() {
        assertThat(linear.progressAt(175)).isCloseTo(0.5, within(1e-9));
        assertThat(linear.remainingAt(175)).isEqualTo(75.0);
        assertThat(linear.progressAt(1_000_000)).isEqualTo(1.0);
        assertThat(linear.remainingAt(1_000_000)).isZero();
    }

    @Test
    void aGeometricCurveMultipliesEachLevel() {
        LevelCurve geometric = LevelCurve.of(new CurveShape.Geometric(10, 2), 4);

        assertThat(List.of(geometric.costOf(1), geometric.costOf(2), geometric.costOf(3)))
                .containsExactly(10.0, 20.0, 40.0);
        assertThatThrownBy(() -> new CurveShape.Geometric(10, 0.5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LevelCurve.of(new CurveShape.Linear(1, 0), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anIncomeCapPaysInFullUpToTheCapAndLessAfter() {
        IncomeCap cap = new IncomeCap(100, 1);

        assertThat(cap.granted(0, 60)).isEqualTo(60.0);
        assertThat(cap.granted(90, 10)).isEqualTo(10.0);
        double past = cap.granted(100, 100);
        assertThat(past).isGreaterThan(0).isLessThan(100);
        assertThat(past).isCloseTo(100 * Math.log1p(1), within(1e-9));
        assertThat(cap.factorAt(200)).isEqualTo(0.5);
        assertThat(cap.remaining(40)).isEqualTo(60.0);
        assertThat(IncomeCap.NONE.granted(1_000_000, 5)).isEqualTo(5.0);
    }

    @Test
    void boostersCombineByTheHighestOrBySum() {
        List<Double> boosts = List.of(1.5, 2.0, 1.25);

        assertThat(BoosterCombination.HIGHEST.combine(boosts)).isEqualTo(2.0);
        assertThat(BoosterCombination.SUMMED.combine(boosts)).isEqualTo(2.75);
        assertThat(BoosterCombination.HIGHEST.combine(List.of())).isEqualTo(1.0);
        assertThat(BoosterCombination.byId(" Summed ")).contains(BoosterCombination.SUMMED);
    }

    @Test
    void aFormulaReadsItsTokensAndTreatsAnUnknownOneAsZero() {
        Formula wage = Formula.of("2 + %level% * 0.5");

        assertThat(wage.tokens()).containsExactly("level");
        assertThat(wage.evaluate(Variables.of(Map.of("level", 4.0)))).isEqualTo(4.0);
        assertThat(wage.evaluate(Variables.NONE)).isEqualTo(2.0);
        assertThat(Formula.of("10 - %bonus%").evaluate(Variables.of(Map.of("bonus", -5.0))))
                .isEqualTo(15.0);
    }

    @Test
    void aBrokenFormulaIsRefused() {
        assertThatThrownBy(() -> Formula.of("  ")).isInstanceOf(FormulaException.class);
        assertThatThrownBy(() -> Formula.of("2 +* 3").validate()).isInstanceOf(FormulaException.class);
        assertThatThrownBy(() -> Formula.of("1 / 0").validate()).isInstanceOf(FormulaException.class);
    }
}
