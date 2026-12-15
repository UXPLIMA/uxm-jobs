package com.uxplima.jobs.adapter.outbound.storage;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.jobs.application.port.KnownPlayers;
import com.uxplima.uxmlib.storage.sql.Database;
import org.jspecify.annotations.Nullable;

public final class SqlKnownPlayers implements KnownPlayers {

    private final Database database;
    private final String selectNamedSql;

    public SqlKnownPlayers(Database database, String namesTable) {
        this.database = Objects.requireNonNull(database, "database");
        this.selectNamedSql = "SELECT player_id, name FROM " + Objects.requireNonNull(namesTable, "namesTable")
                + " WHERE LOWER(name) = LOWER(?)";
    }

    @Override
    public Optional<Known> named(String name) {
        Objects.requireNonNull(name, "name");
        @Nullable Known found = database.transaction(sql -> sql.queryFirst(
                        selectNamedSql,
                        statement -> statement.setString(1, name),
                        row -> new Known(UUID.fromString(row.getString("player_id")), row.getString("name")))
                .orElse(null));
        return Optional.ofNullable(found);
    }
}
