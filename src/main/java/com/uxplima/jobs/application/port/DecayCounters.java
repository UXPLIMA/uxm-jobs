package com.uxplima.jobs.application.port;

import java.util.UUID;

import com.uxplima.jobs.domain.DecayCounter;
import com.uxplima.jobs.domain.RegionKey;

public interface DecayCounters {

    DecayCounter of(UUID player, String target, RegionKey region);

    void save(UUID player, String target, RegionKey region, DecayCounter counter);

    int pruneBefore(long millis);
}
