package com.uxplima.jobs.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.OfflinePlayer;

import com.uxplima.jobs.application.JobBoards;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.PlayerJobs;
import com.uxplima.uxmlib.board.BoardAnswers;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.Leaderboard;
import org.jspecify.annotations.Nullable;

public final class BoardPlaceholders {

    private static final String VALUE_PREFIX = "value_";
    private static final String ALL_TIME_SUFFIX = "_" + BoardPeriod.ALLTIME.word();

    private final BoardAnswers answers;
    private final Leaderboard leaderboard;
    private final JobCatalogue catalogue;
    private final EmploymentRepository employments;

    public BoardPlaceholders(
            BoardAnswers answers, Leaderboard leaderboard, JobCatalogue catalogue, EmploymentRepository employments) {
        this.answers = Objects.requireNonNull(answers, "answers");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.employments = Objects.requireNonNull(employments, "employments");
    }

    public boolean isBoardKey(String key) {
        return answers.handles(key);
    }

    public @Nullable String answer(@Nullable OfflinePlayer reader, String key) {
        if (reader != null && key.startsWith(VALUE_PREFIX) && key.endsWith(ALL_TIME_SUFFIX)) {
            String word = key.substring(VALUE_PREFIX.length(), key.length() - ALL_TIME_SUFFIX.length());
            var board = leaderboard.board(word).filter(found -> leaderboard.runs(found, BoardPeriod.ALLTIME));
            if (board.isPresent()) {
                return String.valueOf(ownLevel(reader.getUniqueId(), word));
            }
        }
        return reader == null
                ? answers.answer(null, null, key)
                : answers.answer(reader.getUniqueId(), reader.getName(), key);
    }

    private int ownLevel(UUID player, String word) {
        PlayerJobs held = employments.of(player);
        if (word.equals(JobBoards.TOTAL)) {
            return held.totalLevel(catalogue.asMap());
        }
        Optional<Job> job = catalogue.byId(new JobId(word));
        return job.flatMap(found -> held.in(found.id()).map(row -> row.levelOn(found.curve())))
                .orElse(0);
    }
}
