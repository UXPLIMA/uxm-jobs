package com.uxplima.jobs.application.port;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface RewardActions {

    boolean allows(UUID player, List<String> requirements, Map<String, String> placeholders);

    void run(UUID player, List<String> actions, Map<String, String> placeholders);

    boolean affordable(UUID player, List<String> actions, Map<String, String> placeholders);
}
