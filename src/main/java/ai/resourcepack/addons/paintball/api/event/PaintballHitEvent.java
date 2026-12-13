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
 * A player or bot was hit by paint in a live match: a marker ball, a grenade,
 * or a mine.
 *
 * <p>Spawn protection still fires this, with {@link #isLethal()} false, and
 * the player stays in. Their counters on {@link #getShooter()} and
 * {@link #getVictim()} do not include a protected hit. A hit that splats them
 * is lethal, the counters include it, and a {@link PaintballKillEvent} for
 * the same shooter and victim follows it before a flag they were carrying
 * drops and before a kill limit can end the match. Practice in the lobby is
 * not a match and fires nothing.
 *
 * <p>{@link #getShooterPlayer()} and {@link #getVictimPlayer()} are null for
 * a bot, and for a person who has already disconnected. The id and the name
 * are still set; {@link PaintballParticipant#isBot()} tells the two apart.
 * The weapon is {@link Weapon#MARKER}, {@link Weapon#GRENADE}, or
 * {@link Weapon#MINE}, not the marker's skin.
 *
 * <p>No work is done here when nobody is listening. The event is synchronous
 * and is not cancellable.
 */
public final class PaintballHitEvent extends PaintballEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    private final PaintballParticipant shooter;
    private final PaintballParticipant victim;
    private final Weapon weapon;
    private final boolean lethal;

    /**
     * A hit whose team score and clock are zero.
     * The match uses the constructor that sets them.
     *
     * @throws NullPointerException if the arena, the mode, either participant, or the weapon is null
     * @throws IllegalArgumentException if an arena string is blank
     */
    public PaintballHitEvent(@NotNull String arenaId, @NotNull String arenaName, @NotNull Mode mode,
            @NotNull PaintballParticipant shooter, @NotNull PaintballParticipant victim, @NotNull Weapon weapon,
            boolean lethal) {
        this(arenaId, arenaName, mode, shooter, victim, weapon, lethal, 0, 0, 0);
    }

    /**
     * @param lethal true when this hit splatted them; spawn protection is a hit and not lethal
     * @param redScore red's score after this hit has been counted, or 0 in a free for all
     * @param blueScore blue's score after this hit has been counted, or 0 in a free for all
     * @param secondsRemaining whole seconds left on the match clock
     * @throws NullPointerException if the arena, the mode, either participant, or the weapon is null
     * @throws IllegalArgumentException if an arena string is blank or a score or the clock is negative
     */
    public PaintballHitEvent(@NotNull String arenaId, @NotNull String arenaName, @NotNull Mode mode,
            @NotNull PaintballParticipant shooter, @NotNull PaintballParticipant victim, @NotNull Weapon weapon,
            boolean lethal, int redScore, int blueScore, int secondsRemaining) {
        super(arenaId, arenaName, mode, redScore, blueScore, secondsRemaining);
        this.shooter = Objects.requireNonNull(shooter, "shooter");
        this.victim = Objects.requireNonNull(victim, "victim");
        this.weapon = Objects.requireNonNull(weapon, "weapon");
        this.lethal = lethal;
    }

    /** Who fired, threw, or set the mine. Never null. The player inside may be. */
    public @NotNull PaintballParticipant getShooter() {
        return shooter;
    }

    /**
     * The shooter's player, or null when they are a bot or no longer online.
     * Not safe to use off the server thread.
     */
    public @Nullable Player getShooterPlayer() {
        return shooter.getPlayer();
    }

    /** The shooter's id. Set for a bot and for a player who has disconnected. */
    public @NotNull UUID getShooterId() {
        return shooter.getUniqueId();
    }

    /** The shooter's name. */
    public @NotNull String getShooterName() {
        return shooter.getName();
    }

    /** True when a computer player fired, threw, or set the mine. */
    public boolean isShooterBot() {
        return shooter.isBot();
    }

    /** The shooter's team, or null in a free for all. */
    public @Nullable Team getShooterTeam() {
        return shooter.getTeam();
    }

    /** Who the paint hit. Never null. The player inside may be. */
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

    /** True when a computer player was hit. */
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

    /** True when this hit splatted them. Spawn protection is a hit and not lethal. */
    public boolean isLethal() {
        return lethal;
    }

    /** Bukkit's list for this event. The same list for every instance. */
    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * The list Bukkit finds by reflecting this method. Registering here
     * listens to hits and to nothing else.
     */
    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
