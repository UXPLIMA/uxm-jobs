package com.uxplima.jobs.application.port;

import java.util.List;
import java.util.UUID;

public interface PlayerNodes {

    List<Double> numbersUnder(UUID player, String prefix);

    boolean has(UUID player, String node);

    List<String> heldOf(UUID player, java.util.Collection<String> nodes);
}
