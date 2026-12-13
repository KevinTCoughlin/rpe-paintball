package ai.resourcepack.addons.paintball.api;

import ai.resourcepack.addons.paintball.team.Paint;
import ai.resourcepack.addons.paintball.team.Team;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

/**
 * One player or bot in a match, snapshotted onto an event.
 *
 * <p>The snapshot is taken when the event is fired and does not change
 * afterwards. A bot has no {@link Player}: {@link #getPlayer()} is null and
 * {@link #isBot()} is true, while the id and the name are still set. A person
 * who has disconnected is not a bot: {@link #isBot()} is false,
 * {@link #getPlayer()} is null, and {@link #getUniqueId()} is who they were.
 *
 * <p>In a free for all {@link #getTeam()} is null and {@link #getPaint()} is
 * their own colour. In a team mode the team is red or blue and the paint is
 * that team's. There is no life pool: players respawn, and {@link #getDeaths()}
 * is how many times they have been splatted in this match. The counters are
 * this match only, not the lifetime totals in {@code stats.json}.
 *
 * <p>{@link #getPlayer()} is a live Bukkit object. Use it on the server
 * thread. The id, the name, the team, the paint, and the counters are plain
 * values and are safe to read from another thread.
 */
public final class PaintballParticipant {
    private final Player player;
    private final UUID uniqueId;
    private final String name;
    private final boolean bot;
    private final Team team;
    private final Paint paint;
    private final int kills;
    private final int deaths;
    private final int shots;
    private final int hits;
    private final int captures;

    /**
     * A participant with no paint and no match counters.
     *
     * <p>The match itself uses {@link #PaintballParticipant(Player, UUID, String, boolean, Team, Paint, int, int, int, int, int)}
     * so the paint and the counters are filled in. This constructor remains
     * for callers that only have the identity.
     *
     * @param player the online player, or null for a bot or anyone no longer online
     * @param uniqueId their id, never null
     * @param name their name, never null or blank
     * @param bot true when a computer player is standing in
     * @param team red or blue, or null in a free for all
     */
    public PaintballParticipant(@Nullable Player player, @NotNull UUID uniqueId, @NotNull String name, boolean bot,
            @Nullable Team team) {
        this(player, uniqueId, name, bot, team, null, 0, 0, 0, 0, 0);
    }

    /**
     * A participant as the match snapshots them onto an event.
     *
     * @param player the online player, or null for a bot or anyone no longer online
     * @param uniqueId their id, never null
     * @param name their name, never null or blank
     * @param bot true when a computer player is standing in
     * @param team red or blue, or null in a free for all
     * @param paint the paint they wear and fire, or null when they have none yet
     * @param kills splats they have scored this match, counting a kill event they are the killer of
     * @param deaths times they have been splatted this match, counting a kill event they are the victim of
     * @param shots balls they have fired this match
     * @param hits shots that connected this match
     * @param captures flags they have brought home this match, counting a capture they just scored
     * @throws NullPointerException if {@code uniqueId} or {@code name} is null
     * @throws IllegalArgumentException if {@code name} is blank or any counter is negative
     */
    public PaintballParticipant(@Nullable Player player, @NotNull UUID uniqueId, @NotNull String name, boolean bot,
            @Nullable Team team, @Nullable Paint paint, int kills, int deaths, int shots, int hits, int captures) {
        this.player = player;
        this.uniqueId = Objects.requireNonNull(uniqueId, "uniqueId");
        this.name = text(name, "name");
        this.bot = bot;
        this.team = team;
        this.paint = paint;
        this.kills = count(kills, "kills");
        this.deaths = count(deaths, "deaths");
        this.shots = count(shots, "shots");
        this.hits = count(hits, "hits");
        this.captures = count(captures, "captures");
    }

    /**
     * The online player, or null for a bot and for anyone no longer online.
     *
     * <p>Null does not mean bot. Check {@link #isBot()}. The player is not
     * safe to use off the server thread.
     */
    public @Nullable Player getPlayer() {
        return player;
    }

    /** Their id. Set for a bot and for a player who has already disconnected. */
    public @NotNull UUID getUniqueId() {
        return uniqueId;
    }

    /** Their name, as it was when the snapshot was taken. */
    public @NotNull String getName() {
        return name;
    }

    /** True when a computer player is standing in for this participant. */
    public boolean isBot() {
        return bot;
    }

    /** Red or blue, or null in a free for all. */
    public @Nullable Team getTeam() {
        return team;
    }

    /**
     * The paint they wear and fire, or null when this snapshot was built
     * without one. In a team mode it is the team's colour. In a free for all
     * it is their own, which is how an announcer colours a name when
     * {@link #getTeam()} is null.
     */
    public @Nullable Paint getPaint() {
        return paint;
    }

    /** Splats they have scored this match. On a kill event this includes that kill. */
    public int getKills() {
        return kills;
    }

    /**
     * Times they have been splatted this match. On a kill event this includes
     * that death. Players respawn: this is not a life pool running out.
     */
    public int getDeaths() {
        return deaths;
    }

    /** Balls they have fired this match. */
    public int getShots() {
        return shots;
    }

    /** Shots that connected this match. A protected hit has not been counted yet. */
    public int getHits() {
        return hits;
    }

    /** Flags they have brought home this match. On a capture event this includes that capture. */
    public int getCaptures() {
        return captures;
    }

    /**
     * Hits per hundred shots this match, or 0 when they have not fired.
     * The same rounding as the scoreboard.
     */
    public int getAccuracy() {
        return shots == 0 ? 0 : (int) Math.round(hits * 100.0 / shots);
    }

    private static @NotNull String text(@Nullable String value, @NotNull String label) {
        if (value == null) throw new NullPointerException(label);
        if (value.isBlank()) throw new IllegalArgumentException(label + " is blank");
        return value;
    }

    private static int count(int value, @NotNull String label) {
        if (value < 0) throw new IllegalArgumentException(label + " is negative");
        return value;
    }
}
