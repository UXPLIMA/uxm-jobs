package com.uxplima.jobs.application.port;

import java.util.List;
import java.util.UUID;

import com.uxplima.jobs.domain.Booster;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.JobId;

public interface BoosterSource {

    List<Booster> liveFor(UUID player, JobId job, Currency currency, long nowMillis);
}
