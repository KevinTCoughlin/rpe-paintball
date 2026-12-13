package ai.resourcepack.addons.paintball.api.event;

import ai.resourcepack.addons.paintball.game.Mode;
import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Arena, mode, score, and time left, shared by every paintball event.
 *
 * <p>Listen to the concrete events. This class is sealed, it has no handler
 * list of its own, and a listener cannot cancel any of them: the match has
 * already counted the hit, the kill, or the flag. Bukkit finds listeners by
 * reflecting a public static {@code getHandlerList} on the concrete class, so
 * that method lives on each event and not here.
 *
 * <p>Every event is synchronous ({@link #isAsynchronous()} is false) and is
 * fired on the server thread. A listener runs inline, before the match goes
 * on to drop a flag or end on a limit, and should return quickly. A listener
 * that throws is logged and skipped; it does not undo the splat and it does
 * not stop the rest of the match. The snapshot on the event is immutable.
 * Ids, names, scores, and the roster are safe to read later from another
 * thread. A {@link org.bukkit.entity.Player} on a participant is not.
 *
 * <p>{@link #getScore(Team)} is the mode's score at this moment: kills in team
 * deathmatch, captures in capture the flag, and 0 for both sides in a free
 * for all (each player's kills are on their
 * {@link ai.resourcepack.addons.paintball.api.PaintballParticipant}). A capture
 * event already includes the point it just scored. There is no life pool.
 */
public abstract sealed class PaintballEvent extends Event
        permits PaintballHitEvent, PaintballKillEvent, PaintballMatchStartEvent, PaintballMatchEndEvent,
        PaintballFlagEvent {
    private final String arenaId;
    private final String arenaName;
    private final Mode mode;
    private final int redScore;
    private final int blueScore;
    private final int secondsRemaining;

    /**
     * An event whose score and clock are zero.
     *
     * <p>The match uses {@link #PaintballEvent(String, String, Mode, int, int, int)}
     * so listeners see the live score and the time left. This constructor
     * remains for callers that only have the arena and the mode.
     *
     * @param arenaId the arena's id, the key it is stored and joined by
     * @param arenaName the arena's display name, or its id when it has none
     * @param mode the mode this match is being played
     * @throws NullPointerException if any argument is null
     * @throws IllegalArgumentException if either string is blank
     */
    protected PaintballEvent(@NotNull String arenaId, @NotNull String arenaName, @NotNull Mode mode) {
        this(arenaId, arenaName, mode, 0, 0, 0);
    }

    /**
     * @param arenaId the arena's id, the key it is stored and joined by
     * @param arenaName the arena's display name, or its id when it has none
     * @param mode the mode this match is being played
     * @param redScore red's score in a team mode, or 0 in a free for all
     * @param blueScore blue's score in a team mode, or 0 in a free for all
     * @param secondsRemaining whole seconds left on the match clock, rounded up the way the HUD does
     * @throws NullPointerException if the arena id, the name, or the mode is null
     * @throws IllegalArgumentException if either string is blank or a number is negative
     */
    protected PaintballEvent(@NotNull String arenaId, @NotNull String arenaName, @NotNull Mode mode, int redScore,
            int blueScore, int secondsRemaining) {
        // Synchronous: the match runs on the server thread, and so do these.
        super(false);
        this.arenaId = text(arenaId, "arenaId");
        this.arenaName = text(arenaName, "arenaName");
        this.mode = Objects.requireNonNull(mode, "mode");
        this.redScore = count(redScore, "redScore");
        this.blueScore = count(blueScore, "blueScore");
        this.secondsRemaining = count(secondsRemaining, "secondsRemaining");
    }

    /**
     * The arena's id, the key it is stored and joined by.
     * One arena plays one match, so this is also the game id.
     */
    public final @NotNull String getArenaId() {
        return arenaId;
    }

    /** The arena's display name, or its id when it has none. */
    public final @NotNull String getArenaName() {
        return arenaName;
    }

    /** The mode this match is being played. */
    public final @NotNull Mode getMode() {
        return mode;
    }

    /**
     * That side's score right now: kills in team deathmatch, captures in
     * capture the flag. Null, and either side in a free for all, is 0.
     * A player's own kills are
     * {@link ai.resourcepack.addons.paintball.api.PaintballParticipant#getKills()}.
     */
    public final int getScore(@Nullable Team team) {
        if (team == Team.RED) return redScore;
        if (team == Team.BLUE) return blueScore;
        return 0;
    }

    /** {@link Team#RED}'s score. 0 in a free for all. */
    public final int getRedScore() {
        return redScore;
    }

    /** {@link Team#BLUE}'s score. 0 in a free for all. */
    public final int getBlueScore() {
        return blueScore;
    }

    /**
     * Whole seconds left on the match clock, rounded up the way the HUD
     * does. 0 when the clock has run out.
     */
    public final int getSecondsRemaining() {
        return secondsRemaining;
    }

    private static @NotNull String text(@Nullable String value, @NotNull String label) {
        if (value == null) throw new NullPointerException(label);
        if (value.isBlank()) throw new IllegalArgumentException(label + " is blank");
        return value;
    }

    private static int count(int value, @NotNull String label) {
        if (value < 0) throw new IllegalArgumentException(label + " is negative");
        return value;
    }
}
