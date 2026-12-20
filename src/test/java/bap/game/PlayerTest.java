package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PlayerTest {
    @Test
    void signingUpChecksEveryPart() {
        assertEquals(new Player("Sam", "Rocket Robots", Language.PYTHON, true, false), Player.signUp(" Sam", "Rocket Robots ", "PYTHON", true));
        assertThrows(IllegalArgumentException.class, () -> Player.signUp("Sam Lee", "Rocket Robots", "PYTHON", true));
        assertThrows(IllegalArgumentException.class, () -> Player.signUp("Sam", "", "PYTHON", true));
        assertThrows(IllegalArgumentException.class, () -> Player.signUp("Sam", "Rocket Robots", "", true));
    }

    @Test
    void finishingTheFirstTaskKeepsEverythingElse() {
        Player sam = Player.signUp("Sam", "Rocket Robots", "PYTHON", true);
        org.junit.jupiter.api.Assertions.assertFalse(sam.firstTaskDone());
        assertEquals(new Player("Sam", "Rocket Robots", Language.PYTHON, true, true), sam.finishedFirstTask());
    }
}
