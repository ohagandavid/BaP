package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ExplainTest {
    private static final String QUOTE = "There is a quote mark that is never closed. Words need a quote mark at each end.";
    private static final String BRACKET = "There is a bracket that is never closed. Every ( needs a ) to match it.";

    private static String python(String lastLines) {
        return Explain.run(Language.PYTHON, "  File \"<stdin>\", line 1\n" + lastLines + "\n", 1, 5);
    }

    @Test
    void aRunThatWentRightNeedsNoExplanation() {
        assertNull(Explain.run(Language.PYTHON, "", 0, 5));
    }

    @Test
    void aStoppedRunEndedWithExitCode137AndSaysHowManySeconds() {
        assertEquals(137, Explain.STOPPED);
        assertEquals("Your code was stopped because it ran for more than 5 seconds. Is there a loop that never ends?", Explain.run(Language.LISP, "", 137, 5));
    }

    @Test
    void commonPythonMistakesAreExplainedInPlainWords() {
        assertEquals(BRACKET, python("SyntaxError: '(' was never closed"));
        assertEquals(QUOTE, python("SyntaxError: unterminated string literal (detected at line 1)"));
        assertEquals("Python does not know the word prnt. Check its spelling.", python("NameError: name 'prnt' is not defined. Did you mean: 'print'?"));
        assertEquals("The spaces at the start of a line are not right. Lines that belong together start with the same spaces.", python("IndentationError: unexpected indent"));
    }

    @Test
    void commonJavaMistakesAreExplainedInPlainWords() {
        assertEquals(QUOTE, Explain.run(Language.JAVA, "/tmp/Main.java:1: error: unclosed string literal\n", 1, 5));
        assertEquals(BRACKET, Explain.run(Language.JAVA, "/tmp/Main.java:2: error: reached end of file while parsing\n", 1, 5));
        assertEquals("A line is missing its semicolon. In Java, each command ends with a ;", Explain.run(Language.JAVA, "/tmp/Main.java:1: error: ';' expected\n", 1, 5));
        assertEquals("Java does not know the word prnt. Check its spelling.",
                Explain.run(Language.JAVA, "/tmp/Main.java:1: error: cannot find symbol\n  symbol:   method prnt(String)\n", 1, 5));
    }

    @Test
    void commonBasicAndLispMistakesAreExplainedInPlainWords() {
        assertEquals(QUOTE, Explain.run(Language.BASIC, "---Error in /tmp/main.bas, line 1:\n---Error: String not terminated\n", 1, 5));
        assertEquals(BRACKET, Explain.run(Language.LISP, "Unhandled SB-C::INPUT-ERROR-IN-LOAD:\n  READ error during LOAD:\n    end of file\n", 1, 5));
        assertEquals("Lisp does not know the word prnc. Check its spelling.",
                Explain.run(Language.LISP, "Unhandled UNDEFINED-FUNCTION:\n  The function COMMON-LISP-USER::PRNC is undefined.\n", 1, 5));
        assertEquals("Lisp does not know the word x. Check its spelling.",
                Explain.run(Language.LISP, "  The variable COMMON-LISP-USER::X is unbound.\n", 1, 5));
    }

    @Test
    void reachingForTheInternetIsExplained() {
        String internet = "Your code could not reach the internet. Code at your company runs without the internet.";
        assertEquals(internet, python("urllib.error.URLError: <urlopen error [Errno -3] Try again>"));
        assertEquals(internet, python("socket.gaierror: [Errno -3] Try again"));
        assertEquals(internet, python("OSError: [Errno 101] Network is unreachable"));
    }

    @Test
    void anyOtherErrorShowsTheLanguagesOwnWordsForIt() {
        assertEquals("ZeroDivisionError: division by zero", python("\nZeroDivisionError: division by zero"));
        assertEquals("incompatible types: String cannot be converted to int", Explain.run(Language.JAVA,
                "Note: something\n/tmp/Main.java:1: error: incompatible types: String cannot be converted to int\n  int x = \"a\";\n", 1, 5));
        assertEquals("syntax error", Explain.run(Language.BASIC, "---Error in /tmp/main.bas, line 1:\n---Error: syntax error\n   PRNT \"Hi\"\n", 1, 5));
        assertNull(Explain.run(Language.PYTHON, "  \n", 1, 5));
    }
}
