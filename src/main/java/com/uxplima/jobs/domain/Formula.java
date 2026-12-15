package com.uxplima.jobs.domain;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.uxplima.uxmlib.menu.eval.ExpressionException;
import com.uxplima.uxmlib.menu.eval.Expressions;

public final class Formula {

    private static final Pattern TOKEN = Pattern.compile("%([A-Za-z0-9_:.-]+)%");

    private static final String PROBE = "1";

    private final String source;
    private final Set<String> tokens;

    private Formula(String source, Set<String> tokens) {
        this.source = source;
        this.tokens = Collections.unmodifiableSet(new LinkedHashSet<>(tokens));
    }

    public static Formula of(String source) {
        Objects.requireNonNull(source, "source");
        String trimmed = source.trim();
        if (trimmed.isEmpty()) {
            throw new FormulaException(source, "an expression is empty");
        }
        Set<String> found = new LinkedHashSet<>();
        Matcher matcher = TOKEN.matcher(trimmed);
        while (matcher.find()) {
            found.add(matcher.group(1));
        }
        return new Formula(trimmed, found);
    }

    public static Formula constant(double value) {
        return of(Expressions.format(value));
    }

    public String source() {
        return source;
    }

    public Set<String> tokens() {
        return tokens;
    }

    public void validate() {
        evaluateWith(substitute(name -> OptionalDouble.of(1.0), PROBE));
    }

    public double evaluate(Variables variables) {
        Objects.requireNonNull(variables, "variables");
        return evaluateWith(substitute(variables, "0"));
    }

    private double evaluateWith(String expanded) {
        double value;
        try {
            value = Expressions.evaluateNumber(expanded);
        } catch (ExpressionException malformed) {
            String reason = malformed.getMessage();
            throw new FormulaException(source, reason == null ? "the expression is not arithmetic" : reason, malformed);
        }
        if (!Double.isFinite(value)) {
            throw new FormulaException(source, "an expression evaluated to " + value);
        }
        return value;
    }

    private String substitute(Variables variables, String unknown) {
        Matcher matcher = TOKEN.matcher(source);
        StringBuilder out = new StringBuilder(source.length());
        while (matcher.find()) {
            OptionalDouble found = variables.valueOf(matcher.group(1));
            String replacement;
            if (found.isEmpty()) {
                replacement = unknown;
            } else {
                double value = found.getAsDouble();
                if (!Double.isFinite(value)) {
                    throw new FormulaException(source, "the token " + matcher.group(1) + " answered " + value);
                }
                replacement = value < 0 ? "(" + Expressions.format(value) + ")" : Expressions.format(value);
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Formula formula && source.equals(formula.source);
    }

    @Override
    public int hashCode() {
        return source.hashCode();
    }

    @Override
    public String toString() {
        return source;
    }
}
