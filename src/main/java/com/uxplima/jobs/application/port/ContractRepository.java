package com.uxplima.jobs.application.port;

import java.util.Map;
import java.util.UUID;

import com.uxplima.jobs.domain.SignedContract;

public interface ContractRepository {

    Map<String, SignedContract> of(UUID player);

    void save(UUID player, Map<String, SignedContract> contracts);

    Map<String, Integer> slotsTaken();
}
