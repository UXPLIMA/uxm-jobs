package com.uxplima.jobs.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiConsumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.jobs.adapter.outbound.economy.PlayerThread;
import com.uxplima.jobs.adapter.outbound.economy.RequirementLines;
import com.uxplima.jobs.application.port.RewardActions;
import com.uxplima.uxmlib.condition.ConditionList;
import com.uxplima.uxmlib.condition.ConditionRequest;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.OperandResolver;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.slf4j.Logger;

public final class ConditionRewardActions implements RewardActions {

    public static final String PERMISSION_PREFIX = "[permission]";

    private final Server server;
    private final Messages messages;
    private final Scheduler scheduler;
    private final OperandResolver resolver;
    private final com.uxplima.uxmlib.condition.Wallet wallet;
    private final PlayerThread thread;
    private final Logger logger;
    private final Styler styler;

    public ConditionRewardActions(
            Server server,
            Scheduler scheduler,
            Messages messages,
            OperandResolver resolver,
            com.uxplima.uxmlib.condition.Wallet wallet,
            PlayerThread thread,
            Logger logger,
            Styler styler) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.resolver = Objects.requireNonNull(resolver, "resolver");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.thread = Objects.requireNonNull(thread, "thread");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    @Override
    public boolean allows(UUID player, List<String> requirements, Map<String, String> placeholders) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(requirements, "requirements");
        if (requirements.isEmpty()) {
            return true;
        }
        return thread.call(player, online -> passes(online, requirements, placeholders), false);
    }

    private boolean passes(Player online, List<String> requirements, Map<String, String> placeholders) {
        ConditionList list = compile(online, requirements, placeholders);
        return list.test(
                ConditionRequest.builder(resolver).player(online).wallet(wallet).build());
    }

    @Override
    public void run(UUID player, List<String> actions, Map<String, String> placeholders) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(actions, "actions");
        if (actions.isEmpty()) {
            return;
        }
        thread.call(player, online -> runOn(online, actions, placeholders), false);
    }

    private boolean runOn(Player online, List<String> actions, Map<String, String> placeholders) {
        List<String> library = new ArrayList<>();
        for (String line : actions) {
            String filled = fill(line, placeholders);
            if (isPermission(filled)) {
                continue;
            }
            library.add(filled);
        }
        if (library.isEmpty()) {
            return true;
        }
        try {
            ActionList.parse(library).run(contextFor(online, placeholders));
            return true;
        } catch (IllegalArgumentException malformed) {
            logger.warn("A reward action list could not be run: {}", malformed.getMessage());
            return false;
        } catch (ActionCostException unaffordable) {
            logger.debug("A reward action list asked for a cost that could not be paid: {}", unaffordable.getMessage());
            return false;
        }
    }

    @Override
    public boolean affordable(UUID player, List<String> actions, Map<String, String> placeholders) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(actions, "actions");
        return thread.call(player, online -> canPay(online, actions, placeholders), false);
    }

    private boolean canPay(Player online, List<String> actions, Map<String, String> placeholders) {
        List<String> library = actions.stream()
                .map(line -> fill(line, placeholders))
                .filter(line -> !isPermission(line))
                .toList();
        if (library.isEmpty()) {
            return true;
        }
        try {
            return ActionList.parse(library).affordable(contextFor(online, placeholders));
        } catch (IllegalArgumentException malformed) {
            logger.warn("A reward action list could not be read: {}", malformed.getMessage());
            return false;
        }
    }

    public static List<String> permissionsIn(List<String> actions) {
        Objects.requireNonNull(actions, "actions");
        List<String> nodes = new ArrayList<>();
        for (String line : actions) {
            if (isPermission(line)) {
                String node = line.strip().substring(PERMISSION_PREFIX.length()).strip();
                if (!node.isEmpty()) {
                    nodes.add(node);
                }
            }
        }
        return List.copyOf(nodes);
    }

    private static boolean isPermission(String line) {
        return line.strip().toLowerCase(Locale.ROOT).startsWith(PERMISSION_PREFIX);
    }

    private ActionContext contextFor(Player player, Map<String, String> placeholders) {
        TagResolver[] values = placeholders.entrySet().stream()
                .map(value -> Text.placeholder(value.getKey(), value.getValue()))
                .toArray(TagResolver[]::new);
        return ActionContext.builder(resolver)
                .target(player)
                .player(player)
                .style(line -> styler.tokens(line, messages.localeOf(player)))
                .words(path ->
                        MiniMessage.miniMessage().serialize(messages.render(player, MessageKey.of(path, path), values)))
                .perReader(
                        (reader, path) -> MiniMessage.miniMessage()
                                .serialize(messages.render(reader, MessageKey.of(path, path), values)),
                        (reader, line) -> styler.tokens(line, messages.localeOf(reader)))
                .itemStore(ItemStore.inventory())
                .broadcast(server)
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .barShown((reader, bar) -> {})
                .playerSink(line -> server.dispatchCommand(player, line))
                .wallet(wallet)
                .later(takesTheBarDown(player))
                .build();
    }

    private ConditionList compile(Player viewer, List<String> requirements, Map<String, String> placeholders) {
        ConditionList.Builder list = ConditionList.builder();
        for (String raw : requirements) {
            String line = fill(raw, placeholders).strip();
            try {
                list.require(
                        RequirementLines.read(line),
                        messages.render(viewer, com.uxplima.jobs.application.message.Keys.REQUIREMENT_NOT_MET));
            } catch (IllegalArgumentException malformed) {
                logger.warn("A requirement line could not be read and refuses everybody: {}", line);
                list.requireSilent(request -> false);
            }
        }
        return list.build();
    }

    private static String fill(String line, Map<String, String> placeholders) {
        String filled = line;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            filled = filled.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return filled;
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
