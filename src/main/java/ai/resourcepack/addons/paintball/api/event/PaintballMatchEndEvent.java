package ai.resourcepack.addons.paintball.api.event;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.game.Mode;
import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;
import java.util.Objects;

/**
 * A match is over.
 *
 * <p>Fired when the clock runs out, a kill or capture limit is reached, or
 * somebody stops it, and also when a live match is abandoned (the last player
 * leaves, or the plugin stops) with no result. Read {@link #isAbandoned()}
 * first. An abandoned match is not a draw, and it has no winning team and no
 * champion even if a caller passed one in. A draw is {@link #isDraw()}: the
 * match finished level, with no winning team and no champion. Team modes set
 * {@link #getWinner()} and leave {@link #getChampion()} null; a free for all
 * does the opposite.
 *
 * <p>{@link #getPlayers()} is everyone who was in the match, including anyone
 * who had already left and including bots. A person who left has a null
 * {@link PaintballParticipant#getPlayer()} and {@link PaintballParticipant#isBot()}
 * false. Their {@link PaintballParticipant#getKills()} and the other counters
 * are this match's totals, which is what a stats plugin records. Team scores
 * are the final score, including on an abandoned match, so a listener can see
 * how far it got. {@link #getSecondsRemaining()} is whatever the clock still
 * had (0 when time ran out, more when a limit or {@code /pb stop} ended it).
 *
 * <p>The list is a copy, and it is unmodifiable. The event is synchronous and
 * is not cancellable. It fires once: ending an already-ended match does not
 * fire it again.
 */
public final class PaintballMatchEndEvent extends PaintballEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Team winner;
    private final PaintballParticipant champion;
    private final List<PaintballParticipant> players;
    private final boolean abandoned;

    /**
     * An end whose score and clock are zero.
     * The match uses the constructor that sets them. An abandoned match
     * drops a winner or champion it was handed.
     *
     * @throws NullPointerException if the arena, the mode, the list, or an entry is null
     * @throws IllegalArgumentException if an arena string is blank
     */
    public PaintballMatchEndEvent(@NotNull String arenaId, @NotNull String arenaName, @NotNull Mode mode,
            @Nullable Team winner, @Nullable PaintballParticipant champion,
            @NotNull List<@NotNull PaintballParticipant> players, boolean abandoned) {
        this(arenaId, arenaName, mode, winner, champion, players, abandoned, 0, 0, 0);
    }

    /**
     * @param winner the winning side, ignored when {@code abandoned} is true
     * @param champion the free-for-all winner, ignored when {@code abandoned} is true
     * @param players everyone who was in the match; copied, so the caller may reuse the list
     * @param abandoned true when the match stopped without a result
     * @param redScore red's final score, or how far red had got when the match was abandoned
     * @param blueScore blue's final score, or how far blue had got when the match was abandoned
     * @param secondsRemaining whole seconds still on the clock, 0 when time ran out
     * @throws NullPointerException if the arena, the mode, the list, or an entry is null
     * @throws IllegalArgumentException if an arena string is blank or a number is negative
     */
    public PaintballMatchEndEvent(@NotNull String arenaId, @NotNull String arenaName, @NotNull Mode mode,
            @Nullable Team winner, @Nullable PaintballParticipant champion,
            @NotNull List<@NotNull PaintballParticipant> players, boolean abandoned, int redScore, int blueScore,
            int secondsRemaining) {
        super(arenaId, arenaName, mode, redScore, blueScore, secondsRemaining);
        // Abandoned means no result. A winner handed in by mistake must not leak out as a victory.
        this.winner = abandoned ? null : winner;
        this.champion = abandoned ? null : champion;
        this.players = List.copyOf(Objects.requireNonNull(players, "players"));
        this.abandoned = abandoned;
    }

    /**
     * The winning side, or null for a draw, a free for all, or an abandoned
     * match. Always null when {@link #isAbandoned()} is true.
     */
    public @Nullable Team getWinner() {
        return winner;
    }

    /**
     * The free-for-all winner, or null in a team mode, a draw, or an abandoned
     * match. Always null when {@link #isAbandoned()} is true.
     */
    public @Nullable PaintballParticipant getChampion() {
        return champion;
    }

    /**
     * Players and bots who were in the match, including anyone who had already
     * left. The list is a defensive copy and is unmodifiable; it is not a
     * view of the match.
     */
    public @NotNull @Unmodifiable List<@NotNull PaintballParticipant> getPlayers() {
        return players;
    }

    /**
     * True when the match finished level: no winning team and no champion.
     * An abandoned match is not a draw; check {@link #isAbandoned()} first.
     */
    public boolean isDraw() {
        return !abandoned && winner == null && champion == null;
    }

    /** True when the match stopped without a result. {@link #isDraw()} is then false. */
    public boolean isAbandoned() {
        return abandoned;
    }

    /** Bukkit's list for this event. The same list for every instance. */
    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * The list Bukkit finds by reflecting this method. Registering here
     * listens to match ends and to nothing else.
     */
    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
