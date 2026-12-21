package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class BossTalkTest {
    private static final Player SAM = new Player("Sam", "Rocket Robots", Language.LISP, true, 1, "");
    private static final Curriculum.Place SAY_HELLO = TestTasks.small().at(0).orElseThrow();
    private static final Curriculum.Place TWO_LINES = TestTasks.small().at(1).orElseThrow();
    private static final List<String> HELLO = List.of("Hello, world!");

    @Test
    void theBossIsToldWhoItTalksToTheirTaskItsGoalAndNeverToWriteTheTasksCode() {
        String i = BossTalk.instructions(SAM, TWO_LINES);
        assertTrue(i.startsWith("You are the boss at Rocket Robots, a pretend software company where Sam, a child aged about 9 to 12, is learning to program in Lisp."), i);
        assertTrue(i.contains("Their project: Hello Bot, for your own company. Their current task (2 of 2), \"Two lines\": Say hello, then print the answer to 12 + 30."), i);
        assertTrue(i.contains("exactly what the screen must show when their code works:\nHello\n42\nTo finish it their code must let the computer do the sum.\n\nHow you talk"), i);
        assertTrue(i.contains("2 to 4 short sentences"));
        assertTrue(i.contains("Never write the code that finishes the task"));
    }

    @Test
    void aTaskThatNeedsNoIdeaSaysNothingOfOneAndAPlayerWithNoTaskLeftIsFreeToPlay() {
        String i = BossTalk.instructions(SAM, SAY_HELLO);
        assertTrue(i.contains("must show when their code works:\nHello\n\nHow you talk"), i);
        assertFalse(i.contains("To finish it"));
        String free = BossTalk.instructions(SAM, null);
        assertTrue(free.contains("help them finish them. Sam has finished every beginner project and is free to try things out in the code box.\n\nHow you talk"), free);
    }

    @Test
    void helpSendsTheTaskTheCodeAndWhatHappened() {
        String h = BossTalk.help(SAY_HELLO, "print(Hello)\n", "SyntaxError: invalid syntax");
        assertTrue(h.startsWith("I pressed Help. My task: Say hello: Make the robot say `Hello`\n"), h);
        assertTrue(h.contains("My code:\nprint(Hello)\nWhat happened when I ran it:\nSyntaxError: invalid syntax"), h);
        String empty = BossTalk.help(SAY_HELLO, " ", null);
        assertTrue(empty.contains("(I haven't written any code yet.)") && empty.contains("(I haven't run it yet.)"), empty);
        assertTrue(BossTalk.help(SAY_HELLO, null, " ").contains("(I haven't written any code yet.)"));
        assertTrue(BossTalk.help(null, "print(1)", "1").startsWith("I pressed Help. My task: (I have finished every task.)\n"));
    }

    @Test
    void anAnswerThatPrintsTheGoalsWordsGivesItAway() {
        assertTrue(BossTalk.givesAway("Here you go:\nprint(\"Hello, world!\")", HELLO, Language.PYTHON));
        assertTrue(BossTalk.givesAway("`PRINT \"hello, WORLD!\"`", HELLO, Language.BASIC));
        assertTrue(BossTalk.givesAway("Type print \"Hello, world!\" and run it.", HELLO, Language.BASIC), "BASIC's print has no bracket");
        assertFalse(BossTalk.givesAway("You need to print \"Hello, world!\" exactly.", HELLO, Language.PYTHON), "which makes it a plain sentence in any other language");
        assertTrue(BossTalk.givesAway("PRINT(\"Hello, world!\") works too.", HELLO, Language.BASIC), "BASIC takes a bracket as well");
        assertTrue(BossTalk.givesAway("System.out.println(\"Hello, world!\");", HELLO, Language.PYTHON));
        assertTrue(BossTalk.givesAway("(princ \"Hello, world!\")", HELLO, Language.PYTHON));
        assertTrue(BossTalk.givesAway("Try print('Hello, world!') in Python.", HELLO, Language.PYTHON));
        assertTrue(BossTalk.givesAway("Use print(\"Total:\", total) at the end.", List.of("Cats: 5", "Total: 10"), Language.PYTHON), "a piece of a line of the goal");
        assertFalse(BossTalk.givesAway("Try print(\"Hi there\")\nand change the words to Hello, world!", HELLO, Language.PYTHON));
        assertFalse(BossTalk.givesAway("The task wants the words Hello, world! on the screen.", HELLO, Language.PYTHON));
        assertFalse(BossTalk.givesAway("Tell your friend \"Hello, world!\" is the goal.", HELLO, Language.PYTHON), "quoted, but no print command");
    }

    @Test
    void wordsAboutPrintingWithTheGoalQuotedInASentenceGiveNothingAway() {
        List<String> bolt = List.of("I am Bolt");
        assertFalse(BossTalk.givesAway("Check your print line: the goal says \"I am Bolt\".", bolt, Language.PYTHON));
        assertFalse(BossTalk.givesAway("The format is off: the goal is \"Total: 8\", with a space.", List.of("Total: 8"), Language.PYTHON));
        assertFalse(BossTalk.givesAway("The goal says \"I am Bolt\", so what goes in print(...)?", bolt, Language.PYTHON), "the goal's words come before the command, not in it");
        assertTrue(BossTalk.givesAway("Easy: print(name, \"is a\", pet) does it.", List.of("Polly is a parrot"), Language.PYTHON), "quoted words of the goal anywhere in the command");
        assertTrue(BossTalk.givesAway("Type (format t \"I am Bolt\") in Lisp.", bolt, Language.PYTHON));
    }

    @Test
    void aQuotedPieceShorterThan3CharactersOrWithNoLetterSaysNothingAboutTheGoal() {
        assertEquals(3, BossTalk.SHORTEST_PIECE);
        assertFalse(BossTalk.givesAway("Start with print(\"He\") and go on from there.", HELLO, Language.PYTHON));
        assertTrue(BossTalk.givesAway("Start with print(\"Hel\") and go on from there.", HELLO, Language.PYTHON));
        assertFalse(BossTalk.givesAway("print(\"123\") shows 123.", List.of("123"), Language.PYTHON), "a number is not words of the goal");
    }

    @Test
    void anAnswerWith2OrMoreLinesOfCodeIsAProgramWhateverItPrints() {
        assertEquals(2, BossTalk.LINES_OF_A_PROGRAM);
        List<String> goal = List.of("1", "2", "3");
        assertFalse(BossTalk.givesAway("print(i)", goal, Language.PYTHON), "one line of code is a tiny example");
        assertFalse(BossTalk.givesAway("Use print(cats) to show what is in the box.\nThen print(dogs) shows the other one.", goal, Language.PYTHON),
                "sentences that mention code are not lines of code");
        assertTrue(BossTalk.givesAway("`cats = 3`\n`print(cats)`", goal, Language.PYTHON), "code in backticks is still code");
        assertTrue(BossTalk.givesAway("for i in range(1, 4):\n    print(i)", goal, Language.PYTHON));
        assertTrue(BossTalk.givesAway("Try this:\nfor (int i = 1; i <= 3; i++) {\n    System.out.println(i);\n}", goal, Language.PYTHON));
        assertTrue(BossTalk.givesAway("FOR i = 1 TO 3\n  PRINT i\nNEXT i", goal, Language.PYTHON));
        assertTrue(BossTalk.givesAway("(dotimes (i 3)\n  (princ (+ i 1)) (terpri))", goal, Language.PYTHON));
        assertTrue(BossTalk.givesAway("total = 0\ntotal = total + 5", goal, Language.PYTHON));
        assertTrue(BossTalk.givesAway("while n < 4:\n    n = n + 1", goal, Language.PYTHON));
        assertTrue(BossTalk.givesAway("    total += i\n    return total", goal, Language.PYTHON));
        assertTrue(BossTalk.givesAway("else:\n    print(i)", goal, Language.PYTHON));
        assertFalse(BossTalk.givesAway("If you are stuck, read the cheat sheet:\nit shows a loop that counts.\nFor each number, print it.", goal, Language.PYTHON));
        assertFalse(BossTalk.givesAway("PRINT shows things in BASIC.\nA loop can use it again and again.", goal, Language.PYTHON));
    }

    @Test
    void theBossHasKindWordsForAHintAnAbsenceAndNothingToSay() {
        assertTrue(BossTalk.hintInstead(SAM).startsWith("I won't write it for you, Sam, but here's a hint:"));
        assertTrue(BossTalk.away(SAM).startsWith("The boss is away from the desk for a moment, Sam."));
        assertTrue(BossTalk.backToWork(SAM).startsWith("Let's get back to your task, Sam."));
    }
}
