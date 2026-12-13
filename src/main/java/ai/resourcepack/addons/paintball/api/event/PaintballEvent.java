package ai.resourcepack.addons.paintball.api.event;

import ai.resourcepack.addons.paintball.game.Mode;
import org.bukkit.event.Event;

import java.util.Objects;

/**
 * Arena and mode shared by every paintball event.
 *
 * <p>Listen to the concrete events. This class has no handler list of its
 * own, and a listener cannot cancel any of them: the match has already
 * counted the hit, the kill, or the flag.
 */
public abstract class PaintballEvent extends Event {
    private final String arenaId;
    private final String arenaName;
    private final Mode mode;

    protected PaintballEvent(String arenaId, String arenaName, Mode mode) {
        // Synchronous: the match runs on the main thread, and so do these.
        super(false);
        this.arenaId = Objects.requireNonNull(arenaId, "arenaId");
        this.arenaName = Objects.requireNonNull(arenaName, "arenaName");
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    /** The arena's id, the key it is stored and joined by. */
    public final String getArenaId() {
        return arenaId;
    }

    /** The arena's display name, or its id when it has none. */
    public final String getArenaName() {
        return arenaName;
    }

    /** The mode this match is being played. */
    public final Mode getMode() {
        return mode;
    }
}
