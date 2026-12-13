package ai.resourcepack.addons.paintball.api.event;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.game.Mode;
import ai.resourcepack.addons.paintball.game.Weapon;
import ai.resourcepack.addons.paintball.team.Paint;
import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.EventExecutor;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredListener;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The public events, without a server: the fields a listener reads, and the
 * handler list Bukkit finds by calling {@code getHandlerList}.
 */
class PaintballEventTest {

    @Test
    void hitCarriesABotShooterAPlayerVictimAndWhetherItKilled() {
        PaintballParticipant shooter = bot("Bot 1", Team.RED);
        Player online = player();
        PaintballParticipant victim = new PaintballParticipant(online, UUID.randomUUID(), "Alex", false, Team.BLUE);

        PaintballHitEvent event = new PaintballHitEvent("main", "Main", Mode.TEAMS, shooter, victim, Weapon.MINE, false);

        assertEquals("main", event.getArenaId());
        assertEquals("Main", event.getArenaName());
        assertEquals(Mode.TEAMS, event.getMode());
        assertSame(shooter, event.getShooter());
        assertNull(event.getShooterPlayer());
        assertEquals(shooter.getUniqueId(), event.getShooterId());
        assertEquals("Bot 1", event.getShooterName());
        assertTrue(event.isShooterBot());
        assertEquals(Team.RED, event.getShooterTeam());
        assertSame(online, event.getVictimPlayer());
        assertEquals("Alex", event.getVictimName());
        assertFalse(event.isVictimBot());
        assertEquals(Team.BLUE, event.getVictimTeam());
        assertEquals(Weapon.MINE, event.getWeapon());
        assertFalse(event.isLethal());
        assertFalse(event.isAsynchronous());
    }

    @Test
    void aFreeForAllKillHasNoTeamsAndReportsTheCallouts() {
        PaintballParticipant killer = new PaintballParticipant(null, UUID.randomUUID(), "Ace", false, null);
        PaintballParticipant victim = bot("Bot 2", null);

        PaintballKillEvent event = new PaintballKillEvent("yard", "Yard", Mode.FFA, killer, victim, Weapon.GRENADE,
                4, 2, true, true);

        assertEquals(Mode.FFA, event.getMode());
        assertNull(event.getKillerTeam());
        assertNull(event.getKillerPlayer());
        assertFalse(event.isKillerBot());
        assertEquals("Ace", event.getKillerName());
        assertEquals(killer.getUniqueId(), event.getKillerId());
        assertTrue(event.isVictimBot());
        assertNull(event.getVictimPlayer());
        assertNull(event.getVictimTeam());
        assertEquals("Bot 2", event.getVictimName());
        assertEquals(Weapon.GRENADE, event.getWeapon());
        assertEquals(4, event.getKillerStreak());
        assertEquals(2, event.getMultiKill());
        assertTrue(event.isFirstBlood());
        assertTrue(event.isShutdown());
        assertFalse(event.isAsynchronous());
    }

    @Test
    void calloutWindowIsFourSecondsAndShutdownStartsAtThree() {
        assertEquals(80, PaintballKillEvent.MULTI_KILL_WINDOW_TICKS);
        assertEquals(4 * 20, PaintballKillEvent.MULTI_KILL_WINDOW_TICKS);
        assertEquals(3, PaintballKillEvent.SHUTDOWN_STREAK);
    }

    @Test
    void matchStartKeepsItsOwnCopyOfTheRoster() {
        PaintballParticipant alex = person("Alex", Team.RED);
        List<PaintballParticipant> roster = new ArrayList<>();
        roster.add(alex);
        PaintballMatchStartEvent event = new PaintballMatchStartEvent("main", "Main", Mode.CTF, roster);
        roster.clear();

        assertEquals(Mode.CTF, event.getMode());
        assertNotSame(roster, event.getPlayers());
        assertEquals(List.of(alex), event.getPlayers());
        assertThrows(UnsupportedOperationException.class, () -> event.getPlayers().clear());
        assertFalse(event.isAsynchronous());
    }

    @Test
    void matchEndDistinguishesAWinADrawAndAnAbandonedMatch() {
        PaintballParticipant ace = person("Ace", null);
        PaintballMatchEndEvent won = new PaintballMatchEndEvent("main", "Main", Mode.TEAMS, Team.BLUE, null, List.of(), false);
        PaintballMatchEndEvent draw = new PaintballMatchEndEvent("main", "Main", Mode.TEAMS, null, null, List.of(), false);
        PaintballMatchEndEvent ffa = new PaintballMatchEndEvent("pit", "Pit", Mode.FFA, null, ace, List.of(ace), false);
        PaintballMatchEndEvent left = new PaintballMatchEndEvent("main", "Main", Mode.TEAMS, null, null, List.of(ace), true);

        assertEquals(Team.BLUE, won.getWinner());
        assertNull(won.getChampion());
        assertFalse(won.isDraw());
        assertFalse(won.isAbandoned());

        assertTrue(draw.isDraw());
        assertFalse(draw.isAbandoned());
        assertNull(draw.getWinner());

        assertSame(ace, ffa.getChampion());
        assertNull(ffa.getWinner());
        assertNull(ffa.getChampion().getTeam());
        assertFalse(ffa.isDraw());
        assertEquals(List.of(ace), ffa.getPlayers());

        assertTrue(left.isAbandoned());
        assertFalse(left.isDraw());
        assertNull(left.getWinner());
        assertNull(left.getChampion());
        assertFalse(left.isAsynchronous());
    }

    @Test
    void aFlagThatReturnsItselfHasNoActor() {
        PaintballFlagEvent event = new PaintballFlagEvent("main", "Main", Mode.CTF,
                PaintballFlagEvent.Action.RETURN, null, Team.RED);

        assertEquals(PaintballFlagEvent.Action.RETURN, event.getAction());
        assertNull(event.getActor());
        assertNull(event.getActorPlayer());
        assertNull(event.getActorId());
        assertNull(event.getActorName());
        assertFalse(event.isActorBot());
        assertNull(event.getActorTeam());
        assertEquals(Team.RED, event.getFlagTeam());
        assertFalse(event.isAsynchronous());
    }

    @Test
    void pickingUpAFlagNamesTheCarrierAndTheOtherTeamsFlag() {
        PaintballParticipant carrier = bot("Bot 3", Team.BLUE);
        PaintballFlagEvent event = new PaintballFlagEvent("main", "Main", Mode.CTF,
                PaintballFlagEvent.Action.PICKUP, carrier, Team.RED);

        assertEquals(PaintballFlagEvent.Action.PICKUP, event.getAction());
        assertSame(carrier, event.getActor());
        assertNull(event.getActorPlayer());
        assertEquals(carrier.getUniqueId(), event.getActorId());
        assertEquals("Bot 3", event.getActorName());
        assertTrue(event.isActorBot());
        assertEquals(Team.BLUE, event.getActorTeam());
        assertEquals(Team.RED, event.getFlagTeam());
    }

    @Test
    void flagActionsArePickupDropCaptureAndReturn() {
        assertEquals(List.of("PICKUP", "DROP", "CAPTURE", "RETURN"),
                java.util.Arrays.stream(PaintballFlagEvent.Action.values()).map(Enum::name).toList());
    }

    @Test
    void aDisconnectedPlayerIsNotABot() {
        UUID id = UUID.randomUUID();
        PaintballParticipant gone = new PaintballParticipant(null, id, "Alex", false, Team.RED, Paint.RED, 2, 1, 4, 1, 0);
        PaintballHitEvent event = new PaintballHitEvent("main", "Main", Mode.TEAMS, gone, person("Blair", Team.BLUE),
                Weapon.MINE, true);

        assertNull(event.getShooterPlayer());
        assertFalse(event.isShooterBot());
        assertEquals(id, event.getShooterId());
        assertEquals("Alex", event.getShooterName());
        assertEquals(Paint.RED, event.getShooter().getPaint());
        assertEquals(25, event.getShooter().getAccuracy());
        assertEquals(0, event.getRedScore());
        assertEquals(0, event.getSecondsRemaining());
    }

    @Test
    void aKillCarriesTheScoreTheClockAndTheVictimStreak() {
        PaintballParticipant killer = new PaintballParticipant(null, UUID.randomUUID(), "Ace", false, Team.RED,
                Paint.RED, 8, 1, 20, 8, 0);
        PaintballParticipant victim = new PaintballParticipant(null, UUID.randomUUID(), "Blair", false, Team.BLUE,
                Paint.BLUE, 3, 4, 10, 3, 0);

        PaintballKillEvent event = new PaintballKillEvent("main", "Main", Mode.TEAMS, killer, victim, Weapon.MARKER,
                8, 2, false, true, 5, 8, 3, 42);

        assertEquals(8, event.getRedScore());
        assertEquals(3, event.getBlueScore());
        assertEquals(8, event.getScore(Team.RED));
        assertEquals(3, event.getScore(Team.BLUE));
        assertEquals(0, event.getScore(null));
        assertEquals(42, event.getSecondsRemaining());
        assertEquals(5, event.getVictimStreak());
        assertEquals(8, event.getKiller().getKills());
        assertEquals(4, event.getVictim().getDeaths());
        assertEquals(Paint.RED, event.getKiller().getPaint());
        assertEquals(40, event.getKiller().getAccuracy());
        assertEquals(30, event.getVictim().getAccuracy());
        assertFalse(event.isAsynchronous());
    }

    @Test
    void aCapturePublishesThePointAndTheCarriersTotal() {
        PaintballParticipant carrier = new PaintballParticipant(null, UUID.randomUUID(), "Ace", false, Team.BLUE,
                Paint.BLUE, 0, 0, 0, 0, 2);
        PaintballFlagEvent event = new PaintballFlagEvent("main", "Main", Mode.CTF, PaintballFlagEvent.Action.CAPTURE,
                carrier, Team.RED, 1, 2, 90);

        assertEquals(PaintballFlagEvent.Action.CAPTURE, event.getAction());
        assertEquals(1, event.getRedScore());
        assertEquals(2, event.getBlueScore());
        assertEquals(2, event.getScore(Team.BLUE));
        assertEquals(2, event.getActor().getCaptures());
        assertEquals(Paint.BLUE, event.getActor().getPaint());
        assertEquals(90, event.getSecondsRemaining());
    }

    @Test
    void anAbandonedMatchDropsAWinnerItWasHandedAndKeepsTheScore() {
        PaintballParticipant ace = person("Ace", null);
        List<PaintballParticipant> roster = new ArrayList<>();
        roster.add(ace);
        PaintballMatchEndEvent event = new PaintballMatchEndEvent("main", "Main", Mode.TEAMS, Team.RED, ace, roster,
                true, 4, 4, 12);
        roster.clear();

        assertTrue(event.isAbandoned());
        assertFalse(event.isDraw());
        assertNull(event.getWinner());
        assertNull(event.getChampion());
        assertEquals(List.of(ace), event.getPlayers());
        assertNotSame(roster, event.getPlayers());
        assertThrows(UnsupportedOperationException.class, () -> event.getPlayers().add(ace));
        assertEquals(4, event.getRedScore());
        assertEquals(4, event.getBlueScore());
        assertEquals(12, event.getSecondsRemaining());
    }

    @Test
    void theBaseEventIsSealedAndHasNoHandlerList() throws Exception {
        assertTrue(PaintballEvent.class.isSealed());
        assertEquals(Set.of(PaintballHitEvent.class, PaintballKillEvent.class, PaintballMatchStartEvent.class,
                PaintballMatchEndEvent.class, PaintballFlagEvent.class),
                Set.of(PaintballEvent.class.getPermittedSubclasses()));
        assertThrows(NoSuchMethodException.class, () -> PaintballEvent.class.getDeclaredMethod("getHandlerList"));
    }

    @Test
    void blankTextAndNegativeNumbersAreRejected() {
        PaintballParticipant alex = person("Alex", Team.RED);
        PaintballParticipant blair = person("Blair", Team.BLUE);
        assertThrows(IllegalArgumentException.class,
                () -> new PaintballHitEvent(" ", "Main", Mode.TEAMS, alex, blair, Weapon.MARKER, true));
        assertThrows(IllegalArgumentException.class,
                () -> new PaintballHitEvent("main", " ", Mode.TEAMS, alex, blair, Weapon.MARKER, true));
        assertThrows(IllegalArgumentException.class,
                () -> new PaintballHitEvent("main", "Main", Mode.TEAMS, alex, blair, Weapon.MARKER, true, -1, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new PaintballKillEvent("main", "Main", Mode.TEAMS, alex, blair, Weapon.MARKER, -1, 1, false, false));
        assertThrows(IllegalArgumentException.class,
                () -> new PaintballParticipant(null, UUID.randomUUID(), " ", false, null));
        assertThrows(IllegalArgumentException.class,
                () -> new PaintballParticipant(null, UUID.randomUUID(), "Alex", false, Team.RED, Paint.RED, 0, -1, 0, 0, 0));
        assertThrows(NullPointerException.class,
                () -> new PaintballParticipant(null, null, "Alex", false, null));
    }

    @Test
    void missingPiecesAreRejected() {
        PaintballParticipant alex = person("Alex", Team.RED);
        PaintballParticipant blair = person("Blair", Team.BLUE);
        assertThrows(NullPointerException.class,
                () -> new PaintballHitEvent(null, "Main", Mode.TEAMS, alex, blair, Weapon.MARKER, true));
        assertThrows(NullPointerException.class,
                () -> new PaintballHitEvent("main", "Main", Mode.TEAMS, null, blair, Weapon.MARKER, true));
        assertThrows(NullPointerException.class,
                () -> new PaintballHitEvent("main", "Main", Mode.TEAMS, alex, blair, null, true));
        assertThrows(NullPointerException.class,
                () -> new PaintballKillEvent("main", "Main", Mode.TEAMS, null, blair, Weapon.MARKER, 1, 1, true, false));
        assertThrows(NullPointerException.class, () -> new PaintballMatchStartEvent("main", "Main", Mode.TEAMS, null));
        List<PaintballParticipant> hole = new ArrayList<>();
        hole.add(null);
        assertThrows(NullPointerException.class, () -> new PaintballMatchStartEvent("main", "Main", Mode.TEAMS, hole));
        assertThrows(NullPointerException.class,
                () -> new PaintballFlagEvent("main", "Main", Mode.CTF, null, alex, Team.RED));
        assertThrows(NullPointerException.class,
                () -> new PaintballFlagEvent("main", "Main", Mode.CTF, PaintballFlagEvent.Action.DROP, alex, null));
    }

    @Test
    void eachEventHasTheHandlerListBukkitLooksUp() throws Exception {
        assertWired(PaintballHitEvent.class, new PaintballHitEvent("main", "Main", Mode.TEAMS,
                person("A", Team.RED), person("B", Team.BLUE), Weapon.MARKER, true));
        assertWired(PaintballKillEvent.class, new PaintballKillEvent("main", "Main", Mode.TEAMS,
                person("A", Team.RED), person("B", Team.BLUE), Weapon.MARKER, 1, 1, true, false));
        assertWired(PaintballMatchStartEvent.class, new PaintballMatchStartEvent("main", "Main", Mode.TEAMS, List.of()));
        assertWired(PaintballMatchEndEvent.class,
                new PaintballMatchEndEvent("main", "Main", Mode.TEAMS, null, null, List.of(), false));
        assertWired(PaintballFlagEvent.class, new PaintballFlagEvent("main", "Main", Mode.CTF,
                PaintballFlagEvent.Action.CAPTURE, person("A", Team.RED), Team.BLUE));

        PaintballHitEvent first = new PaintballHitEvent("main", "Main", Mode.TEAMS,
                person("A", Team.RED), person("B", Team.BLUE), Weapon.MARKER, true);
        PaintballHitEvent second = new PaintballHitEvent("main", "Main", Mode.TEAMS,
                person("A", Team.RED), person("B", Team.BLUE), Weapon.GRENADE, true);
        assertSame(first.getHandlers(), second.getHandlers());

        Set<HandlerList> lists = Set.of(
                PaintballHitEvent.getHandlerList(),
                PaintballKillEvent.getHandlerList(),
                PaintballMatchStartEvent.getHandlerList(),
                PaintballMatchEndEvent.getHandlerList(),
                PaintballFlagEvent.getHandlerList());
        assertEquals(5, lists.size());
    }

    @Test
    void aRegisteredListenerIsOnThatEventAlone() {
        Listener listener = new Listener() {
        };
        RegisteredListener registered = new RegisteredListener(listener, (EventExecutor) (l, event) -> {
        }, EventPriority.NORMAL, plugin(), false);
        PaintballHitEvent.getHandlerList().register(registered);
        try {
            assertEquals(1, PaintballHitEvent.getHandlerList().getRegisteredListeners().length);
            assertSame(registered, PaintballHitEvent.getHandlerList().getRegisteredListeners()[0]);
            assertEquals(0, PaintballKillEvent.getHandlerList().getRegisteredListeners().length);
            assertEquals(0, PaintballFlagEvent.getHandlerList().getRegisteredListeners().length);
        } finally {
            PaintballHitEvent.getHandlerList().unregister(listener);
        }
        assertEquals(0, PaintballHitEvent.getHandlerList().getRegisteredListeners().length);
    }

    /** Bukkit finds listeners by reflecting a public static {@code getHandlerList}. */
    private static void assertWired(Class<? extends Event> type, Event sample) throws Exception {
        Method method = type.getDeclaredMethod("getHandlerList");
        assertTrue(Modifier.isPublic(method.getModifiers()), type.getSimpleName());
        assertTrue(Modifier.isStatic(method.getModifiers()), type.getSimpleName());
        assertEquals(HandlerList.class, method.getReturnType());
        HandlerList list = (HandlerList) method.invoke(null);
        assertSame(list, sample.getHandlers());
        assertTrue(HandlerList.getHandlerLists().contains(list), type.getSimpleName());
        assertFalse(sample.isAsynchronous(), type.getSimpleName());
    }

    private static PaintballParticipant person(String name, Team team) {
        return new PaintballParticipant(null, UUID.randomUUID(), name, false, team);
    }

    private static PaintballParticipant bot(String name, Team team) {
        return new PaintballParticipant(null, UUID.randomUUID(), name, true, team);
    }

    /** A stand-in player. Nothing here calls it; the event only has to hand it back. */
    private static Player player() {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> blank(method.getReturnType()));
    }

    private static Plugin plugin() {
        return (Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class<?>[]{Plugin.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "equals" -> proxy == (args == null ? null : args[0]);
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString", "getName" -> "paintball-events-test";
                    default -> blank(method.getReturnType());
                });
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
