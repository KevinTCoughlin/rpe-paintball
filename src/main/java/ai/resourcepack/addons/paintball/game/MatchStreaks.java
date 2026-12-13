package ai.resourcepack.addons.paintball.game;

import ai.resourcepack.addons.paintball.api.event.PaintballKillEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Streak, multi-kill, first blood, and shutdown for one match.
 *
 * <p>A multi-kill is how many kills this player has landed with no more than
 * {@link PaintballKillEvent#MULTI_KILL_WINDOW_TICKS} between one and the next.
 * Dying ends the streak and the multi-kill run. First blood is the first kill
 * of the match, whoever gets it. The numbers are the ones
 * {@link PaintballKillEvent} publishes, so a listener and this bookkeeping
 * cannot drift apart.
 */
final class MatchStreaks {
    private boolean blood;
    private final Map<UUID, Integer> streak = new HashMap<>();
    private final Map<UUID, Integer> burst = new HashMap<>();
    private final Map<UUID, Long> last = new HashMap<>();

    /** One elimination. The victim's streak is read first, then cleared. */
    Result kill(UUID killer, UUID victim, long tick) {
        Objects.requireNonNull(killer, "killer");
        Objects.requireNonNull(victim, "victim");
        int victimStreak = streak.getOrDefault(victim, 0);
        boolean shutdown = victimStreak >= PaintballKillEvent.SHUTDOWN_STREAK;
        died(victim);

        int killerStreak = streak.getOrDefault(killer, 0) + 1;
        streak.put(killer, killerStreak);

        int multi = 1;
        Long prev = last.get(killer);
        if (prev != null && tick >= prev && tick - prev <= PaintballKillEvent.MULTI_KILL_WINDOW_TICKS) {
            multi = burst.getOrDefault(killer, 1) + 1;
        }
        burst.put(killer, multi);
        last.put(killer, tick);

        boolean firstBlood = !blood;
        blood = true;
        return new Result(killerStreak, multi, firstBlood, shutdown, victimStreak);
    }

    /** A new match: streaks, multi-kills, and first blood all start over. */
    void clear() {
        blood = false;
        streak.clear();
        burst.clear();
        last.clear();
    }

    private void died(UUID id) {
        streak.remove(id);
        burst.remove(id);
        last.remove(id);
    }

    /**
     * What {@link PaintballKillEvent} publishes for one splat.
     * {@code victimStreak} is the victim's streak before this death cleared it.
     */
    record Result(int killerStreak, int multiKill, boolean firstBlood, boolean shutdown, int victimStreak) {
    }
}
