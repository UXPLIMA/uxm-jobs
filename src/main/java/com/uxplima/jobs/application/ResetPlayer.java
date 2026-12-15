package com.uxplima.jobs.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.KnownPlayers;

public final class ResetPlayer {

    private final EmploymentRepository employments;
    private final KnownPlayers names;
    private final ExperienceBoards boards;

    public ResetPlayer(EmploymentRepository employments, KnownPlayers names, ExperienceBoards boards) {
        this.employments = Objects.requireNonNull(employments, "employments");
        this.names = Objects.requireNonNull(names, "names");
        this.boards = Objects.requireNonNull(boards, "boards");
    }

    public Optional<String> reset(String name) {
        Objects.requireNonNull(name, "name");
        Optional<KnownPlayers.Known> found = names.named(name);
        found.ifPresent(known -> {
            employments.erase(known.player());
            boards.erase(known.player());
        });
        return found.map(KnownPlayers.Known::name);
    }
}
