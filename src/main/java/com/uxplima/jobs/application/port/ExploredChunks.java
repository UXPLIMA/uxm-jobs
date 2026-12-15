package com.uxplima.jobs.application.port;

import java.util.OptionalInt;
import java.util.UUID;

public interface ExploredChunks {

    OptionalInt visit(UUID player, String world, int chunkX, int chunkZ, long nowMillis);

    int pruneBefore(long millis);

    int trimTo(int rows);
}
