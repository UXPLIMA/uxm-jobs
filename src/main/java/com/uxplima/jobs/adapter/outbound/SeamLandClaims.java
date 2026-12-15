package com.uxplima.jobs.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.jobs.application.port.LandClaims;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.uxmlib.claim.ClaimProvider;
import com.uxplima.uxmlib.claim.ClaimWorld;

public final class SeamLandClaims implements LandClaims {

    private final ClaimProvider provider;
    private final Server server;
    private final boolean enabled;

    public SeamLandClaims(ClaimProvider provider, Server server, boolean enabled) {
        this.provider = Objects.requireNonNull(provider, "provider");
        this.server = Objects.requireNonNull(server, "server");
        this.enabled = enabled;
    }

    @Override
    public Verdict at(UUID player, BlockRef block) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(block, "block");
        if (!enabled || !provider.active()) {
            return Verdict.UNCLAIMED;
        }
        World world = server.getWorld(block.world());
        if (world == null) {
            return Verdict.UNCLAIMED;
        }
        try {
            Optional<ClaimProvider.ClaimLookup> claim = provider.claimAt(ClaimWorld.of(world), block.x(), block.z());
            if (claim.isEmpty()) {
                return Verdict.UNCLAIMED;
            }
            return claim.get().isTrusted(player) ? Verdict.OWN : Verdict.FOREIGN;
        } catch (RuntimeException providerFailed) {
            return Verdict.UNCLAIMED;
        }
    }
}
