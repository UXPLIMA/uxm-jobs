package com.uxplima.jobs.application.port;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public interface KnownPlayers {

    record Known(UUID player, String name) {
        public Known {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(name, "name");
        }
    }

    Optional<Known> named(String name);
}
