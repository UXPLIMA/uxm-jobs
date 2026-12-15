package com.uxplima.jobs.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.application.port.PlayerNodes;
import com.uxplima.jobs.application.port.RewardActions;
import com.uxplima.jobs.application.port.ShopCatalogue;
import com.uxplima.jobs.domain.PlayerJobs;
import com.uxplima.jobs.domain.ShopEntry;

public final class BuyFromShop {

    private final ShopCatalogue shop;
    private final JobCatalogue jobs;
    private final EmploymentRepository repository;
    private final PlayerNodes nodes;
    private final RewardActions rewards;

    public BuyFromShop(
            ShopCatalogue shop,
            JobCatalogue jobs,
            EmploymentRepository repository,
            PlayerNodes nodes,
            RewardActions rewards) {
        this.shop = Objects.requireNonNull(shop, "shop");
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.nodes = Objects.requireNonNull(nodes, "nodes");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
    }

    public sealed interface Outcome {

        record Bought(ShopEntry entry, double cost, double left) implements Outcome {}

        record UnknownEntry(String wanted) implements Outcome {}

        record NotReached(ShopEntry entry) implements Outcome {}

        record NotEnoughPoints(ShopEntry entry, double cost, double held) implements Outcome {}
    }

    public List<ShopEntry> visibleTo(UUID player) {
        Objects.requireNonNull(player, "player");
        PlayerJobs held = repository.of(player);
        return shop.all().stream().filter(entry -> canSee(player, entry, held)).toList();
    }

    public Outcome buy(UUID player, String wanted) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(wanted, "wanted");
        Optional<ShopEntry> found = shop.byId(wanted.toLowerCase(java.util.Locale.ROOT));
        if (found.isEmpty()) {
            return new Outcome.UnknownEntry(wanted);
        }
        ShopEntry entry = found.get();
        PlayerJobs held = repository.of(player);
        if (!canSee(player, entry, held)) {
            return new Outcome.NotReached(entry);
        }
        if (held.points() < entry.cost()) {
            return new Outcome.NotEnoughPoints(entry, entry.cost(), held.points());
        }

        double left = held.points() - entry.cost();
        repository.save(player, held.withPoints(left));
        rewards.run(player, entry.actions(), Map.of("entry", entry.id(), "cost", String.valueOf(entry.cost())));
        return new Outcome.Bought(entry, entry.cost(), left);
    }

    private boolean canSee(UUID player, ShopEntry entry, PlayerJobs held) {
        if (entry.hasPermission() && !nodes.has(player, entry.permission())) {
            return false;
        }
        return entry.reachedBy(held, jobs.asMap());
    }
}
