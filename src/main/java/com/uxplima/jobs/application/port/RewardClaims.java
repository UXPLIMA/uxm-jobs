package com.uxplima.jobs.application.port;

import java.util.UUID;

import com.uxplima.jobs.domain.JobId;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface RewardClaims {

    boolean claimed(UUID player, JobId job, int level);

    boolean claim(UUID player, JobId job, int level);
}
