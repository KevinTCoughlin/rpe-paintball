package ai.resourcepack.addons.paintball.api.event;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.game.Mode;
import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

/**
 * A capture-the-flag flag was taken, dropped, captured, or returned.
 *
 * <p>{@link #getFlagTeam()} is whose flag it is, which is not the actor's
 * team: a pickup is the other side's flag. {@link #getActor()} is null only
 * for a return that timed out on the ground with nobody touching it. A drop
 * because the carrier quit still has an actor: they may already be offline,
 * so {@link #getActorPlayer()} is null, {@link #isActorBot()} is false, and
 * {@link #getActorId()} is who dropped it. Clearing the flags because the
 * match ended does not fire this.
 *
 * <p>On a capture, {@link #getScore(Team)} already includes the point, and
 * the actor's {@link PaintballParticipant#getCaptures()} does too. If that
 * point reaches the limit, a {@link PaintballMatchEndEvent} follows this one.
 * The event is synchronous and is not cancellable.
 */
public final class PaintballFlagEvent extends PaintballEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * What happened to the flag.
     *
     * <p>The order of the constants is part of the API. A new constant would
     * be added at the end.
     */
    public enum Action {
        /** A player or bot picked the other team's flag up from its base or from the ground. */
        PICKUP,
        /** The carrier was splatted or left, and the flag fell where they were. */
        DROP,
        /** The carrier brought the flag home and scored. The team score includes this point. */
        CAPTURE,
        /** The flag went home: a teammate touched it, or it lay there long enough that nobody did. */
        RETURN
    }

    private final Action action;
    private final PaintballParticipant actor;
    private final Team flagTeam;

    /**
     * A flag change whose team score and clock are zero.
     * The match uses the constructor that sets them. A timed-out return
     * passes a null actor.
     *
     * @throws NullPointerException if the arena, the mode, the action, or the flag's team is null
     * @throws IllegalArgumentException if an arena string is blank
     */
    public PaintballFlagEvent(@NotNull String arenaId, @NotNull String arenaName, @NotNull Mode mode,
            @NotNull Action action, @Nullable PaintballParticipant actor, @NotNull Team flagTeam) {
        this(arenaId, arenaName, mode, action, actor, flagTeam, 0, 0, 0);
    }

    /**
     * @param action what happened to the flag
     * @param actor who did it, or null when a dropped flag returned itself
     * @param flagTeam whose flag it is; on a pickup this is the other team's, not the carrier's
     * @param redScore red's score, including this capture when {@code action} is {@link Action#CAPTURE}
     * @param blueScore blue's score, including this capture when {@code action} is {@link Action#CAPTURE}
     * @param secondsRemaining whole seconds left on the match clock
     * @throws NullPointerException if the arena, the mode, the action, or the flag's team is null
     * @throws IllegalArgumentException if an arena string is blank or a number is negative
     */
    public PaintballFlagEvent(@NotNull String arenaId, @NotNull String arenaName, @NotNull Mode mode,
            @NotNull Action action, @Nullable PaintballParticipant actor, @NotNull Team flagTeam, int redScore,
            int blueScore, int secondsRemaining) {
        super(arenaId, arenaName, mode, redScore, blueScore, secondsRemaining);
        this.action = Objects.requireNonNull(action, "action");
        this.actor = actor;
        this.flagTeam = Objects.requireNonNull(flagTeam, "flagTeam");
    }

    /** What happened to the flag. */
    public @NotNull Action getAction() {
        return action;
    }

    /** Who did it, or null when a dropped flag returned itself. */
    public @Nullable PaintballParticipant getActor() {
        return actor;
    }

    /**
     * The actor's player, or null when there is no actor, they are a bot, or
     * they are no longer online. Not safe to use off the server thread.
     */
    public @Nullable Player getActorPlayer() {
        return actor == null ? null : actor.getPlayer();
    }

    /** The actor's id, or null when a dropped flag returned itself. */
    public @Nullable UUID getActorId() {
        return actor == null ? null : actor.getUniqueId();
    }

    /** The actor's name, or null when a dropped flag returned itself. */
    public @Nullable String getActorName() {
        return actor == null ? null : actor.getName();
    }

    /** True when a computer player did it. False when there is no actor. */
    public boolean isActorBot() {
        return actor != null && actor.isBot();
    }

    /** The actor's team, or null when there is no actor or they are in a free for all. */
    public @Nullable Team getActorTeam() {
        return actor == null ? null : actor.getTeam();
    }

    /** Whose flag changed. On a pickup this is the other team's, not the carrier's. */
    public @NotNull Team getFlagTeam() {
        return flagTeam;
    }

    /** Bukkit's list for this event. The same list for every instance. */
    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * The list Bukkit finds by reflecting this method. Registering here
     * listens to flag changes and to nothing else.
     */
    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
