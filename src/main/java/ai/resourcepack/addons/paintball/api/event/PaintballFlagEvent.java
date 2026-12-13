package ai.resourcepack.addons.paintball.api.event;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.game.Mode;
import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

import java.util.Objects;
import java.util.UUID;

/**
 * A capture-the-flag flag was taken, dropped, captured, or returned.
 *
 * <p>{@link #getFlagTeam()} is whose flag it is, which is not the actor's
 * team: a pickup is the other side's flag. {@link #getActor()} is null only
 * for a return that timed out on the ground with nobody touching it.
 * Clearing the flags because the match ended does not fire this.
 */
public final class PaintballFlagEvent extends PaintballEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /** What happened to the flag. */
    public enum Action {
        /** A player or bot picked the other team's flag up. */
        PICKUP,
        /** The carrier was splatted or left, and the flag fell where they were. */
        DROP,
        /** The carrier brought the flag home and scored. */
        CAPTURE,
        /** The flag went home: a teammate touched it, or it lay there long enough. */
        RETURN
    }

    private final Action action;
    private final PaintballParticipant actor;
    private final Team flagTeam;

    public PaintballFlagEvent(String arenaId, String arenaName, Mode mode, Action action,
            PaintballParticipant actor, Team flagTeam) {
        super(arenaId, arenaName, mode);
        this.action = Objects.requireNonNull(action, "action");
        this.actor = actor;
        this.flagTeam = Objects.requireNonNull(flagTeam, "flagTeam");
    }

    public Action getAction() {
        return action;
    }

    /** Who did it, or null when a dropped flag returned itself. */
    public PaintballParticipant getActor() {
        return actor;
    }

    public Player getActorPlayer() {
        return actor == null ? null : actor.getPlayer();
    }

    public UUID getActorId() {
        return actor == null ? null : actor.getUniqueId();
    }

    public String getActorName() {
        return actor == null ? null : actor.getName();
    }

    public boolean isActorBot() {
        return actor != null && actor.isBot();
    }

    /** The actor's team, or null when there is no actor or they are in a free for all. */
    public Team getActorTeam() {
        return actor == null ? null : actor.getTeam();
    }

    /** Whose flag changed. On a pickup this is the other team's, not the carrier's. */
    public Team getFlagTeam() {
        return flagTeam;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
