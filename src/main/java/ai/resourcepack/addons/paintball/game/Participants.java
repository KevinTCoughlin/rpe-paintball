package ai.resourcepack.addons.paintball.game;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.stats.StatLine;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Snapshots a {@link GamePlayer} onto the public events. Bots never touch
 * Bukkit. A player lookup that fails (they just quit, or there is no server)
 * still produces a participant: the id, the name, and the match counters are
 * already on the {@link GamePlayer}, and a null {@link Player} is what a
 * listener is supposed to see.
 */
final class Participants {
    private Participants() {
    }

    static PaintballParticipant of(GamePlayer gp) {
        if (gp == null) return null;
        // A bot has no Player. Asking Bukkit would be the wrong lookup, and
        // there is nothing to find: the figure is a mannequin, not a player.
        Player player = null;
        if (!gp.isBot()) {
            try {
                player = gp.player();
            } catch (Throwable thrown) {
                player = null;
            }
        }
        StatLine stats = gp.stats;
        return new PaintballParticipant(player, gp.id, gp.name, gp.isBot(), gp.team, gp.paint,
                stats.kills, stats.deaths, stats.shots, stats.hits, stats.captures);
    }

    /** Everyone with a paint, which is everyone who was actually in the match. */
    static List<PaintballParticipant> roster(Iterable<GamePlayer> players, boolean includeLeft) {
        List<PaintballParticipant> out = new ArrayList<>();
        if (players == null) return List.copyOf(out);
        for (GamePlayer gp : players) {
            if (gp == null || gp.paint == null) continue;
            if (!includeLeft && gp.left) continue;
            PaintballParticipant participant = of(gp);
            if (participant != null) out.add(participant);
        }
        return List.copyOf(out);
    }
}
