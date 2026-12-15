package com.uxplima.jobs.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.JobSign;

public interface SignRepository {

    List<JobSign> all();

    Optional<JobSign> at(BlockRef block);

    void save(JobSign sign);

    boolean remove(BlockRef block);
}
