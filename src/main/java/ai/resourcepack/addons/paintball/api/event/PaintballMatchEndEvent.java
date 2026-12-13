package ai.resourcepack.addons.paintball.api.event;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.game.Mode;
import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.event.HandlerList;

import java.util.List;

/**
 * A match is over.
 *
 * <p>Fired when the clock runs out, a kill or capture limit is reached, or
 * somebody stops it, and also when a live match is abandoned (the last player
 * leaves, or the plugin stops) with no result. A draw is
 * {@link #isDraw()}: no winning team and no champion. An abandoned match is
 * {@link #isAbandoned()} and is not a draw, so a listener can stay quiet
 * instead of announcing one. Team modes set {@link #getWinner()} and leave
 * {@link #getChampion()} null; a free for all does the opposite.
 */
public final class PaintballMatchEndEvent extends PaintballEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Team winner;
    private final PaintballParticipant champion;
    private final List<PaintballParticipant> players;
    private final boolean abandoned;

    public PaintballMatchEndEvent(String arenaId, String arenaName, Mode mode, Team winner,
            PaintballParticipant champion, List<PaintballParticipant> players, boolean abandoned) {
        super(arenaId, arenaName, mode);
        this.winner = winner;
        this.champion = champion;
        this.players = List.copyOf(players);
        this.abandoned = abandoned;
    }

    /** The winning side, or null for a draw, a free for all, or an abandoned match. */
    public Team getWinner() {
        return winner;
    }

    /** The free-for-all winner, or null in a team mode, a draw, or an abandoned match. */
    public PaintballParticipant getChampion() {
        return champion;
    }

    /**
     * Players and bots who were in the match, including anyone who had already
     * left. The list is unmodifiable.
     */
    public List<PaintballParticipant> getPlayers() {
        return players;
    }

    /** True when the match finished level: no winning team and no champion. */
    public boolean isDraw() {
        return !abandoned && winner == null && champion == null;
    }

    /** True when the match stopped without a result. {@link #isDraw()} is then false. */
    public boolean isAbandoned() {
        return abandoned;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
