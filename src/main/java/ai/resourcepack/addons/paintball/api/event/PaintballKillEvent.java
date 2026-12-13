package ai.resourcepack.addons.paintball.api.event;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.game.Mode;
import ai.resourcepack.addons.paintball.game.Weapon;
import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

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
 * was at least {@value #SHUTDOWN_STREAK}; {@link #getVictimStreak()} is that
 * streak, including when it was too short to be a shutdown.
 * {@link #isFirstBlood()} is true only for the first kill of the match.
 *
 * <p>The killer's {@link PaintballParticipant#getKills()} and the victim's
 * {@link PaintballParticipant#getDeaths()} already include this splat. In a
 * team mode {@link #getScore(Team)} is the team score after the kill. In a
 * free for all both team scores are 0 and the player's kills are the score.
 * There is no life pool: the victim respawns, and the death counter is the
 * record of it.
 *
 * <p>The event is synchronous and is not cancellable.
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
    private final int victimStreak;

    /**
     * A kill whose victim streak, team score, and clock are zero.
     * The match uses the constructor that sets them. {@code shutdown} is
     * whatever the caller passes; it is not checked against the victim streak.
     *
     * @throws NullPointerException if the arena, the mode, either participant, or the weapon is null
     * @throws IllegalArgumentException if an arena string is blank or a streak or the multi-kill is negative
     */
    public PaintballKillEvent(@NotNull String arenaId, @NotNull String arenaName, @NotNull Mode mode,
            @NotNull PaintballParticipant killer, @NotNull PaintballParticipant victim, @NotNull Weapon weapon,
            int killerStreak, int multiKill, boolean firstBlood, boolean shutdown) {
        this(arenaId, arenaName, mode, killer, victim, weapon, killerStreak, multiKill, firstBlood, shutdown, 0, 0, 0, 0);
    }

    /**
     * @param killerStreak kills by this killer since their last death, counting this one
     * @param multiKill kills in the current quick run, counting this one
     * @param firstBlood true only for the first kill of the match
     * @param shutdown true when {@code victimStreak} was at least {@link #SHUTDOWN_STREAK}
     * @param victimStreak the victim's streak before this death, 0 when they had none
     * @param redScore red's score after this kill, or 0 in a free for all
     * @param blueScore blue's score after this kill, or 0 in a free for all
     * @param secondsRemaining whole seconds left on the match clock
     * @throws NullPointerException if the arena, the mode, either participant, or the weapon is null
     * @throws IllegalArgumentException if an arena string is blank or a number is negative
     */
    public PaintballKillEvent(@NotNull String arenaId, @NotNull String arenaName, @NotNull Mode mode,
            @NotNull PaintballParticipant killer, @NotNull PaintballParticipant victim, @NotNull Weapon weapon,
            int killerStreak, int multiKill, boolean firstBlood, boolean shutdown, int victimStreak, int redScore,
            int blueScore, int secondsRemaining) {
        super(arenaId, arenaName, mode, redScore, blueScore, secondsRemaining);
        this.killer = Objects.requireNonNull(killer, "killer");
        this.victim = Objects.requireNonNull(victim, "victim");
        this.weapon = Objects.requireNonNull(weapon, "weapon");
        this.killerStreak = count(killerStreak, "killerStreak");
        this.multiKill = count(multiKill, "multiKill");
        this.firstBlood = firstBlood;
        this.shutdown = shutdown;
        this.victimStreak = count(victimStreak, "victimStreak");
    }

    /** Who got the kill. Never null. The player inside may be. */
    public @NotNull PaintballParticipant getKiller() {
        return killer;
    }

    /**
     * The killer's player, or null when they are a bot or no longer online.
     * Not safe to use off the server thread.
     */
    public @Nullable Player getKillerPlayer() {
        return killer.getPlayer();
    }

    /** The killer's id. Set for a bot and for a player who has disconnected. */
    public @NotNull UUID getKillerId() {
        return killer.getUniqueId();
    }

    /** The killer's name. */
    public @NotNull String getKillerName() {
        return killer.getName();
    }

    /** True when a computer player got the kill. */
    public boolean isKillerBot() {
        return killer.isBot();
    }

    /** The killer's team, or null in a free for all. */
    public @Nullable Team getKillerTeam() {
        return killer.getTeam();
    }

    /** Who was splatted. Never null. The player inside may be. */
    public @NotNull PaintballParticipant getVictim() {
        return victim;
    }

    /**
     * The victim's player, or null when they are a bot or no longer online.
     * Not safe to use off the server thread.
     */
    public @Nullable Player getVictimPlayer() {
        return victim.getPlayer();
    }

    /** The victim's id. Set for a bot and for a player who has disconnected. */
    public @NotNull UUID getVictimId() {
        return victim.getUniqueId();
    }

    /** The victim's name. */
    public @NotNull String getVictimName() {
        return victim.getName();
    }

    /** True when a computer player was splatted. */
    public boolean isVictimBot() {
        return victim.isBot();
    }

    /** The victim's team, or null in a free for all. */
    public @Nullable Team getVictimTeam() {
        return victim.getTeam();
    }

    /** Marker, grenade, or mine. */
    public @NotNull Weapon getWeapon() {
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

    /**
     * The victim's streak before this death cleared it. 0 when they had none.
     * {@link #isShutdown()} is this number at or above {@value #SHUTDOWN_STREAK}.
     */
    public int getVictimStreak() {
        return victimStreak;
    }

    /** Bukkit's list for this event. The same list for every instance. */
    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * The list Bukkit finds by reflecting this method. Registering here
     * listens to kills and to nothing else.
     */
    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }

    private static int count(int value, @NotNull String label) {
        if (value < 0) throw new IllegalArgumentException(label + " is negative");
        return value;
    }
}
