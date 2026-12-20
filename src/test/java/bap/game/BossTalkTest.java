package bap.game;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BossTalkTest {
    private static final Player SAM = new Player("Sam", "Rocket Robots", Language.LISP, true, false);

    @Test
    void theBossIsToldWhoItTalksToAndNeverToWriteTheTasksCode() {
        String i = BossTalk.instructions(SAM);
        assertTrue(i.startsWith("You are the boss at Rocket Robots, a pretend software company where Sam, a child aged about 9 to 12, is learning to program in Lisp."), i);
        assertTrue(i.contains(Office.FIRST_TASK));
        assertTrue(i.contains("2 to 4 short sentences"));
        assertTrue(i.contains("Never write the code that finishes the task"));
    }

    @Test
    void helpSendsTheTaskTheCodeAndWhatHappened() {
        String h = BossTalk.help("print(Hello)\n", "SyntaxError: invalid syntax");
        assertTrue(h.contains("My task: " + Office.FIRST_TASK));
        assertTrue(h.contains("My code:\nprint(Hello)\nWhat happened when I ran it:\nSyntaxError: invalid syntax"), h);
        String empty = BossTalk.help(" ", null);
        assertTrue(empty.contains("(I haven't written any code yet.)") && empty.contains("(I haven't run it yet.)"), empty);
        assertTrue(BossTalk.help(null, " ").contains("(I haven't written any code yet.)"));
    }

    @Test
    void anAnswerThatPrintsTheTasksWordsGivesItAway() {
        assertTrue(BossTalk.givesAway("Here you go:\nprint(\"Hello, world!\")"));
        assertTrue(BossTalk.givesAway("`PRINT \"hello, WORLD!\"`"));
        assertTrue(BossTalk.givesAway("System.out.println(\"Hello, world!\");"));
        assertTrue(BossTalk.givesAway("(princ \"Hello, world!\")"));
        assertFalse(BossTalk.givesAway("Try print(\"Hi there\") and change the words to Hello, world!".replace(" and change", "\nand change")));
        assertFalse(BossTalk.givesAway("The task wants the words Hello, world! on the screen."));
    }

    @Test
    void theBossHasKindWordsForAHintAnAbsenceAndNothingToSay() {
        assertTrue(BossTalk.hintInstead(SAM).startsWith("Nice try, Sam! I won't write it for you"));
        assertTrue(BossTalk.away(SAM).startsWith("The boss is away from the desk for a moment, Sam."));
        assertTrue(BossTalk.backToWork(SAM).startsWith("Let's get back to your task, Sam."));
    }
}
