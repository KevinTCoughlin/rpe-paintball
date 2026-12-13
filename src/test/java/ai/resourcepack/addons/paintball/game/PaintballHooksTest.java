package ai.resourcepack.addons.paintball.game;

import ai.resourcepack.addons.paintball.api.PaintballParticipant;
import ai.resourcepack.addons.paintball.api.event.PaintballFlagEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballHitEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballKillEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballMatchEndEvent;
import ai.resourcepack.addons.paintball.api.event.PaintballMatchStartEvent;
import ai.resourcepack.addons.paintball.team.Paint;
import ai.resourcepack.addons.paintball.team.Team;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The hook in front of the events. With nobody listening it must not touch
 * the game, and a bot must become a participant without a player lookup.
 */
class PaintballHooksTest {

    @Test
    void noListenerDoesNotTouchTheGame() {
        assertEquals(0, PaintballHitEvent.getHandlerList().getRegisteredListeners().length);
        assertEquals(0, PaintballKillEvent.getHandlerList().getRegisteredListeners().length);
        assertEquals(0, PaintballMatchStartEvent.getHandlerList().getRegisteredListeners().length);
        assertEquals(0, PaintballMatchEndEvent.getHandlerList().getRegisteredListeners().length);
        assertEquals(0, PaintballFlagEvent.getHandlerList().getRegisteredListeners().length);

        ApiEvents.hit(null, null, null, null, true);
        ApiEvents.kill(null, null, null, null, null);
        ApiEvents.matchStart(null);
        ApiEvents.matchEnd(null, true);
        ApiEvents.flag(null, PaintballFlagEvent.Action.DROP, null, null);
    }

    @Test
    void aBotIsAParticipantWithNoPlayer() {
        UUID id = UUID.randomUUID();
        GamePlayer bot = new GamePlayer(id, "Bot 1");
        bot.bot = new Bot();
        bot.team = Team.RED;

        PaintballParticipant participant = Participants.of(bot);

        assertEquals(id, participant.getUniqueId());
        assertEquals("Bot 1", participant.getName());
        assertTrue(participant.isBot());
        assertNull(participant.getPlayer());
        assertEquals(Team.RED, participant.getTeam());
    }

    @Test
    void aMissingPlayerIsAMissingParticipant() {
        assertNull(Participants.of(null));
    }

    @Test
    void theRosterKeepsBotsAndSkipsAnyoneNotInTheMatch() {
        GamePlayer waiting = new GamePlayer(UUID.randomUUID(), "Waiting");
        GamePlayer gone = new GamePlayer(UUID.randomUUID(), "Gone");
        gone.paint = Paint.RED;
        gone.team = Team.RED;
        gone.left = true;
        GamePlayer bot = new GamePlayer(UUID.randomUUID(), "Bot 2");
        bot.bot = new Bot();
        bot.paint = Paint.BLUE;
        bot.team = Team.BLUE;

        List<PaintballParticipant> playing = Participants.roster(List.of(waiting, gone, bot), false);
        assertEquals(1, playing.size());
        assertEquals("Bot 2", playing.get(0).getName());
        assertTrue(playing.get(0).isBot());
        assertNull(playing.get(0).getPlayer());
        assertThrows(UnsupportedOperationException.class, () -> playing.clear());

        List<PaintballParticipant> everyone = Participants.roster(List.of(waiting, gone, bot), true);
        assertEquals(2, everyone.size());
        assertEquals("Gone", everyone.get(0).getName());
        assertFalse(everyone.get(0).isBot());
        assertEquals("Bot 2", everyone.get(1).getName());
    }
}
