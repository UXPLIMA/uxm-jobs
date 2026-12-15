package com.uxplima.jobs.adapter.outbound;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.function.Function;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

import com.uxplima.uxmlib.condition.OperandResolver;
import org.jspecify.annotations.Nullable;

public final class SkillLevels {

    public static final String MARK = "uxmskills:levels:1:";

    public static final String PREFIX = "%uxmskills_level_";

    private SkillLevels() {}

    public static OperandResolver resolving(OperandResolver next) {
        Objects.requireNonNull(next, "next");
        return (player, template) -> {
            OptionalDouble level = levelIn(player, template);
            return level.isPresent() ? trimmed(level.getAsDouble()) : next.resolve(player, template);
        };
    }

    public static OptionalDouble levelOf(UUID player, String skill) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(skill, "skill");
        Function<Object[], Object> service = registration();
        if (service == null) {
            return OptionalDouble.empty();
        }
        try {
            Object answer = service.apply(new Object[] {"level-of", player, skill.toLowerCase(Locale.ROOT)});
            return answer instanceof Number number ? OptionalDouble.of(number.doubleValue()) : OptionalDouble.empty();
        } catch (RuntimeException theirDefect) {
            return OptionalDouble.empty();
        }
    }

    public static boolean present() {
        return registration() != null;
    }

    private static OptionalDouble levelIn(@Nullable Player player, String template) {
        if (player == null) {
            return OptionalDouble.empty();
        }
        String lower = template.trim().toLowerCase(Locale.ROOT);
        if (!lower.startsWith(PREFIX) || !lower.endsWith("%")) {
            return OptionalDouble.empty();
        }
        String skill = lower.substring(PREFIX.length(), lower.length() - 1);
        return skill.isBlank() ? OptionalDouble.empty() : levelOf(player.getUniqueId(), skill);
    }

    private static String trimmed(double value) {
        return value == Math.floor(value) && Double.isFinite(value)
                ? String.valueOf((long) value)
                : String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    private static @Nullable Function<Object[], Object> registration() {
        List<RegisteredServiceProvider<Function<Object[], Object>>> all =
                (List<RegisteredServiceProvider<Function<Object[], Object>>>)
                        (List<?>) List.copyOf(Bukkit.getServicesManager().getRegistrations(Function.class));
        for (RegisteredServiceProvider<Function<Object[], Object>> registered : all) {
            if (registered.getProvider().toString().toLowerCase(Locale.ROOT).startsWith(MARK)) {
                return registered.getProvider();
            }
        }
        return null;
    }
}
