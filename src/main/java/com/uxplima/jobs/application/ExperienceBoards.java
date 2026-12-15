package com.uxplima.jobs.application;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.jobs.domain.JobId;
import com.uxplima.uxmlib.board.Board;

public final class ExperienceBoards {

    @FunctionalInterface
    public interface Counter {
        void add(UUID player, Board board, long amount);
    }

    private final JobBoards boards;
    private final Counter counter;
    private final Consumer<UUID> eraser;

    public ExperienceBoards(JobBoards boards, Counter counter, Consumer<UUID> eraser) {
        this.boards = Objects.requireNonNull(boards, "boards");
        this.counter = Objects.requireNonNull(counter, "counter");
        this.eraser = Objects.requireNonNull(eraser, "eraser");
    }

    public void earned(UUID player, JobId job, double experience, int levels) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(job, "job");
        long hundredths = Math.max(0L, Math.round(experience * JobBoards.HUNDREDTHS));
        if (hundredths > 0) {
            counter.add(player, boards.job(job), hundredths);
        }
        if (levels > 0) {
            counter.add(player, boards.total(), levels);
        }
    }

    public void erase(UUID player) {
        eraser.accept(Objects.requireNonNull(player, "player"));
    }
}
