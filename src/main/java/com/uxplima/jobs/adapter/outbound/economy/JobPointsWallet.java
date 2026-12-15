package com.uxplima.jobs.adapter.outbound.economy;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.entity.Player;

import com.uxplima.uxmlib.condition.Wallet;
import org.jspecify.annotations.Nullable;

public final class JobPointsWallet implements Wallet {

    public interface Account {

        double balanceOf(UUID player);

        boolean spend(UUID player, double amount);

        boolean give(UUID player, double amount);
    }

    private volatile @Nullable Account account;

    public void attach(Account records) {
        this.account = Objects.requireNonNull(records, "records");
    }

    @Override
    public double balance(@Nullable Player player, String currency) {
        Objects.requireNonNull(currency, "currency");
        Account records = account;
        if (player == null || records == null) {
            return 0;
        }
        return records.balanceOf(player.getUniqueId());
    }

    @Override
    public boolean withdraw(@Nullable Player player, String currency, double amount) {
        Objects.requireNonNull(currency, "currency");
        if (amount <= 0) {
            return true;
        }
        Account records = account;
        if (player == null || records == null) {
            return false;
        }
        return records.spend(player.getUniqueId(), amount);
    }

    @Override
    public boolean deposit(@Nullable Player player, String currency, double amount) {
        Objects.requireNonNull(currency, "currency");
        if (amount <= 0) {
            return true;
        }
        Account records = account;
        if (player == null || records == null) {
            return false;
        }
        return records.give(player.getUniqueId(), amount);
    }
}
