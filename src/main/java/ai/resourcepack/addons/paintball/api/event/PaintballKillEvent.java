package ai.resourcepack.addons.paintball.api.event;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.game.Mode;
import ai.resourcepack.addons.paintball.game.Weapon;
import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

import java.util.Objects;
import java.util.UUID;

/**
 * A splat that counted: the victim is out until they respawn.
 *
 * <p>Fired just after {@link PaintballHitEvent} for the same lethal hit, and
 * before a flag they were carrying drops and before the match ends if this
 * splat reached the limit. One shot is one kill in this game, so a lethal
 * hit and a kill are the same moment. The killer's streak, the multi-kill,
 * first blood, and shutdown are for this match only and start over when the
 * next one is dealt.
 *
 * <p>{@link #getMultiKill()} counts this kill. A run keeps going while each
 * kill lands within four seconds ({@value #MULTI_KILL_WINDOW_TICKS} server
 * ticks) of the previous one, and a death starts it over: 2 is a Double
 * Kill, 3 a Triple Kill, 4 a Multi Kill, 5 an Ultra Kill, and 6 or more a
 * Monster Kill. {@link #isShutdown()} is true when the victim's own streak
 * was at least {@value #SHUTDOWN_STREAK}. {@link #isFirstBlood()} is true
 * only for the first kill of the match.
 */
public final class PaintballKillEvent extends PaintballEvent {
    /** Ticks that still belong to the same multi-kill. 20 ticks a second, so this is four seconds. */
    public static final int MULTI_KILL_WINDOW_TICKS = 80;

    /** A victim on a streak this long or longer makes the kill a shutdown. */
    public static final int SHUTDOWN_STREAK = 3;

    private static final HandlerList HANDLERS = new HandlerList();

    private final PaintballParticipant killer;
    private final PaintballParticipant victim;
    private final Weapon weapon;
    private final int killerStreak;
    private final int multiKill;
    private final boolean firstBlood;
    private final boolean shutdown;

    public PaintballKillEvent(String arenaId, String arenaName, Mode mode, PaintballParticipant killer,
            PaintballParticipant victim, Weapon weapon, int killerStreak, int multiKill, boolean firstBlood,
            boolean shutdown) {
        super(arenaId, arenaName, mode);
        this.killer = Objects.requireNonNull(killer, "killer");
        this.victim = Objects.requireNonNull(victim, "victim");
        this.weapon = Objects.requireNonNull(weapon, "weapon");
        this.killerStreak = killerStreak;
        this.multiKill = multiKill;
        this.firstBlood = firstBlood;
        this.shutdown = shutdown;
    }

    /** Who got the kill. The player inside may be null when they are a bot. */
    public PaintballParticipant getKiller() {
        return killer;
    }

    public Player getKillerPlayer() {
        return killer.getPlayer();
    }

    public UUID getKillerId() {
        return killer.getUniqueId();
    }

    public String getKillerName() {
        return killer.getName();
    }

    public boolean isKillerBot() {
        return killer.isBot();
    }

    /** The killer's team, or null in a free for all. */
    public Team getKillerTeam() {
        return killer.getTeam();
    }

    /** Who was splatted. The player inside may be null when they are a bot. */
    public PaintballParticipant getVictim() {
        return victim;
    }

    public Player getVictimPlayer() {
        return victim.getPlayer();
    }

    public UUID getVictimId() {
        return victim.getUniqueId();
    }

    public String getVictimName() {
        return victim.getName();
    }

    public boolean isVictimBot() {
        return victim.isBot();
    }

    /** The victim's team, or null in a free for all. */
    public Team getVictimTeam() {
        return victim.getTeam();
    }

    /** Marker, grenade, or mine. */
    public Weapon getWeapon() {
        return weapon;
    }

    /** Kills by this killer since their last death in this match, counting this one. */
    public int getKillerStreak() {
        return killerStreak;
    }

    /**
     * Kills in the current quick run, counting this one. 1 is a single kill;
     * see the class note for Double through Monster.
     */
    public int getMultiKill() {
        return multiKill;
    }

    /** True only for the first kill of this match. */
    public boolean isFirstBlood() {
        return firstBlood;
    }

    /** True when the victim had a streak of at least {@value #SHUTDOWN_STREAK}. */
    public boolean isShutdown() {
        return shutdown;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
