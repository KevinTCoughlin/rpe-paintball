package ai.resourcepack.addons.paintball.api.event;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.game.Mode;
import org.bukkit.event.HandlerList;

import java.util.List;

/**
 * The freeze countdown has finished and the match is live.
 *
 * <p>Fired once, on the tick play begins, after everyone is off the freeze.
 * It does not fire when the countdown starts. {@link #getPlayers()} is
 * everyone still in, players and bots.
 */
public final class PaintballMatchStartEvent extends PaintballEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    private final List<PaintballParticipant> players;

    public PaintballMatchStartEvent(String arenaId, String arenaName, Mode mode, List<PaintballParticipant> players) {
        super(arenaId, arenaName, mode);
        this.players = List.copyOf(players);
    }

    /** Players and bots in the match. The list is unmodifiable. */
    public List<PaintballParticipant> getPlayers() {
        return players;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
