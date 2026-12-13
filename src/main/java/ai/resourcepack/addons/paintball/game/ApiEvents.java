package ai.resourcepack.addons.paintball.game;

import ai.resourcepack.addons.paintball.api.event.PaintballFlagEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballHitEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballKillEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballMatchEndEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballMatchStartEvent;
import ai.resourcepack.addons.paintball.arena.Arena;
import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.RegisteredListener;

/**
 * Fires the public events, and only when a listener is registered.
 *
 * <p>The handler list is a static array Bukkit already keeps. Checking its
 * length is the whole cost with nobody listening: no participant is built
 * (so a bot never causes a player lookup) and the plugin manager is not
 * called. Callers run on the main thread, the match tick and the player
 * actions, and the events are synchronous.
 */
final class ApiEvents {
    private ApiEvents() {
    }

    static void hit(Game game, GamePlayer shooter, GamePlayer victim, Weapon weapon, boolean lethal) {
        if (!listening(PaintballHitEvent.getHandlerList())) return;
        call(new PaintballHitEvent(game.arena.id(), nameOf(game.arena), game.mode(),
                Participants.of(shooter), Participants.of(victim), weapon, lethal));
    }

    static void kill(Game game, GamePlayer killer, GamePlayer victim, Weapon weapon, MatchStreaks.Result callout) {
        if (!listening(PaintballKillEvent.getHandlerList())) return;
        call(new PaintballKillEvent(game.arena.id(), nameOf(game.arena), game.mode(),
                Participants.of(killer), Participants.of(victim), weapon,
                callout.killerStreak(), callout.multiKill(), callout.firstBlood(), callout.shutdown()));
    }

    static void matchStart(Game game) {
        if (!listening(PaintballMatchStartEvent.getHandlerList())) return;
        call(new PaintballMatchStartEvent(game.arena.id(), nameOf(game.arena), game.mode(),
                Participants.roster(game.players.values(), false)));
    }

    static void matchEnd(Game game, boolean abandoned) {
        if (!listening(PaintballMatchEndEvent.getHandlerList())) return;
        call(new PaintballMatchEndEvent(game.arena.id(), nameOf(game.arena), game.mode(),
                abandoned ? null : game.winner,
                abandoned ? null : Participants.of(game.champion),
                Participants.roster(game.players.values(), true),
                abandoned));
    }

    static void flag(Game game, PaintballFlagEvent.Action action, GamePlayer actor, Team flagTeam) {
        if (!listening(PaintballFlagEvent.getHandlerList())) return;
        call(new PaintballFlagEvent(game.arena.id(), nameOf(game.arena), game.mode(),
                action, Participants.of(actor), flagTeam));
    }

    private static boolean listening(HandlerList handlers) {
        RegisteredListener[] found = handlers.getRegisteredListeners();
        return found != null && found.length > 0;
    }

    private static void call(Event event) {
        Bukkit.getPluginManager().callEvent(event);
    }

    private static String nameOf(Arena arena) {
        String name = arena.name();
        if (name == null || name.isBlank()) return arena.id();
        return name;
    }
}
