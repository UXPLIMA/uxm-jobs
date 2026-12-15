package com.uxplima.jobs.application.port;

import java.util.Map;
import java.util.UUID;

import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.PlayerJobs;

public interface EmploymentRepository {

    PlayerJobs of(UUID player);

    void save(UUID player, PlayerJobs jobs);

    Map<JobId, Integer> seatsTaken();

    java.util.List<LeaderboardRow> top(JobId job, int limit);

    java.util.List<JobExperience> topOverallRows(int limit);

    void erase(UUID player);

    record LeaderboardRow(UUID player, String name, int level, double experience) {}

    record JobExperience(UUID player, String name, JobId job, double experience) {}
}
