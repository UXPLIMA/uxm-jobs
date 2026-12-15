package com.uxplima.jobs.application.port;

import java.util.List;

import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.ZoneBlock;

public interface ZoneBlocks {

    void owe(ZoneBlock block);

    List<ZoneBlock> due(long nowMillis, int limit);

    void settled(BlockRef block);

    int forgetZone(String zone);
}
