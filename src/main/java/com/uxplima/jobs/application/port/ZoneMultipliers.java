package com.uxplima.jobs.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.Currency;

public interface ZoneMultipliers {

    double at(UUID player, BlockRef block, Currency currency);

    Optional<String> nameAt(UUID player, BlockRef block);
}
