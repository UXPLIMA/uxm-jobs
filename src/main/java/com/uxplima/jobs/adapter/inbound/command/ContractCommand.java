package com.uxplima.jobs.adapter.inbound.command;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.jobs.adapter.inbound.gui.ContractMenus;
import com.uxplima.jobs.adapter.inbound.gui.JobDialogs;
import com.uxplima.jobs.adapter.outbound.PaymentFeedback;
import com.uxplima.jobs.application.SignContract;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.ContractCatalogue;
import com.uxplima.jobs.application.port.ContractRepository;
import com.uxplima.jobs.domain.Contract;
import com.uxplima.jobs.domain.SignedContract;
import com.uxplima.jobs.domain.Variables;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(
        value = ContractCommand.KEY,
        fallbackName = "contracts",
        description = "The contracts you may sign and the ones you have")
public final class ContractCommand {

    public static final String KEY = "contracts";

    private static final long HOUR_MILLIS = 3_600_000L;

    private final ContractCatalogue catalogue;
    private final ContractRepository repository;
    private final SignContract contracts;
    private final Messages messages;
    private final Clock clock;
    private final ContractMenus menus;
    private final JobDialogs dialogs;

    public ContractCommand(
            ContractCatalogue catalogue,
            ContractRepository repository,
            SignContract contracts,
            Messages messages,
            Clock clock,
            ContractMenus menus,
            JobDialogs dialogs) {
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.contracts = Objects.requireNonNull(contracts, "contracts");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.dialogs = Objects.requireNonNull(dialogs, "dialogs");
    }

    @FromConfig(
            value = "menu",
            fallbackName = "menu",
            description = "The window: choose a contract, and manage the one you signed")
    @PlayerOnly
    public void menu(Sender sender) {
        menus.openOffered(player(sender));
    }

    @Subcommand("")
    @PlayerOnly
    public void offered(Sender sender) {
        Player player = player(sender);
        if (catalogue.all().isEmpty()) {
            messages.send(player, Keys.CONTRACT_NONE_OFFERED);
            return;
        }
        messages.send(player, Keys.CONTRACT_LIST_HEADER);
        for (Contract contract : catalogue.all()) {
            messages.send(
                    player,
                    Keys.CONTRACT_LINE,
                    Text.placeholder("contract", contract.nameIn(languageOf(player))),
                    Text.placeholder("job", contract.job().value()),
                    Text.placeholder(
                            "cost", PaymentFeedback.format(contract.cost().evaluate(Variables.NONE))));
        }
    }

    @FromConfig(
            value = "mine",
            fallbackName = "mine",
            description = "What this player has signed, and how far through each one they are")
    @PlayerOnly
    public void mine(Sender sender) {
        Player player = player(sender);
        Map<String, SignedContract> held = repository.of(player.getUniqueId());
        long now = clock.millis();
        boolean any = false;
        for (SignedContract signature : held.values()) {
            if (!signature.isLive(now)) {
                continue;
            }
            any = true;
            messages.send(
                    player,
                    Keys.CONTRACT_HELD_LINE,
                    Text.placeholder("contract", nameOf(player, signature)),
                    Text.placeholder("points", PaymentFeedback.format(signature.points())),
                    Text.placeholder("goal", PaymentFeedback.format(signature.promotionGoal())),
                    Text.placeholder(
                            "hours", String.valueOf(Math.max(0, (signature.expiresAtMillis() - now) / HOUR_MILLIS))));
        }
        if (!any) {
            messages.send(player, Keys.CONTRACT_LIST_EMPTY);
        }
    }

    @FromConfig(value = "sign", fallbackName = "sign", description = "Sign one")
    @PlayerOnly
    public void sign(Sender sender, @Arg("contract") @SuggestUsing(ContractSuggestions.KEY) String contract) {
        Player player = player(sender);
        Optional<Contract> found = catalogue.byId(contract.trim().toLowerCase(Locale.ROOT));
        if (found.isEmpty() || !dialogs.available()) {
            report(player, contracts.sign(player.getUniqueId(), contract));
            return;
        }
        dialogs.confirmContract(
                player,
                found.get().nameIn(languageOf(player)),
                PaymentFeedback.format(found.get().cost().evaluate(Variables.NONE)),
                () -> report(player, contracts.sign(player.getUniqueId(), contract)));
    }

    @FromConfig(value = "cancel", fallbackName = "cancel", description = "Walk away from one")
    @PlayerOnly
    public void cancel(Sender sender, @Arg("contract") @SuggestUsing(ContractSuggestions.KEY) String contract) {
        Player player = player(sender);
        report(player, contracts.cancel(player.getUniqueId(), contract));
    }

    @FromConfig(
            value = "shift",
            fallbackName = "shift",
            description = "Whether the working hours of a signed contract are open right now")
    @PlayerOnly
    public void shift(Sender sender) {
        Player player = player(sender);
        long now = clock.millis();
        for (SignedContract signature : repository.of(player.getUniqueId()).values()) {
            if (!signature.isLive(now)) {
                continue;
            }
            catalogue
                    .byId(signature.contractId())
                    .ifPresent(contract -> messages.send(
                            player,
                            contract.shift().isWorking(clock.now())
                                    ? Keys.CONTRACT_IN_SHIFT
                                    : Keys.CONTRACT_OUT_OF_SHIFT,
                            Text.placeholder("contract", contract.nameIn(languageOf(player)))));
        }
    }

    private void report(Player player, SignContract.Outcome outcome) {
        String language = languageOf(player);
        switch (outcome) {
            case SignContract.Outcome.Signed signed ->
                messages.send(
                        player,
                        Keys.CONTRACT_SIGNED,
                        Text.placeholder("contract", signed.contract().nameIn(language)),
                        Text.placeholder("cost", PaymentFeedback.format(signed.cost())),
                        Text.placeholder(
                                "hours", String.valueOf(signed.contract().durationMillis() / HOUR_MILLIS)));
            case SignContract.Outcome.UnknownContract unknown ->
                messages.send(player, Keys.CONTRACT_UNKNOWN, Text.placeholder("input", unknown.wanted()));
            case SignContract.Outcome.AlreadySigned already ->
                messages.send(
                        player,
                        Keys.CONTRACT_ALREADY_SIGNED,
                        Text.placeholder("contract", already.contract().nameIn(language)));
            case SignContract.Outcome.NotInTheJob wrongJob ->
                messages.send(
                        player,
                        Keys.CONTRACT_WRONG_JOB,
                        Text.placeholder("contract", wrongJob.contract().nameIn(language)),
                        Text.placeholder("job", wrongJob.contract().job().value()));
            case SignContract.Outcome.NoSlots full ->
                messages.send(
                        player,
                        Keys.CONTRACT_NO_SLOTS,
                        Text.placeholder("contract", full.contract().nameIn(language)),
                        Text.placeholder("slots", String.valueOf(full.slots())));
            case SignContract.Outcome.NotQualified refused ->
                messages.send(
                        player,
                        Keys.CONTRACT_NOT_QUALIFIED,
                        Text.placeholder("contract", refused.contract().nameIn(language)));
            case SignContract.Outcome.CannotAfford poor ->
                messages.send(
                        player,
                        Keys.CONTRACT_CANNOT_AFFORD,
                        Text.placeholder("contract", poor.contract().nameIn(language)),
                        Text.placeholder("cost", PaymentFeedback.format(poor.cost())));
        }
    }

    private void report(Player player, SignContract.Cancellation outcome) {
        switch (outcome) {
            case SignContract.Cancellation.Cancelled cancelled ->
                messages.send(
                        player,
                        Keys.CONTRACT_CANCELLED,
                        Text.placeholder(
                                "contract",
                                catalogue
                                        .byId(cancelled.id())
                                        .map(contract -> contract.nameIn(languageOf(player)))
                                        .orElse(cancelled.id())));
            case SignContract.Cancellation.NotSigned notSigned ->
                messages.send(player, Keys.CONTRACT_NOT_SIGNED, Text.placeholder("input", notSigned.wanted()));
            case SignContract.Cancellation.CoolingDown waiting ->
                messages.send(
                        player,
                        Keys.CONTRACT_COOLING_DOWN,
                        Text.placeholder("contract", waiting.contract().nameIn(languageOf(player))),
                        Text.placeholder("time", String.valueOf(Math.max(1, waiting.millisLeft() / 60_000))));
        }
    }

    private String nameOf(Player player, SignedContract signature) {
        return catalogue
                .byId(signature.contractId())
                .map(contract -> contract.nameIn(languageOf(player)))
                .orElse(signature.contractId());
    }

    private String languageOf(Player player) {
        return messages.localeOf(player).toLanguageTag().toLowerCase(Locale.ROOT);
    }

    private Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
