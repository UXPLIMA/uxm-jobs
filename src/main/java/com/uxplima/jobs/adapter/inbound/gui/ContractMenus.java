package com.uxplima.jobs.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.jobs.adapter.inbound.command.PayoutReport;
import com.uxplima.jobs.adapter.outbound.PaymentFeedback;
import com.uxplima.jobs.application.SignContract;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.ContractCatalogue;
import com.uxplima.jobs.application.port.ContractRepository;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.Contract;
import com.uxplima.jobs.domain.SignedContract;
import com.uxplima.jobs.domain.Variables;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class ContractMenus {

    public static final String MENU_CONTRACTS = "contracts";

    public static final String MENU_CONTRACT = "contract";
    public static final String MENU_REPORT = "report";

    private static final String SOURCE_OFFERED = "jobs:contracts";
    private static final String SOURCE_SIGNED = "jobs:signed";
    private static final String SOURCE_REPORT = "jobs:report";

    private static final String CONDITION_SIGNED = "jobs:contract-signed";

    private static final String ACTION_SIGN = "jobs:sign";
    private static final String ACTION_CANCEL = "jobs:cancel";
    private static final String ACTION_OPEN_CONTRACT = "jobs:open-contract";

    private static final long HOUR_MILLIS = 3_600_000L;

    private final Windows windows;
    private final Messages messages;
    private final ContractCatalogue catalogue;
    private final JobCatalogue jobs;
    private final ContractRepository signatures;
    private final SignContract contracts;
    private final PayoutReport report;
    private final Clock clock;

    public ContractMenus(
            MenuBindings bindings,
            Windows windows,
            Messages messages,
            ContractCatalogue catalogue,
            JobCatalogue jobs,
            ContractRepository signatures,
            SignContract contracts,
            PayoutReport report,
            Clock clock) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.signatures = Objects.requireNonNull(signatures, "signatures");
        this.contracts = Objects.requireNonNull(contracts, "contracts");
        this.report = Objects.requireNonNull(report, "report");
        this.clock = Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(bindings, "bindings");

        bindings.list(SOURCE_OFFERED, context -> List.copyOf(catalogue.all()));
        bindings.list(SOURCE_SIGNED, this::signedBy);
        bindings.list(SOURCE_REPORT, context -> report.lines());

        bindings.condition(
                CONDITION_SIGNED, (context, args) -> signatureIn(context).isPresent());

        bindings.action(ACTION_SIGN, this::sign);
        bindings.action(ACTION_CANCEL, this::cancel);
        bindings.action(ACTION_OPEN_CONTRACT, this::openClicked);

        registerFacts(bindings);
    }

    public void openOffered(Player player) {
        windows.open(player, MENU_CONTRACTS, null);
    }

    public void openContract(Player player, String id) {
        windows.open(player, MENU_CONTRACT, Objects.requireNonNull(id, "id"));
    }

    public void openReport(Player player) {
        windows.open(player, MENU_REPORT, null);
    }

    private void registerFacts(MenuBindings bindings) {
        theContractItself(bindings);
        theTerms(bindings);
        theShift(bindings);
        theReportLine(bindings);
    }

    private void theContractItself(MenuBindings bindings) {
        bindings.placeholder(
                "contract", context -> contractIn(context).map(Contract::id).orElse(""));
        bindings.placeholder(
                "contract_name",
                context -> contractIn(context)
                        .map(contract -> contract.nameIn(languageOf(context.viewer())))
                        .orElse(""));
        bindings.placeholder(
                "contract_description",
                context -> contractIn(context)
                        .map(contract -> contract.descriptionIn(languageOf(context.viewer())))
                        .orElse(""));
        bindings.placeholder(
                "contract_icon",
                context -> contractIn(context).map(Contract::icon).orElse("paper"));
        bindings.placeholder("contract_job", this::jobNameOf);
    }

    private void theTerms(MenuBindings bindings) {
        bindings.placeholder(
                "contract_cost",
                context -> contractIn(context)
                        .map(contract -> PaymentFeedback.format(contract.cost().evaluate(Variables.NONE)))
                        .orElse("0"));
        bindings.placeholder(
                "contract_hours",
                context -> contractIn(context)
                        .map(contract -> String.valueOf(contract.durationMillis() / HOUR_MILLIS))
                        .orElse("0"));
        bindings.placeholder(
                "contract_slots",
                context -> contractIn(context)
                        .map(contract -> contract.slots() == 0 ? "" : String.valueOf(contract.slots()))
                        .orElse(""));
        bindings.placeholder(
                "contract_slots_state",
                context -> contractIn(context)
                        .map(contract -> contract.slots() == 0 ? "unlimited" : "limited")
                        .orElse("unlimited"));
        bindings.placeholder("contract_state", this::stateOf);
    }

    private void theShift(MenuBindings bindings) {
        bindings.placeholder(
                "contract_signed",
                context -> String.valueOf(signatureIn(context).isPresent()));
        bindings.placeholder("contract_shift", this::shiftOf);
        bindings.placeholder(
                "contract_points",
                context -> signatureIn(context)
                        .map(signature -> PaymentFeedback.format(signature.points()))
                        .orElse("0"));
        bindings.placeholder(
                "contract_goal",
                context -> signatureIn(context)
                        .map(signature -> PaymentFeedback.format(signature.promotionGoal()))
                        .orElse("0"));
        bindings.placeholder(
                "contract_progress",
                context -> signatureIn(context)
                        .map(signature -> PaymentFeedback.format(signature.promotionProgress() * 100))
                        .orElse("0"));
        bindings.placeholder("contract_hours_left", this::hoursLeft);
    }

    private void theReportLine(MenuBindings bindings) {
        bindings.placeholder(
                "report_job",
                context -> line(context).map(PayoutReport.Line::job).orElse(""));
        bindings.placeholder(
                "report_currency",
                context -> line(context).map(PayoutReport.Line::currency).orElse(""));
        bindings.placeholder(
                "report_amount",
                context -> line(context)
                        .map(row -> PaymentFeedback.format(row.total()))
                        .orElse("0"));
        bindings.placeholder(
                "report_payments",
                context ->
                        line(context).map(row -> String.valueOf(row.payments())).orElse("0"));
        bindings.placeholder(
                "report_share",
                context -> line(context)
                        .map(row -> PaymentFeedback.format(row.share() * 100))
                        .orElse("0"));
        bindings.placeholder("report_money", context -> PaymentFeedback.format(report.totalOf("money")));
        bindings.placeholder("report_experience", context -> PaymentFeedback.format(report.totalOf("experience")));
        bindings.placeholder(
                "report_lines", context -> String.valueOf(report.lines().size()));
        bindings.placeholder("report_age_minutes", context -> String.valueOf(reportAgeMinutes()));
    }

    private List<?> signedBy(MenuContext context) {
        long now = clock.millis();
        List<SignedContract> live = new ArrayList<>();
        for (SignedContract signature :
                signatures.of(context.viewer().getUniqueId()).values()) {
            if (signature.isLive(now)) {
                live.add(signature);
            }
        }
        return List.copyOf(live);
    }

    private void sign(MenuActionContext context) {
        Player player = context.player();
        Optional<Contract> contract = contractIn(context.context());
        if (contract.isEmpty()) {
            return;
        }
        SignContract.Outcome outcome =
                contracts.sign(player.getUniqueId(), contract.get().id());
        if (outcome instanceof SignContract.Outcome.Signed signed) {
            messages.send(
                    player,
                    Keys.CONTRACT_SIGNED,
                    Text.placeholder("contract", signed.contract().nameIn(languageOf(player))),
                    Text.placeholder("cost", PaymentFeedback.format(signed.cost())),
                    Text.placeholder("hours", String.valueOf(signed.contract().durationMillis() / HOUR_MILLIS)));
            return;
        }
        refused(player, contract.get(), outcome);
    }

    private void refused(Player player, Contract contract, SignContract.Outcome outcome) {
        String language = languageOf(player);
        switch (outcome) {
            case SignContract.Outcome.CannotAfford poor ->
                messages.send(
                        player,
                        Keys.CONTRACT_CANNOT_AFFORD,
                        Text.placeholder("contract", contract.nameIn(language)),
                        Text.placeholder("cost", PaymentFeedback.format(poor.cost())));
            case SignContract.Outcome.NoSlots full ->
                messages.send(
                        player,
                        Keys.CONTRACT_NO_SLOTS,
                        Text.placeholder("contract", contract.nameIn(language)),
                        Text.placeholder("slots", String.valueOf(full.slots())));
            case SignContract.Outcome.AlreadySigned ignored ->
                messages.send(
                        player, Keys.CONTRACT_ALREADY_SIGNED, Text.placeholder("contract", contract.nameIn(language)));
            case SignContract.Outcome.NotInTheJob ignored ->
                messages.send(
                        player,
                        Keys.CONTRACT_WRONG_JOB,
                        Text.placeholder("contract", contract.nameIn(language)),
                        Text.placeholder("job", contract.job().value()));
            default ->
                messages.send(
                        player, Keys.CONTRACT_NOT_QUALIFIED, Text.placeholder("contract", contract.nameIn(language)));
        }
    }

    private void cancel(MenuActionContext context) {
        Player player = context.player();
        Optional<Contract> contract = contractIn(context.context());
        if (contract.isEmpty()) {
            return;
        }
        SignContract.Cancellation outcome =
                contracts.cancel(player.getUniqueId(), contract.get().id());
        String name = contract.get().nameIn(languageOf(player));
        switch (outcome) {
            case SignContract.Cancellation.Cancelled ignored ->
                messages.send(player, Keys.CONTRACT_CANCELLED, Text.placeholder("contract", name));
            case SignContract.Cancellation.CoolingDown waiting ->
                messages.send(
                        player,
                        Keys.CONTRACT_COOLING_DOWN,
                        Text.placeholder("contract", name),
                        Text.placeholder("time", String.valueOf(Math.max(1, waiting.millisLeft() / 60_000))));
            case SignContract.Cancellation.NotSigned ignored ->
                messages.send(player, Keys.CONTRACT_NOT_SIGNED, Text.placeholder("input", name));
        }
    }

    private void openClicked(MenuActionContext context) {
        contractIn(context.context()).ifPresent(contract -> openContract(context.player(), contract.id()));
    }

    private Optional<Contract> contractIn(MenuContext context) {
        Optional<Contract> entry = entry(context, Contract.class);
        if (entry.isPresent()) {
            return entry;
        }
        Optional<SignedContract> signature = entry(context, SignedContract.class);
        if (signature.isPresent()) {
            return catalogue.byId(signature.get().contractId());
        }
        Object subject = context.subjectRaw().orElse(null);
        return subject instanceof String id ? catalogue.byId(id) : Optional.empty();
    }

    private Optional<SignedContract> signatureIn(MenuContext context) {
        Optional<SignedContract> entry = entry(context, SignedContract.class);
        if (entry.isPresent()) {
            return entry;
        }
        return contractIn(context)
                .map(contract -> signatures.of(context.viewer().getUniqueId()).get(contract.id()))
                .filter(signature -> signature.isLive(clock.millis()));
    }

    private String jobNameOf(MenuContext context) {
        Optional<Contract> contract = contractIn(context);
        if (contract.isEmpty()) {
            return "";
        }
        return jobs.byId(contract.get().job())
                .map(job -> job.nameIn(languageOf(context.viewer())))
                .orElseGet(() -> contract.get().job().value());
    }

    private String stateOf(MenuContext context) {
        if (signatureIn(context).isPresent()) {
            return "signed";
        }
        return contractIn(context).isPresent() ? "offered" : "none";
    }

    private String shiftOf(MenuContext context) {
        return contractIn(context)
                .map(contract -> contract.shift().isWorking(clock.now()) ? "open" : "closed")
                .orElse("closed");
    }

    private String hoursLeft(MenuContext context) {
        long now = clock.millis();
        return signatureIn(context)
                .map(signature -> String.valueOf(Math.max(0, (signature.expiresAtMillis() - now) / HOUR_MILLIS)))
                .orElse("0");
    }

    private long reportAgeMinutes() {
        long at = report.refreshedAtMillis();
        return at == 0 ? 0 : Math.max(0, (clock.millis() - at) / 60_000);
    }

    private static Optional<PayoutReport.Line> line(MenuContext context) {
        return entry(context, PayoutReport.Line.class);
    }

    private static <T> Optional<T> entry(MenuContext context, Class<T> type) {
        return context.entry().filter(type::isInstance).map(type::cast);
    }

    private String languageOf(Player player) {
        return messages.localeOf(player).toLanguageTag().toLowerCase(Locale.ROOT);
    }
}
