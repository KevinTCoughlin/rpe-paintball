package ai.resourcepack.addons.paintball.game;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.api.event.PaintballFlagEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballHitEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballKillEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballMatchEndEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballMatchStartEvent;
import ai.resourcepack.addons.paintball.arena.Arena;
import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredListener;

import java.util.Arrays;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Fires the public events, and only when a listener is registered.
 *
 * <p>The handler list is a static array Bukkit already keeps. Checking its
 * length is the whole cost with nobody listening: no participant is built
 * (so a bot never causes a player lookup) and the plugin manager is not
 * called. Callers run on the server thread, the match tick and the player
 * actions, and the events are synchronous.
 *
 * <p>Building a snapshot or handing it to a listener is not allowed to break
 * the match. A null shooter, a player lookup that fails because they just
 * quit, a listener that throws, and a plugin manager that refuses the call
 * are logged and swallowed. The splat, the flag, and the score were already
 * counted before this runs, and the match goes on to drop a flag or end.
 */
final class ApiEvents {
    private static final Logger LOG = Logger.getLogger("RPEPaintball");

    private ApiEvents() {
    }

    static void hit(Game game, GamePlayer shooter, GamePlayer victim, Weapon weapon, boolean lethal) {
        if (!listening(PaintballHitEvent.getHandlerList())) return;
        fireBuilt("hit", () -> {
            if (game == null || shooter == null || victim == null || weapon == null) return null;
            PaintballParticipant shooterView = Participants.of(shooter);
            PaintballParticipant victimView = Participants.of(victim);
            if (shooterView == null || victimView == null) return null;
            return new PaintballHitEvent(game.arena.id(), nameOf(game.arena), game.mode(),
                    shooterView, victimView, weapon, lethal,
                    score(game, Team.RED), score(game, Team.BLUE), secondsRemaining(game));
        });
    }

    static void kill(Game game, GamePlayer killer, GamePlayer victim, Weapon weapon, MatchStreaks.Result callout) {
        if (!listening(PaintballKillEvent.getHandlerList())) return;
        fireBuilt("kill", () -> {
            if (game == null || killer == null || victim == null || weapon == null || callout == null) return null;
            PaintballParticipant killerView = Participants.of(killer);
            PaintballParticipant victimView = Participants.of(victim);
            if (killerView == null || victimView == null) return null;
            return new PaintballKillEvent(game.arena.id(), nameOf(game.arena), game.mode(),
                    killerView, victimView, weapon,
                    callout.killerStreak(), callout.multiKill(), callout.firstBlood(), callout.shutdown(),
                    callout.victimStreak(),
                    score(game, Team.RED), score(game, Team.BLUE), secondsRemaining(game));
        });
    }

    static void matchStart(Game game) {
        if (!listening(PaintballMatchStartEvent.getHandlerList())) return;
        fireBuilt("match start", () -> {
            if (game == null) return null;
            return new PaintballMatchStartEvent(game.arena.id(), nameOf(game.arena), game.mode(),
                    Participants.roster(game.players.values(), false),
                    score(game, Team.RED), score(game, Team.BLUE), secondsRemaining(game));
        });
    }

    static void matchEnd(Game game, boolean abandoned) {
        if (!listening(PaintballMatchEndEvent.getHandlerList())) return;
        fireBuilt("match end", () -> {
            if (game == null) return null;
            return new PaintballMatchEndEvent(game.arena.id(), nameOf(game.arena), game.mode(),
                    abandoned ? null : game.winner,
                    abandoned ? null : Participants.of(game.champion),
                    Participants.roster(game.players.values(), true),
                    abandoned,
                    score(game, Team.RED), score(game, Team.BLUE), secondsRemaining(game));
        });
    }

    static void flag(Game game, PaintballFlagEvent.Action action, GamePlayer actor, Team flagTeam) {
        if (!listening(PaintballFlagEvent.getHandlerList())) return;
        fireBuilt("flag", () -> {
            if (game == null || action == null || flagTeam == null) return null;
            int red = score(game, Team.RED);
            int blue = score(game, Team.BLUE);
            // The team score is incremented after this event. Listeners should see the point.
            if (action == PaintballFlagEvent.Action.CAPTURE && actor != null) {
                red = redAfterCapture(red, actor.team);
                blue = blueAfterCapture(blue, actor.team);
            }
            return new PaintballFlagEvent(game.arena.id(), nameOf(game.arena), game.mode(),
                    action, Participants.of(actor), flagTeam, red, blue, secondsRemaining(game));
        });
    }

    /** Red's score once a capture by {@code actorTeam} is included. Package-visible for tests. */
    static int redAfterCapture(int red, Team actorTeam) {
        return actorTeam == Team.RED ? red + 1 : red;
    }

    /** Blue's score once a capture by {@code actorTeam} is included. Package-visible for tests. */
    static int blueAfterCapture(int blue, Team actorTeam) {
        return actorTeam == Team.BLUE ? blue + 1 : blue;
    }

    /**
     * Builds an event and fires it. A null result is "nothing to fire", not
     * a failure. Anything the builder or the bus throws is logged and dropped.
     * Package-visible so a test can prove a failure does not escape.
     */
    static void fireBuilt(String kind, Supplier<Event> event) {
        try {
            Event built = event.get();
            if (built != null) deliver(built);
        } catch (Exception thrown) {
            LOG.log(Level.WARNING, "Paintball event (" + kind + ") was not fired", thrown);
        }
    }

    private static boolean listening(HandlerList handlers) {
        RegisteredListener[] found = handlers.getRegisteredListeners();
        return found != null && found.length > 0;
    }

    /**
     * On a live server, Bukkit's plugin manager delivers the event on the
     * server thread and isolates each listener. With no server (the unit
     * tests) the handler list is walked directly, and one listener's throw
     * does not stop the next. Off the server thread the event is dropped:
     * these events are synchronous, and calling Bukkit from the wrong thread
     * would throw into the match.
     */
    private static void deliver(Event event) {
        Server server;
        try {
            server = Bukkit.getServer();
        } catch (Exception thrown) {
            log(event, thrown);
            return;
        }
        if (server == null) {
            deliverRegistered(event);
            return;
        }
        boolean primary;
        try {
            primary = server.isPrimaryThread();
        } catch (Exception thrown) {
            log(event, thrown);
            return;
        }
        if (!primary) {
            LOG.warning("Paintball event " + safeName(event) + " was dropped: it was fired off the server thread");
            return;
        }
        try {
            PluginManager manager = server.getPluginManager();
            if (manager == null) return;
            manager.callEvent(event);
        } catch (Exception thrown) {
            log(event, thrown);
        }
    }

    /** Each listener, and a throw from one does not skip the rest or escape. */
    private static void deliverRegistered(Event event) {
        RegisteredListener[] listeners;
        try {
            listeners = event.getHandlers().getRegisteredListeners();
        } catch (Exception thrown) {
            log(event, thrown);
            return;
        }
        if (listeners == null || listeners.length == 0) return;
        listeners = Arrays.copyOf(listeners, listeners.length);
        for (RegisteredListener listener : listeners) {
            try {
                listener.callEvent(event);
            } catch (Exception thrown) {
                LOG.log(Level.WARNING, who(listener) + " failed on Paintball event " + safeName(event), thrown);
            }
        }
    }

    private static int score(Game game, Team team) {
        return Math.max(0, game.score(team));
    }

    /** Whole seconds left, rounded up, matching the HUD's clock. */
    private static int secondsRemaining(Game game) {
        int ticks = game.clock;
        if (ticks <= 0) return 0;
        return (ticks + 19) / 20;
    }

    private static String nameOf(Arena arena) {
        String name = arena.name();
        if (name == null || name.isBlank()) return arena.id();
        return name;
    }

    private static void log(Event event, Exception thrown) {
        LOG.log(Level.WARNING, "Paintball event " + safeName(event) + " was not fired", thrown);
    }

    private static String safeName(Event event) {
        try {
            return event.getEventName();
        } catch (Exception thrown) {
            return event.getClass().getSimpleName();
        }
    }

    private static String who(RegisteredListener listener) {
        try {
            if (listener.getPlugin() != null && listener.getPlugin().getName() != null) {
                return listener.getPlugin().getName();
            }
        } catch (Exception ignored) {
            // The name is only for the log line.
        }
        return "A listener";
    }
}
