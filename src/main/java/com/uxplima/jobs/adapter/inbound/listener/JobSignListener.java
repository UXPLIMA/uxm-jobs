package com.uxplima.jobs.adapter.inbound.listener;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;

import net.kyori.adventure.text.Component;

import com.uxplima.jobs.adapter.outbound.PluginSettings;
import com.uxplima.jobs.adapter.outbound.SignBoards;
import com.uxplima.jobs.application.JoinJob;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.application.port.SignRepository;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.JobSign;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class JobSignListener implements Listener {

    public static final String PERMISSION = "uxmjobs.admin.sign";

    private final Messages messages;
    private final SignRepository signs;
    private final SignBoards boards;
    private final JobCatalogue catalogue;
    private final JoinJob joinJob;
    private final Supplier<PluginSettings.Signs> settings;

    private final Scheduler scheduler;

    public JobSignListener(
            Messages messages,
            SignRepository signs,
            SignBoards boards,
            JobCatalogue catalogue,
            JoinJob joinJob,
            Supplier<PluginSettings.Signs> settings,
            Scheduler scheduler) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.signs = Objects.requireNonNull(signs, "signs");
        this.boards = Objects.requireNonNull(boards, "boards");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.joinJob = Objects.requireNonNull(joinJob, "joinJob");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onWrite(SignChangeEvent event) {
        PluginSettings.Signs current = settings.get();
        if (!current.enabled() || !marked(event, current.marker())) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission(PERMISSION)) {
            messages.send(player, Keys.SIGN_NO_PERMISSION);
            return;
        }
        Block block = event.getBlock();
        BlockRef where = new BlockRef(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        Optional<JobSign> written = read(where, plain(event, 1));
        if (written.isEmpty()) {
            messages.send(player, Keys.SIGN_UNREADABLE, Text.placeholder("input", plain(event, 1)));
            return;
        }
        signs.save(written.get());
        messages.send(
                player,
                Keys.SIGN_HUNG,
                Text.placeholder("kind", written.get().kind().id()),
                Text.placeholder("job", written.get().job().value()));
        boards.redraw(written.get());
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onClick(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        BlockRef where = new BlockRef(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        Optional<JobSign> hanging = signs.at(where);
        if (hanging.isEmpty() || hanging.get().kind() != JobSign.Kind.JOIN) {
            return;
        }
        event.setCancelled(true);
        take(event.getPlayer(), hanging.get().job());
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        BlockRef where = new BlockRef(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        if (signs.at(where).isEmpty()) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission(PERMISSION)) {
            event.setCancelled(true);
            messages.send(player, Keys.SIGN_NO_PERMISSION);
            return;
        }
        signs.remove(where);
        messages.send(player, Keys.SIGN_TAKEN_DOWN);
    }

    private void take(Player player, JobId job) {
        scheduler.async(() -> {
            JoinJob.Outcome outcome = joinJob.join(player.getUniqueId(), job.value());
            tell(player, job, outcome);
        });
    }

    private void tell(Player player, JobId job, JoinJob.Outcome outcome) {
        if (outcome instanceof JoinJob.Outcome.Joined joined) {
            messages.send(
                    player,
                    Keys.JOB_JOINED,
                    Text.placeholder("job", joined.job().nameIn(languageOf(player))),
                    Text.placeholder("level_number", "1"),
                    Text.placeholder("experience", "0"));
            return;
        }
        messages.send(
                player,
                Keys.JOB_NOT_QUALIFIED,
                Text.placeholder(
                        "job",
                        catalogue
                                .byId(job)
                                .map(found -> found.nameIn(languageOf(player)))
                                .orElse(job.value())));
    }

    private Optional<JobSign> read(BlockRef where, String line) {
        String[] words = line.strip().split("\\s+");
        if (words.length < 2) {
            return Optional.empty();
        }
        Optional<JobSign.Kind> kind = JobSign.Kind.byId(words[0]);
        Optional<Job> job = catalogue.byId(JobId.of(words[1].toLowerCase(Locale.ROOT)));
        if (kind.isEmpty() || job.isEmpty()) {
            return Optional.empty();
        }
        if (kind.get() == JobSign.Kind.JOIN) {
            return Optional.of(JobSign.join(where, job.get().id()));
        }
        return placeIn(words).stream()
                .mapToObj(place -> JobSign.top(where, job.get().id(), place))
                .findFirst();
    }

    private static java.util.OptionalInt placeIn(String[] words) {
        if (words.length < 3) {
            return java.util.OptionalInt.of(1);
        }
        try {
            return java.util.OptionalInt.of(Math.max(1, Integer.parseInt(words[2].strip())));
        } catch (NumberFormatException notANumber) {
            return java.util.OptionalInt.empty();
        }
    }

    private static boolean marked(SignChangeEvent event, String marker) {
        return plain(event, 0).equalsIgnoreCase(marker.strip());
    }

    private static String plain(SignChangeEvent event, int line) {
        Component written = event.line(line);
        return written == null ? "" : Text.plain(written).strip();
    }

    private String languageOf(Player player) {
        return messages.localeOf(player).toLanguageTag().toLowerCase(Locale.ROOT);
    }
}
