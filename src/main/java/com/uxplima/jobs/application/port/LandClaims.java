package com.uxplima.jobs.application.port;

import java.util.UUID;

import com.uxplima.jobs.domain.BlockRef;

public interface LandClaims {

    enum Verdict {
        UNCLAIMED,
        OWN,
        FOREIGN
    }

    Verdict at(UUID player, BlockRef block);
}
