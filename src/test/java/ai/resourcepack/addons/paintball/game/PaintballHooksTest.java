package ai.resourcepack.addons.paintball.game;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.api.event.PaintballFlagEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballHitEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballKillEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballMatchEndEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballMatchStartEvent;
import ai.resourcepack.addons.paintball.team.Paint;
import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.EventExecutor;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The hook in front of the events. With nobody listening it must not touch
 * the game, and a bot must become a participant without a player lookup.
 */
class PaintballHooksTest {

    @Test
    void noListenerDoesNotTouchTheGame() {
        assertEquals(0, PaintballHitEvent.getHandlerList().getRegisteredListeners().length);
        assertEquals(0, PaintballKillEvent.getHandlerList().getRegisteredListeners().length);
        assertEquals(0, PaintballMatchStartEvent.getHandlerList().getRegisteredListeners().length);
        assertEquals(0, PaintballMatchEndEvent.getHandlerList().getRegisteredListeners().length);
        assertEquals(0, PaintballFlagEvent.getHandlerList().getRegisteredListeners().length);

        ApiEvents.hit(null, null, null, null, true);
        ApiEvents.kill(null, null, null, null, null);
        ApiEvents.matchStart(null);
        ApiEvents.matchEnd(null, true);
        ApiEvents.flag(null, PaintballFlagEvent.Action.DROP, null, null);
    }

    @Test
    void aBotIsAParticipantWithNoPlayer() {
        UUID id = UUID.randomUUID();
        GamePlayer bot = new GamePlayer(id, "Bot 1");
        bot.bot = new Bot();
        bot.team = Team.RED;

        PaintballParticipant participant = Participants.of(bot);

        assertEquals(id, participant.getUniqueId());
        assertEquals("Bot 1", participant.getName());
        assertTrue(participant.isBot());
        assertNull(participant.getPlayer());
        assertEquals(Team.RED, participant.getTeam());
    }

    @Test
    void aMissingPlayerIsAMissingParticipant() {
        assertNull(Participants.of(null));
    }

    @Test
    void theRosterKeepsBotsAndSkipsAnyoneNotInTheMatch() {
        GamePlayer waiting = new GamePlayer(UUID.randomUUID(), "Waiting");
        GamePlayer gone = new GamePlayer(UUID.randomUUID(), "Gone");
        gone.paint = Paint.RED;
        gone.team = Team.RED;
        gone.left = true;
        GamePlayer bot = new GamePlayer(UUID.randomUUID(), "Bot 2");
        bot.bot = new Bot();
        bot.paint = Paint.BLUE;
        bot.team = Team.BLUE;

        List<PaintballParticipant> playing = Participants.roster(List.of(waiting, gone, bot), false);
        assertEquals(1, playing.size());
        assertEquals("Bot 2", playing.get(0).getName());
        assertTrue(playing.get(0).isBot());
        assertNull(playing.get(0).getPlayer());
        assertThrows(UnsupportedOperationException.class, () -> playing.clear());

        List<PaintballParticipant> everyone = Participants.roster(List.of(waiting, gone, bot), true);
        assertEquals(2, everyone.size());
        assertEquals("Gone", everyone.get(0).getName());
        assertFalse(everyone.get(0).isBot());
        assertEquals("Bot 2", everyone.get(1).getName());
    }

    @Test
    void aQuitterKeepsTheirIdAndMatchCounters() {
        UUID id = UUID.randomUUID();
        GamePlayer gone = new GamePlayer(id, "Alex");
        gone.left = true;
        gone.team = Team.RED;
        gone.paint = Paint.RED;
        gone.stats.kills = 4;
        gone.stats.deaths = 2;
        gone.stats.shots = 10;
        gone.stats.hits = 4;
        gone.stats.captures = 1;

        PaintballParticipant participant = Participants.of(gone);

        assertEquals(id, participant.getUniqueId());
        assertEquals("Alex", participant.getName());
        assertFalse(participant.isBot());
        assertNull(participant.getPlayer());
        assertEquals(Team.RED, participant.getTeam());
        assertEquals(Paint.RED, participant.getPaint());
        assertEquals(4, participant.getKills());
        assertEquals(2, participant.getDeaths());
        assertEquals(10, participant.getShots());
        assertEquals(4, participant.getHits());
        assertEquals(1, participant.getCaptures());
        assertEquals(40, participant.getAccuracy());
    }

    @Test
    void aPlayerLookupThatThrowsStillSnapshotsTheMatch() {
        GamePlayer online = new GamePlayer(UUID.randomUUID(), "Blair");
        online.team = Team.BLUE;
        online.paint = Paint.BLUE;
        online.stats.kills = 1;

        PaintballParticipant participant = Participants.of(online);

        assertNull(participant.getPlayer());
        assertFalse(participant.isBot());
        assertEquals("Blair", participant.getName());
        assertEquals(Team.BLUE, participant.getTeam());
        assertEquals(Paint.BLUE, participant.getPaint());
        assertEquals(1, participant.getKills());
        assertEquals(0, participant.getAccuracy());
    }

    @Test
    void aCaptureCountsForTheSideThatScoredIt() {
        assertEquals(3, ApiEvents.redAfterCapture(2, Team.RED));
        assertEquals(2, ApiEvents.redAfterCapture(2, Team.BLUE));
        assertEquals(2, ApiEvents.redAfterCapture(2, null));
        assertEquals(5, ApiEvents.blueAfterCapture(4, Team.BLUE));
        assertEquals(4, ApiEvents.blueAfterCapture(4, Team.RED));
        assertEquals(4, ApiEvents.blueAfterCapture(4, null));
    }

    @Test
    void aSnapshotThatThrowsDoesNotEscape() {
        assertDoesNotThrow(() -> ApiEvents.fireBuilt("test", () -> {
            throw new IllegalStateException("snapshot failed");
        }));
    }

    @Test
    void missingPiecesDoNotThrowAndDoNotReachAListener() {
        List<Event> seen = new ArrayList<>();
        Listener listener = new Listener() {
        };
        listen(PaintballHitEvent.getHandlerList(), listener, seen);
        listen(PaintballKillEvent.getHandlerList(), listener, seen);
        listen(PaintballMatchStartEvent.getHandlerList(), listener, seen);
        listen(PaintballMatchEndEvent.getHandlerList(), listener, seen);
        listen(PaintballFlagEvent.getHandlerList(), listener, seen);
        try {
            assertDoesNotThrow(() -> {
                ApiEvents.hit(null, null, null, null, true);
                ApiEvents.kill(null, null, null, Weapon.MARKER, null);
                ApiEvents.matchStart(null);
                ApiEvents.matchEnd(null, true);
                ApiEvents.flag(null, PaintballFlagEvent.Action.DROP, null, Team.RED);
                ApiEvents.flag(null, null, null, null);
            });
            assertTrue(seen.isEmpty());
        } finally {
            PaintballHitEvent.getHandlerList().unregister(listener);
            PaintballKillEvent.getHandlerList().unregister(listener);
            PaintballMatchStartEvent.getHandlerList().unregister(listener);
            PaintballMatchEndEvent.getHandlerList().unregister(listener);
            PaintballFlagEvent.getHandlerList().unregister(listener);
        }
    }

    @Test
    void oneListenerThrowingDoesNotSkipTheNext() {
        List<String> seen = new ArrayList<>();
        Listener bad = new Listener() {
        };
        Listener good = new Listener() {
        };
        PaintballHitEvent.getHandlerList().register(registered(bad, (l, event) -> {
            throw new IllegalStateException("listener failed");
        }));
        PaintballHitEvent.getHandlerList().register(registered(good, (l, event) -> seen.add(event.getEventName())));
        PaintballKillEvent.getHandlerList().register(registered(good, (l, event) -> seen.add("kill")));
        try {
            PaintballHitEvent event = new PaintballHitEvent("main", "Main", Mode.TEAMS,
                    new PaintballParticipant(null, UUID.randomUUID(), "Ace", false, Team.RED),
                    new PaintballParticipant(null, UUID.randomUUID(), "Blair", true, Team.BLUE),
                    Weapon.MARKER, true);
            assertDoesNotThrow(() -> ApiEvents.fireBuilt("hit", () -> event));
            assertEquals(List.of("PaintballHitEvent"), seen);
            assertFalse(event.isAsynchronous());
        } finally {
            PaintballHitEvent.getHandlerList().unregister(bad);
            PaintballHitEvent.getHandlerList().unregister(good);
            PaintballKillEvent.getHandlerList().unregister(good);
        }
    }

    @Test
    void theServerBusIsUsedOnTheServerThreadAndItsFailureIsContained() throws Exception {
        AtomicBoolean called = new AtomicBoolean();
        PluginManager manager = proxy(PluginManager.class, (method, args) -> {
            if ("callEvent".equals(method.getName())) {
                called.set(true);
                throw new IllegalStateException("bus failed");
            }
            return blank(method.getReturnType());
        });
        Server server = proxy(Server.class, (method, args) -> switch (method.getName()) {
            case "isPrimaryThread" -> true;
            case "getPluginManager" -> manager;
            default -> blank(method.getReturnType());
        });
        bukkitServer(server);
        try {
            PaintballHitEvent event = new PaintballHitEvent("main", "Main", Mode.FFA,
                    new PaintballParticipant(null, UUID.randomUUID(), "Ace", false, null),
                    new PaintballParticipant(null, UUID.randomUUID(), "Blair", false, null),
                    Weapon.GRENADE, false);
            assertDoesNotThrow(() -> ApiEvents.fireBuilt("hit", () -> event));
            assertTrue(called.get());
        } finally {
            bukkitServer(null);
        }
    }

    @Test
    void anEventFiredOffTheServerThreadIsDropped() throws Exception {
        List<Event> seen = new ArrayList<>();
        Listener listener = new Listener() {
        };
        listen(PaintballHitEvent.getHandlerList(), listener, seen);
        Server server = proxy(Server.class, (method, args) -> switch (method.getName()) {
            case "isPrimaryThread" -> false;
            case "getPluginManager" -> {
                throw new AssertionError("the bus was used off the server thread");
            }
            default -> blank(method.getReturnType());
        });
        bukkitServer(server);
        try {
            PaintballHitEvent event = new PaintballHitEvent("main", "Main", Mode.TEAMS,
                    new PaintballParticipant(null, UUID.randomUUID(), "Ace", false, Team.RED),
                    new PaintballParticipant(null, UUID.randomUUID(), "Blair", false, Team.BLUE),
                    Weapon.MARKER, true);
            assertDoesNotThrow(() -> ApiEvents.fireBuilt("hit", () -> event));
            assertTrue(seen.isEmpty());
        } finally {
            PaintballHitEvent.getHandlerList().unregister(listener);
            bukkitServer(null);
        }
    }

    @AfterEach
    void clearBukkitServer() throws Exception {
        bukkitServer(null);
    }

    private static void listen(org.bukkit.event.HandlerList handlers, Listener listener, List<Event> seen) {
        handlers.register(registered(listener, (l, event) -> seen.add(event)));
    }

    private static RegisteredListener registered(Listener listener, EventExecutor executor) {
        return new RegisteredListener(listener, executor, EventPriority.NORMAL, plugin(), false);
    }

    private static Plugin plugin() {
        return proxy(Plugin.class, (method, args) -> switch (method.getName()) {
            case "getName" -> "paintball-events-test";
            case "isEnabled" -> true;
            default -> blank(method.getReturnType());
        });
    }

    private static void bukkitServer(Server server) throws Exception {
        Field field = Bukkit.class.getDeclaredField("server");
        field.setAccessible(true);
        field.set(null, server);
    }

    private static <T> T proxy(Class<T> type, java.util.function.BiFunction<java.lang.reflect.Method, Object[], Object> call) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if ("equals".equals(method.getName())) return proxy == (args == null ? null : args[0]);
            if ("hashCode".equals(method.getName())) return System.identityHashCode(proxy);
            if ("toString".equals(method.getName())) return type.getSimpleName();
            return call.apply(method, args);
        }));
    }

    private static Object blank(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0f;
        if (type == double.class) return 0d;
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == char.class) return (char) 0;
        if (type == String.class) return "";
        return null;
    }
}
