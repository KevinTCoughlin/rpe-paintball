package ai.resourcepack.addons.paintball.game;

import ai.resourcepack.addons.paintball.api.event.PaintballKillEvent;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Streak, multi-kill, first blood, and shutdown, the numbers
 * {@link PaintballKillEvent} is given. Ticks stand in for the match clock.
 */
class MatchStreaksTest {

    private final MatchStreaks streaks = new MatchStreaks();

    @Test
    void firstBloodIsTheFirstKillOfTheMatchAndNobodyElses() {
        UUID alex = UUID.randomUUID();
        UUID blair = UUID.randomUUID();

        MatchStreaks.Result opening = streaks.kill(alex, UUID.randomUUID(), 0);
        MatchStreaks.Result answer = streaks.kill(blair, UUID.randomUUID(), 1);
        MatchStreaks.Result follow = streaks.kill(alex, UUID.randomUUID(), 2);

        assertTrue(opening.firstBlood());
        assertEquals(1, opening.killerStreak());
        assertEquals(1, opening.multiKill());
        assertFalse(opening.shutdown());

        assertFalse(answer.firstBlood());
        assertEquals(1, answer.killerStreak());
        assertEquals(1, answer.multiKill());

        assertFalse(follow.firstBlood());
        assertEquals(2, follow.killerStreak());
        assertEquals(2, follow.multiKill());
    }

    @Test
    void aNewMatchStartsFirstBloodAndTheStreakOver() {
        UUID alex = UUID.randomUUID();
        streaks.kill(alex, UUID.randomUUID(), 0);
        streaks.kill(alex, UUID.randomUUID(), 10);
        streaks.clear();

        MatchStreaks.Result again = streaks.kill(alex, UUID.randomUUID(), 11);
        assertTrue(again.firstBlood());
        assertEquals(1, again.killerStreak());
        assertEquals(1, again.multiKill());
    }

    @Test
    void killsOnTheSameTickAreOneMultiKill() {
        UUID alex = UUID.randomUUID();
        MatchStreaks.Result first = streaks.kill(alex, UUID.randomUUID(), 50);
        MatchStreaks.Result second = streaks.kill(alex, UUID.randomUUID(), 50);
        MatchStreaks.Result third = streaks.kill(alex, UUID.randomUUID(), 50);

        assertTrue(first.firstBlood());
        assertFalse(second.firstBlood());
        assertEquals(1, first.multiKill());
        assertEquals(2, second.multiKill());
        assertEquals(3, third.multiKill());
        assertEquals(3, third.killerStreak());
    }

    @Test
    void theMultiKillWindowIsInclusiveAndTheNextTickStartsOver() {
        UUID alex = UUID.randomUUID();
        streaks.kill(alex, UUID.randomUUID(), 1_000);
        MatchStreaks.Result onWindow = streaks.kill(alex, UUID.randomUUID(),
                1_000 + PaintballKillEvent.MULTI_KILL_WINDOW_TICKS);
        MatchStreaks.Result past = streaks.kill(alex, UUID.randomUUID(),
                1_000 + 2L * PaintballKillEvent.MULTI_KILL_WINDOW_TICKS + 1);

        assertEquals(2, onWindow.multiKill());
        assertEquals(2, onWindow.killerStreak());
        assertEquals(1, past.multiKill());
        assertEquals(3, past.killerStreak());
    }

    @Test
    void aStreakSurvivesAGapThatResetsTheMultiKill() {
        UUID alex = UUID.randomUUID();
        streaks.kill(alex, UUID.randomUUID(), 0);
        MatchStreaks.Result later = streaks.kill(alex, UUID.randomUUID(), PaintballKillEvent.MULTI_KILL_WINDOW_TICKS + 1);

        assertEquals(2, later.killerStreak());
        assertEquals(1, later.multiKill());
        assertFalse(later.firstBlood());
    }

    @Test
    void dyingEndsTheStreakAndTheMultiKillEvenInsideTheWindow() {
        UUID alex = UUID.randomUUID();
        UUID blair = UUID.randomUUID();
        streaks.kill(alex, UUID.randomUUID(), 0);
        streaks.kill(alex, UUID.randomUUID(), 10);
        MatchStreaks.Result death = streaks.kill(blair, alex, 20);
        MatchStreaks.Result back = streaks.kill(alex, UUID.randomUUID(), 30);

        assertEquals(1, death.killerStreak());
        assertFalse(death.shutdown());
        assertEquals(1, back.killerStreak());
        assertEquals(1, back.multiKill());
    }

    @Test
    void sixQuickKillsAreAMonsterKill() {
        UUID alex = UUID.randomUUID();
        MatchStreaks.Result last = streaks.kill(alex, UUID.randomUUID(), 0);
        for (int i = 1; i < 6; i++) last = streaks.kill(alex, UUID.randomUUID(), i);

        assertEquals(6, last.killerStreak());
        assertEquals(6, last.multiKill());
        assertFalse(last.shutdown());
        assertFalse(last.firstBlood());
    }

    @Test
    void shutdownNeedsTheVictimsStreakAtThePublishedLine() {
        UUID victim = UUID.randomUUID();
        for (int i = 0; i < PaintballKillEvent.SHUTDOWN_STREAK - 1; i++) {
            streaks.kill(victim, UUID.randomUUID(), i);
        }
        MatchStreaks.Result early = streaks.kill(UUID.randomUUID(), victim, 100);
        assertFalse(early.shutdown());
        assertEquals(PaintballKillEvent.SHUTDOWN_STREAK - 1, early.victimStreak());

        MatchStreaks next = new MatchStreaks();
        UUID spree = UUID.randomUUID();
        for (int i = 0; i < PaintballKillEvent.SHUTDOWN_STREAK; i++) {
            MatchStreaks.Result built = next.kill(spree, UUID.randomUUID(), i);
            assertFalse(built.shutdown());
            assertEquals(i + 1, built.killerStreak());
        }
        MatchStreaks.Result shut = next.kill(UUID.randomUUID(), spree, 100);
        assertTrue(shut.shutdown());
        assertEquals(PaintballKillEvent.SHUTDOWN_STREAK, shut.victimStreak());
        assertEquals(1, shut.killerStreak());
        assertFalse(shut.firstBlood());

        MatchStreaks.Result after = next.kill(UUID.randomUUID(), spree, 101);
        assertFalse(after.shutdown());
        assertEquals(0, after.victimStreak());
    }
}
