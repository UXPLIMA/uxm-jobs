package com.uxplima.jobs.domain;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record Shift(Map<DayOfWeek, List<Window>> hours) {

    public static final Shift ALWAYS = new Shift(Map.of());

    public Shift {
        Objects.requireNonNull(hours, "hours");
        Map<DayOfWeek, List<Window>> copy = new EnumMap<>(DayOfWeek.class);
        hours.forEach((day, windows) -> copy.put(day, List.copyOf(windows)));
        hours = Map.copyOf(copy);
    }

    public boolean isWorking(ZonedDateTime now) {
        Objects.requireNonNull(now, "now");
        if (hours.isEmpty()) {
            return true;
        }
        LocalTime time = now.toLocalTime();
        for (Window window : hours.getOrDefault(now.getDayOfWeek(), List.of())) {
            if (window.holds(time)) {
                return true;
            }
        }
        for (Window window : hours.getOrDefault(now.minusDays(1).getDayOfWeek(), List.of())) {
            if (window.wrapsMidnight() && window.holds(time)) {
                return true;
            }
        }
        return false;
    }

    public boolean isAlwaysOn() {
        return hours.isEmpty();
    }

    public record Window(LocalTime start, LocalTime end) {

        public Window {
            Objects.requireNonNull(start, "start");
            Objects.requireNonNull(end, "end");
            if (start.equals(end)) {
                throw new IllegalArgumentException("a shift window starts and ends at the same time: " + start);
            }
        }

        public boolean holds(LocalTime time) {
            Objects.requireNonNull(time, "time");
            if (wrapsMidnight()) {
                return !time.isBefore(start) || time.isBefore(end);
            }
            return !time.isBefore(start) && time.isBefore(end);
        }

        public boolean wrapsMidnight() {
            return end.isBefore(start);
        }
    }
}
