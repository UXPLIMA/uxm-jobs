package com.uxplima.jobs.application;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.uxmlib.board.Board;
import com.uxplima.uxmlib.board.Snapshot;

public final class JobBoards {

    public static final String TOTAL = "total";

    public static final long HUNDREDTHS = 100L;

    private record Made(Collection<Job> jobs, List<Board> boards) {}

    private final JobCatalogue catalogue;
    private final Function<Optional<JobId>, Snapshot> allTime;
    private volatile Made made = new Made(List.of(), List.of());

    public JobBoards(JobCatalogue catalogue, Function<Optional<JobId>, Snapshot> allTime) {
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.allTime = Objects.requireNonNull(allTime, "allTime");
    }

    public List<Board> boards() {
        Collection<Job> now = catalogue.all();
        Made last = made;
        if (last.jobs() != now || last.boards().isEmpty()) {
            last = new Made(now, make(now));
            made = last;
        }
        return last.boards();
    }

    public Board job(JobId job) {
        return Board.counter(Objects.requireNonNull(job, "job").value()).withAllTime(allTime.apply(Optional.of(job)));
    }

    public Board total() {
        return Board.counter(TOTAL).withAllTime(allTime.apply(Optional.empty()));
    }

    public static boolean isTotal(Board board) {
        return board.word().equals(TOTAL);
    }

    private List<Board> make(Collection<Job> jobs) {
        List<Board> boards = new ArrayList<>();
        for (Job job : jobs) {
            if (!job.id().value().equals(TOTAL)) {
                boards.add(job(job.id()));
            }
        }
        boards.add(total());
        return List.copyOf(boards);
    }
}
