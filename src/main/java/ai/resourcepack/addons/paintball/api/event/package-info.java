/**
 * Bukkit events for a paintball match.
 *
 * <p>Five events, all synchronous, all fired on the server thread, none of
 * them cancellable. The hit, the kill, or the flag has already been counted
 * by the time a listener runs. Register with {@code @EventHandler} the same
 * way as any other Bukkit event. If nobody is listening, the match does not
 * build an event and does not call the plugin manager.
 *
 * <p>{@link ai.resourcepack.addons.paintball.api.event.PaintballEvent} is the
 * common part (arena, mode, score, time left). It has no handler list of its
 * own: Bukkit looks {@code getHandlerList} up on the concrete class, and each
 * event keeps its own. Listen to the five events, not to this base.
 *
 * @see ai.resourcepack.addons.paintball.api.event.PaintballHitEvent
 * @see ai.resourcepack.addons.paintball.api.event.PaintballKillEvent
 * @see ai.resourcepack.addons.paintball.api.event.PaintballMatchStartEvent
 * @see ai.resourcepack.addons.paintball.api.event.PaintballMatchEndEvent
 * @see ai.resourcepack.addons.paintball.api.event.PaintballFlagEvent
 */
package ai.resourcepack.addons.paintball.api.event;
