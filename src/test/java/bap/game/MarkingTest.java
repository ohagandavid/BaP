package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MarkingTest {
    /** "Two lines": the goal is Hello then 42, and the code must use a sum. */
    private static final Task TWO_LINES = TestTasks.small().at(1).orElseThrow().task();
    private static final Task SAY_HELLO = TestTasks.small().at(0).orElseThrow().task();

    @Test
    void theGoalPrintedWithTheIdeaTheTaskNeedsIsDone() {
        Marking marking = Marking.of(TWO_LINES, Language.PYTHON, "print(\"Hello\")\nprint(12 + 30)", "Hello\n42\n");
        assertEquals(new Marking(Check.DONE, 0, null), marking);
        assertTrue(marking.done());
        assertTrue(Marking.of(SAY_HELLO, Language.LISP, "(princ \"Hello\")", "Hello").done(), "a task that needs no idea");
    }

    @Test
    void theGoalPrintedWithoutTheIdeaIsNotDoneAndSaysWhichIdeaIsMissing() {
        Marking marking = Marking.of(TWO_LINES, Language.PYTHON, "print(\"Hello\")\nprint(42)", "Hello\n42\n");
        assertEquals(new Marking(Check.DONE, 0, Technique.SUM), marking);
        assertFalse(marking.done());
    }

    @Test
    void outputThatIsNotTheGoalSaysWhichLineAndLooksForNoIdea() {
        Marking marking = Marking.of(TWO_LINES, Language.PYTHON, "print(\"Hello\")\nprint(41)", "Hello\n41\n");
        assertEquals(new Marking(Check.NOT_YET, 2, null), marking);
        assertFalse(marking.done());
        assertEquals(new Marking(Check.CLOSE, 1, null), Marking.of(TWO_LINES, Language.PYTHON, "print(\"hello\")\nprint(42)", "hello\n42\n"));
    }
}
