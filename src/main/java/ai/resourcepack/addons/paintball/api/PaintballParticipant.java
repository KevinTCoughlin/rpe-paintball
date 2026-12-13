package ai.resourcepack.addons.paintball.api;

import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.UUID;

/**
 * One player or bot in a match, snapshotted onto an event.
 *
 * <p>A bot has no {@link Player}: {@link #getPlayer()} is null and
 * {@link #isBot()} is true, while the id and the name are still set. In a
 * free for all {@link #getTeam()} is null; in a team mode it is red or blue.
 */
public final class PaintballParticipant {
    private final Player player;
    private final UUID uniqueId;
    private final String name;
    private final boolean bot;
    private final Team team;

    public PaintballParticipant(Player player, UUID uniqueId, String name, boolean bot, Team team) {
        this.player = player;
        this.uniqueId = Objects.requireNonNull(uniqueId, "uniqueId");
        this.name = Objects.requireNonNull(name, "name");
        this.bot = bot;
        this.team = team;
    }

    /** The online player, or null for a bot and for anyone no longer online. */
    public Player getPlayer() {
        return player;
    }

    public UUID getUniqueId() {
        return uniqueId;
    }

    public String getName() {
        return name;
    }

    /** True when a computer player is standing in for this participant. */
    public boolean isBot() {
        return bot;
    }

    /** Red or blue, or null in a free for all. */
    public Team getTeam() {
        return team;
    }
}
