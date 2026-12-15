package com.uxplima.jobs.adapter.outbound.economy;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmlib.scheduler.Scheduler;
import org.slf4j.Logger;

public interface PlayerThread {

    <T> T call(UUID player, Function<Player, T> work, T fallback);

    static PlayerThread of(Server server, Scheduler scheduler, Logger logger) {
        return new ServerPlayerThread(server, scheduler, logger);
    }

    static PlayerThread none() {
        return new PlayerThread() {

            @Override
            public <T> T call(UUID player, Function<Player, T> work, T fallback) {
                Objects.requireNonNull(player, "player");
                Objects.requireNonNull(work, "work");
                return fallback;
            }
        };
    }

    final class ServerPlayerThread implements PlayerThread {

        private static final long HOP_TIMEOUT_SECONDS = 5;

        private final Server server;
        private final Scheduler scheduler;
        private final Logger logger;

        private ServerPlayerThread(Server server, Scheduler scheduler, Logger logger) {
            this.server = Objects.requireNonNull(server, "server");
            this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
            this.logger = Objects.requireNonNull(logger, "logger");
        }

        @Override
        public <T> T call(UUID player, Function<Player, T> work, T fallback) {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(work, "work");
            Player online = server.getPlayer(player);
            if (online == null) {
                return fallback;
            }
            if (server.isOwnedByCurrentRegion(online)) {
                return work.apply(online);
            }
            CompletableFuture<T> answer = new CompletableFuture<>();
            scheduler.entity(online, () -> {
                try {
                    answer.complete(work.apply(online));
                } catch (RuntimeException failed) {
                    answer.completeExceptionally(failed);
                }
            });
            return waitFor(answer, player, fallback);
        }

        private <T> T waitFor(CompletableFuture<T> answer, UUID player, T fallback) {
            try {
                return answer.get(HOP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return fallback;
            } catch (ExecutionException | TimeoutException failed) {
                logger.warn(
                        "Work for {} could not reach their own thread in time, so nothing was charged.",
                        player,
                        failed);
                return fallback;
            }
        }
    }
}
