# Developer Event API

Paintball tells other plugins what a match is doing through five Bukkit
events. A stats plugin, an announcer, or a Discord bridge subscribes the
same way it would to `PlayerJoinEvent`. The match has already counted the
hit, the kill, or the flag by the time a listener runs, so the events are
not cancellable.

The classes live in `ai.resourcepack.addons.paintball.api.event`. A player or
a bot on an event is a `ai.resourcepack.addons.paintball.api.PaintballParticipant`.

## Depending on Paintball

Paintball has to be on the server. Your plugin does not shade it.

`plugin.yml`:

```yaml
depend: [RPEPaintball]
```

Use `softdepend` instead when Paintball is optional, and check that the
plugin is loaded before you register the listener.

Gradle, once you have published it locally (see [Building the jars](#building-the-jars)):

```gradle
dependencies {
    compileOnly 'ai.resourcepack.addons:paintball:0.5.2'
}
```

Or point `compileOnly` at `build/libs/RPE-paintball-<version>.jar`. The
version is the one in `build.gradle`.

That jar is the plugin jar. Adventure inside it is relocated, so call
`Team.bukkitColor()`, `Paint.bukkitColor()`, `id()`, and `display()` rather
than `color()` or `light()`. Those two return Adventure's `TextColor`, and in
this jar that type lives under Paintball's relocated package. The events
themselves do not use Adventure.

## Listening

```java
import ai.resourcepack.addons.paintball.api.event.PaintballKillEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public final class AnnounceKills implements Listener {
    @EventHandler
    public void onKill(PaintballKillEvent event) {
        if (event.isKillerBot()) return;
        String line = event.getKillerName() + " splatted " + event.getVictimName();
        if (event.getMode().teams()) {
            line += " (" + event.getRedScore() + "-" + event.getBlueScore() + ")";
        }
        // send line
    }
}
```

Register it from your plugin's `onEnable`:

```java
getServer().getPluginManager().registerEvents(new AnnounceKills(), this);
```

Kotlin sees the nullability annotations. `getShooterPlayer()` is `Player?`;
`getShooter()` is not null.

```kotlin
@EventHandler
fun onHit(event: PaintballHitEvent) {
    val shooter: Player? = event.shooterPlayer
    val name: String = event.shooterName
}
```

A listener runs on the server thread, inline, before the match drops a flag
or ends on a limit. Return quickly. A listener that throws is logged and
skipped: the splat stays counted, and the next listener still runs.

The snapshot (ids, names, teams, paint, scores, the roster) is immutable.
It is safe to hand to another thread. Do not call methods on `Player` off
the server thread. `getPlayers()` is a copy, and it cannot be modified.

## The five events

All of them extend `PaintballEvent`.

| Method | What it is |
|---|---|
| `getArenaId()` | The arena's id, which is also the game id |
| `getArenaName()` | Display name, or the id when the arena has none |
| `getMode()` | `Mode.TEAMS`, `Mode.FFA`, or `Mode.CTF` |
| `getScore(Team)`, `getRedScore()`, `getBlueScore()` | Kills in team deathmatch, captures in capture the flag, and 0 in a free for all |
| `getSecondsRemaining()` | Whole seconds left on the clock, rounded up the way the HUD does |

`getScore` on a free-for-all kill is 0. The player's own kills are
`PaintballParticipant.getKills()`.

There is no life pool. Players respawn. `getDeaths()` is how many times they
have been splatted in this match, not how many lives they have left.

### PaintballHitEvent

Paint from a marker, a grenade, or a mine connects in a live match. Spawn
protection still fires it, with `isLethal()` false, and that hit is not in
the counters yet. A splat is lethal. `PaintballKillEvent` for the same
shooter and victim follows it. Practice in the lobby fires nothing.

`getWeapon()` is `Weapon.MARKER`, `Weapon.GRENADE`, or `Weapon.MINE`. It is
the kind of weapon, not the marker's skin. The colour is the participant's
paint.

### PaintballKillEvent

The elimination. Fired after the lethal hit and before a carried flag drops
or a kill limit ends the match.

| Method | What it is |
|---|---|
| `getKillerStreak()` | Kills since their last death, counting this one |
| `getMultiKill()` | Kills in the current quick run, counting this one |
| `isFirstBlood()` | True only for the first kill of the match |
| `isShutdown()` | True when the victim's streak was 3 or more |
| `getVictimStreak()` | That streak, including when it was too short to be a shutdown |

`MULTI_KILL_WINDOW_TICKS` is 80 (four seconds). A death starts the run over.
2 is a Double Kill, 3 a Triple Kill, 4 a Multi Kill, 5 an Ultra Kill, and 6
or more a Monster Kill. `SHUTDOWN_STREAK` is 3.

The killer's `getKills()` and the victim's `getDeaths()` already include this
splat. In a team mode `getRedScore()` and `getBlueScore()` are the score
after the kill.

### PaintballMatchStartEvent

Fired once, when the freeze countdown ends and play begins. Not when the
countdown starts. `getPlayers()` is everyone still in, players and bots.
`getSecondsRemaining()` is the full match length. Both team scores are 0.

### PaintballMatchEndEvent

Fired when the clock runs out, a limit is reached, or somebody runs
`/pb stop`. Also fired when a live match is abandoned (the last player
leaves, or the plugin stops) and there is no result. It fires once.

Check `isAbandoned()` before the winner. An abandoned match is not a draw,
and `getWinner()` and `getChampion()` are null. A draw is `isDraw()`: the
match finished level. Team modes set `getWinner()` and leave `getChampion()`
null. A free for all does the opposite.

`getPlayers()` includes anyone who had already left, and bots. Their
`getKills()`, `getDeaths()`, `getShots()`, `getHits()`, and `getCaptures()`
are this match's totals. Team scores are the final score, including how far
an abandoned match got. `getSecondsRemaining()` is whatever the clock still
had.

### PaintballFlagEvent

Capture the flag only. `Action` is `PICKUP`, `DROP`, `CAPTURE`, or `RETURN`.

`getFlagTeam()` is whose flag it is. On a pickup that is the other team's,
not the carrier's. `getActor()` is null only when a dropped flag returns
itself because it lay there long enough. A drop because the carrier quit
still has an actor: `getActorPlayer()` may be null, and `getActorId()` is
who dropped it.

On `CAPTURE`, `getScore` already includes the point, and the actor's
`getCaptures()` does too. If that point reaches the limit,
`PaintballMatchEndEvent` follows this one. Clearing the flags because the
match ended does not fire a flag event.

## Players, bots, and disconnects

`PaintballParticipant`:

| Method | What it is |
|---|---|
| `getUniqueId()`, `getName()` | Always set, including for a bot and for someone who has disconnected |
| `getPlayer()` | The online player, or null. Not safe to use off the server thread |
| `isBot()` | True only for a computer player. A disconnected person is not a bot |
| `getTeam()` | Red or blue, or null in a free for all |
| `getPaint()` | The colour they wear and fire. In a free for all this is how you colour a name |
| `getKills()`, `getDeaths()`, `getShots()`, `getHits()`, `getCaptures()` | This match only, not the lifetime totals in `stats.json` |
| `getAccuracy()` | Hits per hundred shots, or 0 when they have not fired |

## What does not fire

- Practice in the lobby. Nothing there counts.
- The freeze countdown starting. The start event is the moment play begins.
- Flags being cleared because the match ended.
- A second end event. Ending an already-ended match stays quiet.

## Building the jars

```bash
./gradlew build                 # build/libs/RPE-paintball-<version>.jar
./gradlew sourcesJar javadocJar # the same name, classifiers -sources and -javadoc
./gradlew publishToMavenLocal   # ai.resourcepack.addons:paintball:<version>
```

`publishToMavenLocal` publishes the plugin jar plus the sources and javadoc
jars. It is not part of `build`, and it does not upload anywhere.
