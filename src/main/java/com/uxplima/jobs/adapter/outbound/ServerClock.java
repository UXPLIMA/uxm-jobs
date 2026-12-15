package com.uxplima.jobs.adapter.outbound;

import java.time.ZoneId;
import java.time.ZonedDateTime;

import com.uxplima.jobs.application.port.Clock;

public final class ServerClock implements Clock {

    @Override
    public long millis() {
        return System.currentTimeMillis();
    }

    @Override
    public ZonedDateTime now() {
        return ZonedDateTime.now(ZoneId.systemDefault());
    }
}
