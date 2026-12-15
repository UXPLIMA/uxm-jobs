package com.uxplima.jobs.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.jobs.domain.ShopEntry;

public interface ShopCatalogue {

    Optional<ShopEntry> byId(String id);

    List<ShopEntry> all();
}
