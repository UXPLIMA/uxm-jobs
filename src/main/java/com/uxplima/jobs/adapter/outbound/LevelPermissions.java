package com.uxplima.jobs.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.Plugin;

import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.Employment;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.LevelReward;
import com.uxplima.jobs.domain.PlayerJobs;

public final class LevelPermissions {

    private final Plugin plugin;
    private final JobCatalogue catalogue;
    private final Map<UUID, PermissionAttachment> attachments = new ConcurrentHashMap<>();

    public LevelPermissions(Plugin plugin, JobCatalogue catalogue) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
    }

    public void refresh(Player player, PlayerJobs held) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(held, "held");
        clear(player.getUniqueId());
        PermissionAttachment attachment = player.addAttachment(plugin);
        attachments.put(player.getUniqueId(), attachment);
        for (Employment employment : held.employments().values()) {
            Job job = catalogue.byId(employment.job()).orElse(null);
            if (job == null) {
                continue;
            }
            int level = employment.levelOn(job.curve());
            for (LevelReward reward : job.rewards()) {
                if (reward.level() <= level) {
                    ConditionRewardActions.permissionsIn(reward.actions())
                            .forEach(node -> attachment.setPermission(node, true));
                }
            }
        }
        player.recalculatePermissions();
    }

    public void clear(UUID player) {
        PermissionAttachment previous = attachments.remove(player);
        if (previous != null) {
            previous.remove();
        }
    }

    public void clearAll() {
        attachments.keySet().forEach(this::clear);
    }
}
