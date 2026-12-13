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
 * A player or bot was hit by paint in a live match: a marker ball, a grenade,
 * or a mine.
 *
 * <p>Spawn protection still fires this, with {@link #isLethal()} false, and
 * the player stays in. A hit that splats them is lethal, and a
 * {@link PaintballKillEvent} for the same shooter and victim follows it.
 * Practice in the lobby is not a match and fires nothing.
 *
 * <p>No work is done here when nobody is listening.
 */
public final class PaintballHitEvent extends PaintballEvent {
    private static final HandlerList HANDLERS = new HandlerList();

    private final PaintballParticipant shooter;
    private final PaintballParticipant victim;
    private final Weapon weapon;
    private final boolean lethal;

    public PaintballHitEvent(String arenaId, String arenaName, Mode mode, PaintballParticipant shooter,
            PaintballParticipant victim, Weapon weapon, boolean lethal) {
        super(arenaId, arenaName, mode);
        this.shooter = Objects.requireNonNull(shooter, "shooter");
        this.victim = Objects.requireNonNull(victim, "victim");
        this.weapon = Objects.requireNonNull(weapon, "weapon");
        this.lethal = lethal;
    }

    /** Who fired, threw, or set the mine. The player inside may be null when they are a bot. */
    public PaintballParticipant getShooter() {
        return shooter;
    }

    public Player getShooterPlayer() {
        return shooter.getPlayer();
    }

    public UUID getShooterId() {
        return shooter.getUniqueId();
    }

    public String getShooterName() {
        return shooter.getName();
    }

    public boolean isShooterBot() {
        return shooter.isBot();
    }

    /** The shooter's team, or null in a free for all. */
    public Team getShooterTeam() {
        return shooter.getTeam();
    }

    /** Who the paint hit. The player inside may be null when they are a bot. */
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

    /** True when this hit splatted them. Spawn protection is a hit and not lethal. */
    public boolean isLethal() {
        return lethal;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
