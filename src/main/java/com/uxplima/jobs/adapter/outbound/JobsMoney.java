package com.uxplima.jobs.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;

import com.uxplima.jobs.adapter.outbound.economy.JobsWallet;
import com.uxplima.jobs.adapter.outbound.economy.PlayerThread;
import com.uxplima.jobs.application.port.Wallet;
import com.uxplima.uxmlib.hook.economy.EconomyBridge;
import org.slf4j.Logger;

public final class JobsMoney implements Wallet {

    private final EconomyBridge bridge;
    private final Server server;
    private final Logger logger;
    private final Supplier<PluginSettings.ServerAccount> account;
    private final JobsWallet wallet;
    private final PlayerThread thread;

    private volatile Chargeable chargeable = new Chargeable("", false);

    public JobsMoney(
            EconomyBridge bridge,
            Server server,
            Logger logger,
            Supplier<PluginSettings.ServerAccount> account,
            JobsWallet wallet,
            PlayerThread thread) {
        this.bridge = Objects.requireNonNull(bridge, "bridge");
        this.server = Objects.requireNonNull(server, "server");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.account = Objects.requireNonNull(account, "account");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.thread = Objects.requireNonNull(thread, "thread");
    }

    public void chargeIn(List<String> preference) {
        Objects.requireNonNull(preference, "preference");
        List<String> named = new ArrayList<>();
        for (String currency : preference) {
            String trimmed = currency.strip();
            if (!trimmed.isEmpty()) {
                named.add(trimmed);
            }
        }
        this.chargeable = settle(named);
    }

    private Chargeable settle(List<String> named) {
        if (named.isEmpty()) {
            logger.warn("config.conf economy.currency names nothing, so a job fee, a leave cost and a contract"
                    + " price cost nothing on this server. Name a backend there to charge for them.");
            return new Chargeable("", false);
        }
        List<String> passedOver = new ArrayList<>();
        for (String currency : named) {
            Optional<String> problem = wallet.problemInCurrency(currency);
            if (problem.isEmpty()) {
                sayWhatWasPassedOver(currency, passedOver);
                return new Chargeable(currency, true);
            }
            passedOver.add(currency + " " + problem.get());
        }
        logger.warn(
                "config.conf economy.currency names no backend this server has:{}{}Until one of them is here,"
                        + " a cost that names no currency of its own is refused and the player is told, and"
                        + " nothing is given away for want of an economy. Name a backend this server runs,"
                        + " such as exp or levels, which are the player's own experience and need no other"
                        + " plugin.",
                listed(passedOver),
                System.lineSeparator());
        return new Chargeable(named.getFirst(), false);
    }

    private void sayWhatWasPassedOver(String chosen, List<String> passedOver) {
        if (passedOver.isEmpty()) {
            return;
        }
        logger.warn(
                "config.conf economy.currency is answered by {}, because the names written before it are not"
                        + " on this server:{}{}A cost that names no currency of its own is taken in {} until"
                        + " one of them is installed.",
                chosen,
                listed(passedOver),
                System.lineSeparator(),
                chosen);
    }

    private static String listed(List<String> problems) {
        StringBuilder said = new StringBuilder();
        for (String problem : problems) {
            said.append(System.lineSeparator()).append("  ").append(problem);
        }
        return said.toString();
    }

    @Override
    public boolean available() {
        return chargeable.present();
    }

    @Override
    public double pay(UUID player, double amount) {
        Objects.requireNonNull(player, "player");
        if (!bridge.isPresent() || amount <= 0) {
            return 0;
        }
        double payable = drawFromTheServerAccount(amount);
        if (payable <= 0) {
            return 0;
        }
        return bridge.deposit(server.getOfflinePlayer(player), payable) ? payable : 0;
    }

    @Override
    public boolean charge(UUID player, String currency, double amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(currency, "currency");
        if (amount <= 0) {
            return true;
        }
        Chargeable settled = chargeable;
        String named = settled.nameOf(currency);
        if (settled.isFree(currency)) {
            return true;
        }
        return thread.call(player, online -> wallet.withdraw(online, named, amount), false);
    }

    @Override
    public double balance(UUID player, String currency) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(currency, "currency");
        Chargeable settled = chargeable;
        if (settled.isFree(currency)) {
            return 0;
        }
        String named = settled.nameOf(currency);
        return thread.call(player, online -> wallet.balance(online, named), 0.0);
    }

    @Override
    public boolean canAfford(UUID player, String currency, double amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(currency, "currency");
        if (amount <= 0) {
            return true;
        }
        Chargeable settled = chargeable;
        String named = settled.nameOf(currency);
        if (settled.isFree(currency)) {
            return true;
        }
        return thread.call(player, online -> wallet.canAfford(online, named, amount), false);
    }

    private double drawFromTheServerAccount(double amount) {
        PluginSettings.ServerAccount settings = account.get();
        if (!settings.enabled() || settings.holder().isBlank()) {
            return amount;
        }
        Optional<OfflinePlayer> holder = holderOf(settings.holder());
        if (holder.isEmpty()) {
            logger.warn("The server account holder {} is not a player this server knows", settings.holder());
            return 0;
        }
        double available = bridge.balance(holder.get());
        double payable = settings.payWhatIsLeft() ? Math.min(amount, available) : amount;
        if (payable <= 0 || !bridge.withdraw(holder.get(), payable)) {
            return 0;
        }
        return payable;
    }

    private Optional<OfflinePlayer> holderOf(String written) {
        try {
            return Optional.of(server.getOfflinePlayer(UUID.fromString(written)));
        } catch (IllegalArgumentException notAUuid) {
            OfflinePlayer named = server.getOfflinePlayerIfCached(written);
            return Optional.ofNullable(named);
        }
    }

    public boolean serverAccountIsEmpty() {
        PluginSettings.ServerAccount settings = account.get();
        if (!settings.enabled() || settings.holder().isBlank() || !bridge.isPresent()) {
            return false;
        }
        return holderOf(settings.holder())
                .map(holder -> bridge.balance(holder) <= 0)
                .orElse(true);
    }

    private record Chargeable(String currency, boolean present) {

        String nameOf(String written) {
            return written.isBlank() ? currency : written;
        }

        boolean isFree(String written) {
            return written.isBlank() && currency.isEmpty();
        }
    }
}
