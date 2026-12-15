package com.uxplima.jobs.application.port;

import java.util.Collection;
import java.util.Optional;

import com.uxplima.jobs.domain.Contract;
import com.uxplima.jobs.domain.JobId;

public interface ContractCatalogue {

    Optional<Contract> byId(String id);

    Collection<Contract> all();

    Collection<Contract> forJob(JobId job);
}
