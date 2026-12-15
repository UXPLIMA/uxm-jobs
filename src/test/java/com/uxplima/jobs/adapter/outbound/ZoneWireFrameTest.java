package com.uxplima.jobs.adapter.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.jobs.domain.Cuboid;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class ZoneWireFrameTest {

    private final UUID id = UUID.randomUUID();
    private final Player viewer = proxy(Player.class, (method, args) -> switch (method) {
        case "getUniqueId" -> id;
        case "isOnline" -> true;
        default -> null;
    });
    private final Server server = proxy(Server.class, (method, args) -> switch (method) {
        case "getPlayer" -> id.equals(args[0]) ? viewer : null;
        default -> null;
    });
    private final List<Consumer<TaskHandle>> timers = new ArrayList<>();
    private final Scheduler scheduler = proxy(Scheduler.class, (method, args) -> {
        if (!method.equals("entityTimer")) {
            throw new UnsupportedOperationException(method);
        }
        @SuppressWarnings("unchecked")
        Consumer<TaskHandle> task = (Consumer<TaskHandle>) args[3];
        timers.add(task);
        return new Handle();
    });
    private Optional<Cuboid> box = Optional.of(new Cuboid("world", 0, 0, 0, 4, 4, 4));
    private final ZoneWireFrame frame = new ZoneWireFrame(
            scheduler, server, viewer -> box, () -> new PluginSettings.Frame(true, 250, 0.5, 64, "#4ecca3", 1.0f));

    private void runLatest() {
        timers.get(timers.size() - 1).accept(new Handle());
    }

    @Test
    void aSecondAskWhileDrawingStartsNothingNew() {
        frame.follow(viewer);
        frame.follow(viewer);

        assertThat(timers).hasSize(1);
    }

    @Test
    void aFrameThatStoppedOnItsOwnStartsAgainOnTheNextAsk() {
        frame.follow(viewer);
        box = Optional.empty();
        runLatest();

        box = Optional.of(new Cuboid("world", 0, 0, 0, 2, 2, 2));
        frame.follow(viewer);

        assertThat(timers).hasSize(2);
    }

    private interface Answer {
        @Nullable Object answer(String method, @Nullable Object[] args);
    }

    private static <T> T proxy(Class<T> type, Answer answer) {
        return type.cast(Proxy.newProxyInstance(
                ZoneWireFrameTest.class.getClassLoader(), new Class<?>[] {type}, (self, method, args) -> {
                    return switch (method.getName()) {
                        case "hashCode" -> System.identityHashCode(self);
                        case "equals" -> self == args[0];
                        case "toString" -> type.getSimpleName();
                        default -> answer.answer(method.getName(), args == null ? new Object[0] : args);
                    };
                }));
    }

    private static final class Handle implements TaskHandle {
        private boolean cancelled;

        @Override
        public void cancel() {
            cancelled = true;
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }
    }
}
