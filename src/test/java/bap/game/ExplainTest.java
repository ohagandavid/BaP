package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ExplainTest {
    private static String python(String lastLines) {
        return Explain.run("  File \"<stdin>\", line 1\n" + lastLines + "\n", 1, 5);
    }

    @Test
    void aRunThatWentRightNeedsNoExplanation() {
        assertNull(Explain.run("", 0, 5));
    }

    @Test
    void aStoppedRunEndedWithExitCode137AndSaysHowManySeconds() {
        assertEquals(137, Explain.STOPPED);
        assertEquals("Your code was stopped because it ran for more than 5 seconds. Is there a loop that never ends?", Explain.run("", 137, 5));
    }

    @Test
    void commonPythonMistakesAreExplainedInPlainWords() {
        assertEquals("There is a bracket that is never closed. Every ( needs a ) to match it.", python("SyntaxError: '(' was never closed"));
        assertEquals("There is a quote mark that is never closed. Words need a quote mark at each end.", python("SyntaxError: unterminated string literal (detected at line 1)"));
        assertEquals("Python does not know the word prnt. Check its spelling.", python("NameError: name 'prnt' is not defined. Did you mean: 'print'?"));
        assertEquals("The spaces at the start of a line are not right. Lines that belong together start with the same spaces.", python("IndentationError: unexpected indent"));
    }

    @Test
    void reachingForTheInternetIsExplained() {
        String internet = "Your code could not reach the internet. Code at your company runs without the internet.";
        assertEquals(internet, python("urllib.error.URLError: <urlopen error [Errno -3] Try again>"));
        assertEquals(internet, python("socket.gaierror: [Errno -3] Try again"));
        assertEquals(internet, python("OSError: [Errno 101] Network is unreachable"));
    }

    @Test
    void anyOtherErrorShowsItsLastLine() {
        assertEquals("ZeroDivisionError: division by zero", python("ZeroDivisionError: division by zero"));
        assertNull(Explain.run("  \n", 1, 5));
    }
}
