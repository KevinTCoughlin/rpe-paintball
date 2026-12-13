package ai.resourcepack.addons.paintball.api.event;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.game.Mode;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;
import java.util.Objects;

/**
 * The freeze countdown has finished and the match is live.
 *
 * <p>Fired once, on the tick play begins, after everyone is off the freeze.
 * It does not fire when the countdown starts. {@link #getPlayers()} is
 * everyone still in, players and bots, including a player whose client has
 * already gone: they are not a bot, and {@link PaintballParticipant#getPlayer()}
 * is null. Someone who left before the freeze ended is not on the list.
 *
 * <p>{@link #getSecondsRemaining()} is the full match length; the clock has
 * not started to tick. Both team scores are 0. The list is a copy, and it is
 * unmodifiable. The event is synchronous and is not cancellable.
 */
public final class PaintballMatchStartEvent extends PaintballEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    private final List<PaintballParticipant> players;

    /**
     * A start whose score and clock are zero.
     * The match uses the constructor that sets the clock.
     *
     * @throws NullPointerException if the arena, the mode, the list, or an entry is null
     * @throws IllegalArgumentException if an arena string is blank
     */
    public PaintballMatchStartEvent(@NotNull String arenaId, @NotNull String arenaName, @NotNull Mode mode,
            @NotNull List<@NotNull PaintballParticipant> players) {
        this(arenaId, arenaName, mode, players, 0, 0, 0);
    }

    /**
     * @param players everyone still in, players and bots; copied, so the caller may reuse the list
     * @param redScore red's score, 0 at the start of a match
     * @param blueScore blue's score, 0 at the start of a match
     * @param secondsRemaining whole seconds the match will play
     * @throws NullPointerException if the arena, the mode, the list, or an entry is null
     * @throws IllegalArgumentException if an arena string is blank or a number is negative
     */
    public PaintballMatchStartEvent(@NotNull String arenaId, @NotNull String arenaName, @NotNull Mode mode,
            @NotNull List<@NotNull PaintballParticipant> players, int redScore, int blueScore, int secondsRemaining) {
        super(arenaId, arenaName, mode, redScore, blueScore, secondsRemaining);
        this.players = List.copyOf(Objects.requireNonNull(players, "players"));
    }

    /**
     * Players and bots in the match. The list is a defensive copy and is
     * unmodifiable; it is not a view of the match.
     */
    public @NotNull @Unmodifiable List<@NotNull PaintballParticipant> getPlayers() {
        return players;
    }

    /** Bukkit's list for this event. The same list for every instance. */
    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * The list Bukkit finds by reflecting this method. Registering here
     * listens to match starts and to nothing else.
     */
    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
