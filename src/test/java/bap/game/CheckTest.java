package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class CheckTest {
    private static final List<String> HELLO = List.of("Hello, world!");
    private static final List<String> TWO = List.of("Hello", "I am Bolt");

    @Test
    void spacesAtTheEndOfALineAndBlankLinesBeforeAndAfterDoNotCount() {
        assertEquals(List.of("Hello", "", "I am Bolt"), Check.lines("\n\nHello  \n\nI am Bolt\t\n\n \n"));
        assertEquals(List.of(), Check.lines(""));
        assertEquals(List.of(), Check.lines("\n \n"));
        assertEquals(List.of("  Hello"), Check.lines("  Hello"));
    }

    @Test
    void printingExactlyTheGoalIsDone() {
        assertEquals(Check.DONE, Check.of(HELLO, "Hello, world!\n"));
        assertEquals(Check.DONE, Check.of(HELLO, "\nHello, world!  \n\n"));
        assertEquals(Check.DONE, Check.of(TWO, "Hello\nI am Bolt\n"));
    }

    @Test
    void theSameLettersWithADifferentCommaCapitalOrSpaceAreClose() {
        assertEquals(Check.CLOSE, Check.of(HELLO, "Hello world"));
        assertEquals(Check.CLOSE, Check.of(HELLO, "hello, world"));
        assertEquals(Check.CLOSE, Check.of(HELLO, "HELLO,WORLD!!"));
        assertEquals(Check.CLOSE, Check.of(HELLO, "  Hello, world!"));
        assertEquals(Check.CLOSE, Check.of(TWO, "Hello I am Bolt"));
    }

    @Test
    void anythingElseIsNotYet() {
        assertEquals(Check.NOT_YET, Check.of(HELLO, "Hi"));
        assertEquals(Check.NOT_YET, Check.of(HELLO, ""));
        assertEquals(Check.NOT_YET, Check.of(HELLO, "Hello, world!\nHello, world!"));
        assertEquals(Check.NOT_YET, Check.of(TWO, "Hello\nI am a robot"));
    }

    @Test
    void theFirstLineThatIsNotTheGoalsIsCountedFrom1() {
        assertEquals(0, Check.firstDifference(TWO, "Hello\nI am Bolt \n\n"));
        assertEquals(1, Check.firstDifference(TWO, "hello\nI am Bolt"));
        assertEquals(2, Check.firstDifference(TWO, "Hello\nI am a robot"));
        assertEquals(2, Check.firstDifference(TWO, "Hello"), "a line the goal has and the output lacks");
        assertEquals(3, Check.firstDifference(TWO, "Hello\nI am Bolt\nBye"), "a line too many");
        assertEquals(1, Check.firstDifference(TWO, ""));
    }
}
