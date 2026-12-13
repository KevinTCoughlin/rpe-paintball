package ai.resourcepack.addons.paintball.game;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Snapshots a {@link GamePlayer} onto the public events. Bots never touch Bukkit. */
final class Participants {
    private Participants() {
    }

    static PaintballParticipant of(GamePlayer gp) {
        if (gp == null) return null;
        // A bot has no Player. Asking Bukkit would be the wrong lookup, and
        // there is nothing to find: the figure is a mannequin, not a player.
        Player player = gp.isBot() ? null : gp.player();
        return new PaintballParticipant(player, gp.id, gp.name, gp.isBot(), gp.team);
    }

    /** Everyone with a paint, which is everyone who was actually in the match. */
    static List<PaintballParticipant> roster(Iterable<GamePlayer> players, boolean includeLeft) {
        List<PaintballParticipant> out = new ArrayList<>();
        for (GamePlayer gp : players) {
            if (gp == null || gp.paint == null) continue;
            if (!includeLeft && gp.left) continue;
            out.add(of(gp));
        }
        return List.copyOf(out);
    }
}
