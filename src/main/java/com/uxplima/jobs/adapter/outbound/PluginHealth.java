package com.uxplima.jobs.adapter.outbound;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.uxplima.jobs.application.message.Keys;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthResult;

public final class PluginHealth {

    private PluginHealth() {}

    public static HealthCheck storage(BooleanSupplier answers, Supplier<String> where) {
        return check(
                "storage",
                () -> answers.getAsBoolean()
                        ? HealthResult.ok(Keys.DOCTOR_STORAGE_ANSWERED, "where", where.get())
                        : HealthResult.fail(Keys.DOCTOR_STORAGE_SILENT));
    }

    public static HealthCheck jobs(IntSupplier read) {
        return check("jobs", () -> {
            int found = read.getAsInt();
            return found == 0
                    ? HealthResult.fail(Keys.DOCTOR_JOBS_NONE)
                    : HealthResult.ok(Keys.DOCTOR_JOBS_READ, "found", found);
        });
    }

    public static HealthCheck currencies(Supplier<List<String>> answering, Supplier<List<String>> absent) {
        return check("currencies", () -> {
            List<String> found = answering.get();
            List<String> missing = absent.get();
            if (found.isEmpty()) {
                return missing.isEmpty()
                        ? HealthResult.warn(Keys.DOCTOR_CURRENCIES_NONE)
                        : HealthResult.warn(Keys.DOCTOR_CURRENCIES_NONE_MISSING, "missing", String.join(", ", missing));
            }
            String here = String.join(", ", found);
            return missing.isEmpty()
                    ? HealthResult.ok(Keys.DOCTOR_CURRENCIES_FOUND, "found", here)
                    : HealthResult.ok(
                            Keys.DOCTOR_CURRENCIES_FOUND_MISSING, "found", here, "missing", String.join(", ", missing));
        });
    }

    public static HealthCheck zones(BooleanSupplier enabled, IntSupplier drawn) {
        return check("zones", () -> {
            if (!enabled.getAsBoolean()) {
                return HealthResult.ok(Keys.DOCTOR_ZONES_OFF);
            }
            int found = drawn.getAsInt();
            return found == 0
                    ? HealthResult.warn(Keys.DOCTOR_ZONES_NONE)
                    : HealthResult.ok(Keys.DOCTOR_ZONES_DRAWN, "found", found);
        });
    }

    public static HealthCheck windows(java.util.function.IntSupplier read) {
        return check("windows", () -> {
            int count = read.getAsInt();
            return count == 0
                    ? HealthResult.fail(Keys.DOCTOR_WINDOWS_NONE)
                    : HealthResult.ok(Keys.DOCTOR_WINDOWS_READ, "count", count);
        });
    }

    public static HealthCheck placeholders(java.util.function.BooleanSupplier published) {
        return check(
                "placeholders",
                () -> published.getAsBoolean()
                        ? HealthResult.ok(Keys.DOCTOR_PLACEHOLDERS_PUBLISHED)
                        : HealthResult.warn(Keys.DOCTOR_PLACEHOLDERS_ABSENT));
    }

    private static HealthCheck check(String name, Supplier<HealthResult> answer) {
        return new HealthCheck() {

            @Override
            public String name() {
                return name;
            }

            @Override
            public HealthResult check() {
                return answer.get();
            }
        };
    }
}
