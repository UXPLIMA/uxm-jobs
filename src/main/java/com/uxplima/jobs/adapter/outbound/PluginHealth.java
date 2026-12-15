package com.uxplima.jobs.adapter.outbound;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthResult;

public final class PluginHealth {

    private PluginHealth() {}

    public static HealthCheck storage(BooleanSupplier answers, Supplier<String> where) {
        return check(
                "storage",
                () -> answers.getAsBoolean()
                        ? HealthResult.ok(where.get())
                        : HealthResult.fail("the storage did not answer: nobody can join a job or be paid"));
    }

    public static HealthCheck jobs(IntSupplier read) {
        return check("jobs", () -> {
            int found = read.getAsInt();
            return found == 0
                    ? HealthResult.fail("no job was read: there is nothing on this server to join")
                    : HealthResult.ok(found + " jobs read");
        });
    }

    public static HealthCheck currencies(Supplier<List<String>> answering, Supplier<List<String>> absent) {
        return check("currencies", () -> {
            List<String> found = answering.get();
            List<String> missing = absent.get();
            String notHere = missing.isEmpty() ? "" : "; not on this server: " + String.join(", ", missing);
            return found.isEmpty()
                    ? HealthResult.warn("no economy answered: a job that pays money pays nothing" + notHere)
                    : HealthResult.ok(String.join(", ", found) + notHere);
        });
    }

    public static HealthCheck zones(BooleanSupplier enabled, IntSupplier drawn) {
        return check("zones", () -> {
            if (!enabled.getAsBoolean()) {
                return HealthResult.ok("zones are switched off, so work pays the same everywhere");
            }
            int found = drawn.getAsInt();
            return found == 0
                    ? HealthResult.warn("zones are on and none is drawn: the work pays the plain rate everywhere")
                    : HealthResult.ok(found + " zones drawn");
        });
    }

    public static HealthCheck windows(java.util.function.IntSupplier read) {
        return check("windows", () -> {
            int count = read.getAsInt();
            return count == 0
                    ? HealthResult.fail("no window was read: nothing this plugin draws can open")
                    : HealthResult.ok(count + " read");
        });
    }

    public static HealthCheck placeholders(java.util.function.BooleanSupplier published) {
        return check(
                "placeholders",
                () -> published.getAsBoolean()
                        ? HealthResult.ok("published")
                        : HealthResult.warn("PlaceholderAPI is not on this server, so our placeholders publish"
                                + " nothing: every other part of the plugin works"));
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
