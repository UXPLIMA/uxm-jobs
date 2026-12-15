package com.uxplima.jobs.adapter.outbound;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;

import com.uxplima.jobs.adapter.inbound.command.Leaderboards;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.application.port.SignRepository;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobSign;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class SignBoards {

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final SignRepository signs;
    private final JobCatalogue catalogue;
    private final EmploymentRepository repository;
    private final Leaderboards boards;

    public SignBoards(
            Server server,
            Scheduler scheduler,
            Messages messages,
            SignRepository signs,
            JobCatalogue catalogue,
            EmploymentRepository repository,
            Leaderboards boards) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.signs = Objects.requireNonNull(signs, "signs");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.boards = Objects.requireNonNull(boards, "boards");
    }

    public TaskHandle every(Duration period) {
        Objects.requireNonNull(period, "period");
        return scheduler.asyncTimer(period, period, handle -> redrawAll());
    }

    public int redrawAll() {
        List<JobSign> hanging = signs.all();
        for (JobSign sign : hanging) {
            drawNow(sign);
        }
        return hanging.size();
    }

    public void redrawAllSoon(java.util.function.IntConsumer counted) {
        Objects.requireNonNull(counted, "counted");
        scheduler.async(() -> counted.accept(redrawAll()));
    }

    public void redraw(JobSign sign) {
        Objects.requireNonNull(sign, "sign");
        scheduler.async(() -> drawNow(sign));
    }

    private void drawNow(JobSign sign) {
        BlockRef where = sign.block();
        World world = server.getWorld(where.world());
        if (world == null) {
            return;
        }
        Location location = new Location(world, where.x(), where.y(), where.z());
        List<Component> lines = linesOf(sign);
        scheduler.region(location, () -> write(location, lines));
    }

    private void write(Location location, List<Component> lines) {
        Block block = location.getBlock();
        if (!(block.getState() instanceof Sign state)) {
            return;
        }
        for (int line = 0; line < Math.min(4, lines.size()); line++) {
            state.getSide(Side.FRONT).line(line, lines.get(line));
        }
        state.update(true, false);
    }

    private List<Component> linesOf(JobSign sign) {
        return sign.kind() == JobSign.Kind.JOIN ? joinLines(sign) : topLines(sign);
    }

    private List<Component> joinLines(JobSign sign) {
        Optional<Job> job = catalogue.byId(sign.job());
        String name = job.map(found -> found.nameIn("")).orElse(sign.job().value());
        int taken = repository.seatsTaken().getOrDefault(sign.job(), 0);
        String seats = job.filter(Job::hasSeatLimit)
                .map(found -> String.valueOf(Math.max(0, found.seats() - taken)))
                .orElse("");
        return render(
                List.of(Keys.SIGN_JOIN_1, Keys.SIGN_JOIN_2, Keys.SIGN_JOIN_3, Keys.SIGN_JOIN_4),
                Text.placeholder("job", name),
                Text.placeholder("job_id", sign.job().value()),
                Text.placeholder("workers", String.valueOf(taken)),
                Text.placeholder("seats_left", seats));
    }

    private List<Component> topLines(JobSign sign) {
        List<Leaderboards.Row> rows = boards.of(sign.job());
        Leaderboards.Row row = sign.rank() <= rows.size() ? rows.get(sign.rank() - 1) : null;
        String name = catalogue
                .byId(sign.job())
                .map(found -> found.nameIn(""))
                .orElse(sign.job().value());
        return render(
                List.of(Keys.SIGN_TOP_1, Keys.SIGN_TOP_2, Keys.SIGN_TOP_3, Keys.SIGN_TOP_4),
                Text.placeholder("job", name),
                Text.placeholder("job_id", sign.job().value()),
                Text.placeholder("place", String.valueOf(sign.rank())),
                Text.placeholder("player", row == null ? "" : row.name()),
                Text.placeholder("level_number", row == null ? "0" : String.valueOf(row.level())));
    }

    private List<Component> render(
            List<Keys> keys, net.kyori.adventure.text.minimessage.tag.resolver.TagResolver... resolvers) {
        return keys.stream()
                .map(key -> messages.render(Audience.empty(), key, resolvers))
                .toList();
    }
}
