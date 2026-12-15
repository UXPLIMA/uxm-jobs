package com.uxplima.jobs.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

import com.uxplima.jobs.adapter.outbound.JobsBoardText;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.uxmlib.board.Board;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.Ranked;
import com.uxplima.uxmlib.board.Snapshot;
import org.junit.jupiter.api.Test;

class JobBoardsTest {

    private static final UUID ALEX = UUID.randomUUID();
    private static final JobId MINER = new JobId("miner");
    private static final JobId DEEP_MINER = new JobId("deep_miner");

    private static final JobCatalogue NO_JOBS = new JobCatalogue() {
        @Override
        public Optional<Job> byId(JobId id) {
            return Optional.empty();
        }

        @Override
        public Collection<Job> all() {
            return List.of();
        }

        @Override
        public Map<JobId, Job> asMap() {
            return Map.of();
        }
    };

    private static final Snapshot NOBODY = new Snapshot() {
        @Override
        public List<Ranked> top(int limit) {
            return List.of();
        }

        @Override
        public Map<Long, Integer> countByScore() {
            return Map.of();
        }

        @Override
        public OptionalLong scoreOf(UUID player) {
            return OptionalLong.empty();
        }
    };

    private final JobBoards boards = new JobBoards(NO_JOBS, job -> NOBODY);

    @Test
    void theTotalIsAlwaysThere() {
        assertThat(boards.boards()).extracting(Board::word).containsExactly(JobBoards.TOTAL);
        assertThat(JobBoards.isTotal(boards.total())).isTrue();
        assertThat(boards.job(MINER).counts(BoardPeriod.ALLTIME))
                .as("all time is who is ahead now, not a count")
                .isFalse();
    }

    @Test
    void aJobWithAnUnderscoreHasABoard() {
        assertThat(boards.job(DEEP_MINER).word()).isEqualTo("deep_miner");
    }

    @Test
    void experienceCountsInHundredthsOnTheJobAndLevelsOnTheTotal() {
        List<String> added = new ArrayList<>();
        List<UUID> erased = new ArrayList<>();
        ExperienceBoards experience = new ExperienceBoards(
                boards, (player, board, amount) -> added.add(board.word() + "=" + amount), erased::add);

        experience.earned(ALEX, MINER, 12.345, 2);
        experience.earned(ALEX, MINER, 0.001, 0);
        experience.earned(ALEX, DEEP_MINER, -3, 0);
        experience.erase(ALEX);

        assertThat(added)
                .as("nothing below a hundredth, and nothing taken off")
                .containsExactly("miner=1235", "total=2");
        assertThat(erased).containsExactly(ALEX);
    }

    @Test
    void aJobsPeriodShowsExperienceAndTheRestShowWholeNumbers() {
        JobsBoardText text = new JobsBoardText((key, reader, values) -> key.name());

        assertThat(text.score(boards.job(MINER), BoardPeriod.WEEKLY, 1235, null))
                .isEqualTo("12.35");
        assertThat(text.score(boards.job(MINER), BoardPeriod.ALLTIME, 7, null)).isEqualTo("7");
        assertThat(text.score(boards.total(), BoardPeriod.DAILY, 3, null)).isEqualTo("3");
    }
}
