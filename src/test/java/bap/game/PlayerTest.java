package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PlayerTest {
    @Test
    void signingUpChecksEveryPartAndStartsWithNoTaskFinishedAndNoCode() {
        assertEquals(new Player("Sam", "Rocket Robots", Language.PYTHON, true, 0, ""), Player.signUp(" Sam", "Rocket Robots ", "PYTHON", true));
        assertThrows(IllegalArgumentException.class, () -> Player.signUp("Sam Lee", "Rocket Robots", "PYTHON", true));
        assertThrows(IllegalArgumentException.class, () -> Player.signUp("Sam", "", "PYTHON", true));
        assertThrows(IllegalArgumentException.class, () -> Player.signUp("Sam", "Rocket Robots", "", true));
    }

    @Test
    void finishingATaskCountsOneMoreAndKeepsEverythingElse() {
        Player sam = Player.signUp("Sam", "Rocket Robots", "PYTHON", true).withCode("print(1)");
        assertEquals(new Player("Sam", "Rocket Robots", Language.PYTHON, true, 1, "print(1)"), sam.finishedTask());
        assertEquals(2, sam.finishedTask().finishedTask().done());
    }

    @Test
    void atMost10000CharactersOfTheCodeLastRunAreKept() {
        Player sam = Player.signUp("Sam", "Rocket Robots", "PYTHON", true);
        assertEquals("x".repeat(10_000), sam.withCode("x".repeat(10_000)).code());
        assertEquals("x".repeat(10_000), sam.withCode("x".repeat(10_000) + "y").code());
        assertEquals(0, sam.withCode("print(2)").done());
    }

    @Test
    void aCharacterThatTakesTwoIsNeverCutInHalf() {
        Player sam = Player.signUp("Sam", "Rocket Robots", "PYTHON", true);
        String smile = "\uD83D\uDE00";
        assertEquals("x".repeat(9_999), sam.withCode("x".repeat(9_999) + smile + "y").code(), "the smile would be cut at 10,000");
        assertEquals("x".repeat(9_998) + smile, sam.withCode("x".repeat(9_998) + smile + "yy").code(), "a whole smile fits");
    }
}
