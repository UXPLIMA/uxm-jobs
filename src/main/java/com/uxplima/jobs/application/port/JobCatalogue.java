package com.uxplima.jobs.application.port;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;

public interface JobCatalogue {

    Optional<Job> byId(JobId id);

    Collection<Job> all();

    Map<JobId, Job> asMap();
}
