package ai.resourcepack.addons.paintball.game;

/**
 * What a splat was made with. The kill feed draws its icon, and the public
 * hit and kill events publish it.
 *
 * <p>This is the kind of weapon, not the marker's skin. The colour is the
 * shooter's paint.
 */
public enum Weapon {
    /** The marker: hold to fire, one ball. */
    MARKER,
    /** A grenade. */
    GRENADE,
    /** A paint mine. The kill feed draws it with the grenade's icon. */
    MINE
}
