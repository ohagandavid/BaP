package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.game.Conversation.Turn;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConversationTest {
    @Test
    void aNewMessageIsSentAfterWhatTheBossRemembers() {
        Conversation c = new Conversation();
        assertEquals(List.of(new Turn(true, "Hi")), c.with("Hi"));
        c.remember("My robot is Zed", "What a name!");
        assertEquals(List.of(new Turn(true, "My robot is Zed"), new Turn(false, "What a name!"), new Turn(true, "Name?")), c.with("Name?"));
        assertEquals(2, c.turns().size(), "asking does not remember until there is an answer");
    }

    @Test
    void theBossRemembersTheLast20MessagesStartingWithThePlayers() {
        assertEquals(20, Conversation.REMEMBERED);
        Conversation c = new Conversation();
        for (int i = 1; i <= 12; i++) c.remember("q" + i, "a" + i);
        List<Turn> kept = c.turns();
        assertEquals(20, kept.size());
        assertEquals(new Turn(true, "q3"), kept.get(0));
        assertEquals(new Turn(false, "a12"), kept.get(19));
        assertTrue(c.with("next").get(0).fromPlayer());
    }
}
