package com.uxplima.jobs.domain;

public final class FormulaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String source;

    public FormulaException(String source, String reason) {
        super(reason + " in: " + source);
        this.source = source;
    }

    public FormulaException(String source, String reason, Throwable cause) {
        super(reason + " in: " + source, cause);
        this.source = source;
    }

    public String source() {
        return source;
    }
}
