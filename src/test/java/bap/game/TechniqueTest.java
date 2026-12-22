package bap.game;

import static bap.game.Language.BASIC;
import static bap.game.Language.JAVA;
import static bap.game.Language.LISP;
import static bap.game.Language.PYTHON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TechniqueTest {
    private static void uses(Technique idea, Language language, String code) {
        assertTrue(idea.usedIn(language, code), language + " code should count as using " + idea + ": " + code);
    }

    private static void lacks(Technique idea, Language language, String code) {
        assertFalse(idea.usedIn(language, code), language + " code should not count as using " + idea + ": " + code);
    }

    @Test
    void aSumIsASignBetweenTwoThingsAndInLispASignThatComesFirst() {
        uses(Technique.SUM, PYTHON, "print(12 + 30)");
        uses(Technique.SUM, JAVA, "System.out.println(8 * 7);");
        uses(Technique.SUM, BASIC, "PRINT price$ - 25");
        uses(Technique.SUM, LISP, "(princ (+ 12 30))");
        uses(Technique.SUM, LISP, "(princ (+(* 2 3) 4))");
        uses(Technique.SUM, PYTHON, "print(130 / 2)");
        uses(Technique.SUM, PYTHON, "print(2 ** 5 // 3)");
        lacks(Technique.SUM, PYTHON, "print(42)");
        lacks(Technique.SUM, PYTHON, "print(\"12 + 30\")");
        lacks(Technique.SUM, PYTHON, "print('12 + 30')");
        lacks(Technique.SUM, PYTHON, "print(-5)  # 12 + 30");
        lacks(Technique.SUM, JAVA, "if (a < 3) { System.out.println(\"a - b\"); } // a + b");
        lacks(Technique.SUM, LISP, "(princ 42) ; (+ 12 30)");
        lacks(Technique.SUM, LISP, "(princ \"+ 1\")");
    }

    @Test
    void changingAVariableByItselfIsASumToo() {
        uses(Technique.SUM, PYTHON, "sold = 0\nsold += 1\nprint(sold)");
        uses(Technique.SUM, PYTHON, "lemons -= 6");
        uses(Technique.SUM, JAVA, "sold *= 2;");
        uses(Technique.SUM, JAVA, "int sold = 0;\nsold++;");
        uses(Technique.SUM, JAVA, "week--;");
        uses(Technique.SUM, JAVA, "++sold;");
        uses(Technique.SUM, LISP, "(incf sold)");
        uses(Technique.SUM, LISP, "(decf lemons 6)");
        uses(Technique.SUM, LISP, "(princ (1+ n))");
    }

    @Test
    void aVariableIsAnythingThatGetsFilled() {
        uses(Technique.VARIABLE, PYTHON, "cats = 3\nprint(cats)");
        uses(Technique.VARIABLE, JAVA, "int cats = 3;");
        uses(Technique.VARIABLE, BASIC, "name$ = \"Rex\"");
        uses(Technique.VARIABLE, BASIC, "  LET cats = 3");
        uses(Technique.VARIABLE, LISP, "(defvar cats 3)");
        uses(Technique.VARIABLE, LISP, "(setq cats 5)");
        uses(Technique.VARIABLE, PYTHON, "cats, dogs = 3, 5");
        uses(Technique.VARIABLE, PYTHON, "    total += 5");
        uses(Technique.VARIABLE, JAVA, "total += 5;");
        lacks(Technique.VARIABLE, PYTHON, "print(3)");
        lacks(Technique.VARIABLE, PYTHON, "print(\"a\", end=\"\")");
        lacks(Technique.VARIABLE, JAVA, "if (3 == 3) { System.out.println(3 <= 4); }");
        lacks(Technique.VARIABLE, BASIC, "IF 3 = 3 THEN\nPRINT 3\nENDIF");
        lacks(Technique.VARIABLE, LISP, "(princ 3)");
    }

    @Test
    void aDecisionIsAnIfOrLispsCond() {
        uses(Technique.DECISION, PYTHON, "if cats > 2:\n    print(\"many\")");
        uses(Technique.DECISION, JAVA, "if (cats > 2) { }");
        uses(Technique.DECISION, BASIC, "IF cats > 2 THEN");
        uses(Technique.DECISION, BASIC, "if cats > 2 then");
        uses(Technique.DECISION, LISP, "(cond ((> cats 2) (princ \"many\")))");
        uses(Technique.DECISION, LISP, "(if (> cats 2) (princ \"many\"))");
        uses(Technique.DECISION, JAVA, "return a > b ? a : b;");
        lacks(Technique.DECISION, PYTHON, "print(\"if only\")");
        lacks(Technique.DECISION, LISP, "(princ \"if\")");
        lacks(Technique.DECISION, BASIC, "REM if it rains\nPRINT 1");
    }

    @Test
    void aLoopIsAForOrAWhileOrOneOfLispsLoops() {
        uses(Technique.LOOP, PYTHON, "for i in range(3):\n    print(i)");
        uses(Technique.LOOP, PYTHON, "while n > 0:\n    n = n - 1");
        uses(Technique.LOOP, JAVA, "for (int i = 0; i < 3; i++) { }");
        uses(Technique.LOOP, BASIC, "FOR i = 1 TO 3\nNEXT i");
        uses(Technique.LOOP, BASIC, "while n > 0\nwend");
        uses(Technique.LOOP, LISP, "(dotimes (i 3) (princ i))");
        uses(Technique.LOOP, LISP, "(loop for i from 1 to 3 do (princ i))");
        lacks(Technique.LOOP, PYTHON, "print(1)\nprint(2)  # for now");
        lacks(Technique.LOOP, JAVA, "System.out.println(1); // a for loop would be shorter");
        lacks(Technique.LOOP, JAVA, "System.out.println(1); /* for\nwhile */");
        lacks(Technique.LOOP, LISP, "(princ \"loop\")");
    }

    @Test
    void aWhileLoopSaysWhileOrUntil() {
        uses(Technique.WHILE, PYTHON, "while n > 0:\n    n = n - 1");
        uses(Technique.WHILE, JAVA, "while (n > 0) { n = n - 1; }");
        uses(Technique.WHILE, BASIC, "WHILE n > 0\nWEND");
        uses(Technique.WHILE, BASIC, "repeat\nuntil n = 0");
        uses(Technique.WHILE, LISP, "(loop while (> n 0) do (setq n (- n 1)))");
        lacks(Technique.WHILE, PYTHON, "for i in range(3):\n    print(i)");
        lacks(Technique.WHILE, LISP, "(dotimes (i 3) (princ i))");
    }

    @Test
    void aFunctionIsOneThePlayerWroteNotMain() {
        uses(Technique.FUNCTION, PYTHON, "def cheer():\n    print(\"Hooray\")\ncheer()");
        uses(Technique.FUNCTION, JAVA, "void cheer() {\n}\nvoid main() {\n    cheer();\n}");
        uses(Technique.FUNCTION, JAVA, "static int twice(int n) {\n    return n * 2;\n}");
        uses(Technique.FUNCTION, BASIC, "SUB cheer()\nEND SUB");
        uses(Technique.FUNCTION, LISP, "(defun cheer () (princ \"Hooray\"))");
        lacks(Technique.FUNCTION, PYTHON, "print(\"def cheer():\")");
        lacks(Technique.FUNCTION, JAVA, "void main() {\n    System.out.println(1);\n}");
        lacks(Technique.FUNCTION, JAVA, "if (a > b) {\n} else if (b > a) {\n}\nwhile (a > 0) {\n}\nfor (int i = 0; i < 3; i++) {\n}");
        lacks(Technique.FUNCTION, LISP, "(princ \"defun\")");
    }

    @Test
    void aListIsMadeWithSquareBracketsDimOrList() {
        uses(Technique.LIST, PYTHON, "scores = [50, 80]");
        uses(Technique.LIST, JAVA, "int[] scores = {50, 80};");
        uses(Technique.LIST, BASIC, "DIM scores(2)");
        uses(Technique.LIST, LISP, "(defvar scores (list 50 80))");
        uses(Technique.LIST, LISP, "(defvar scores '(50 80))");
        uses(Technique.LIST, LISP, "(defvar scores #(50 80))");
        uses(Technique.LIST, JAVA, "java.util.List<Integer> scores = java.util.List.of(50, 80);");
        uses(Technique.LIST, JAVA, "var scores = new java.util.ArrayList<Integer>();");
        lacks(Technique.LIST, PYTHON, "print(50)");
        lacks(Technique.LIST, BASIC, "PRINT \"dim\"");
        lacks(Technique.LIST, LISP, "(princ 50)");
    }

    @Test
    void aNoteStartsWithTheLanguagesOwnMark() {
        uses(Technique.NOTE, PYTHON, "# says hello\nprint(\"Hello\")");
        uses(Technique.NOTE, JAVA, "// says hello\nSystem.out.println(\"Hello\");");
        uses(Technique.NOTE, JAVA, "/* says hello */ System.out.println(\"Hello\");");
        uses(Technique.NOTE, BASIC, "REM says hello\nPRINT \"Hello\"");
        uses(Technique.NOTE, BASIC, "' says hello\nPRINT \"Hello\"");
        uses(Technique.NOTE, BASIC, "PRINT \"Hello\" // says hello");
        uses(Technique.NOTE, LISP, "; says hello\n(princ \"Hello\")");
        lacks(Technique.NOTE, PYTHON, "print(\"# not a note\")");
        lacks(Technique.NOTE, JAVA, "System.out.println(\"// not a note\");");
        lacks(Technique.NOTE, BASIC, "PRINT \"rem not a note\"");
        lacks(Technique.NOTE, LISP, "(princ \"; not a note\")");
    }

    @Test
    void aRemainderIsAskedForWithThePercentSignOrMod() {
        uses(Technique.REMAINDER, PYTHON, "print(17 % 5)");
        uses(Technique.REMAINDER, JAVA, "System.out.println(17 % 5);");
        uses(Technique.REMAINDER, BASIC, "PRINT MOD(17, 5)");
        uses(Technique.REMAINDER, BASIC, "left = mod (17, 5)");
        uses(Technique.REMAINDER, LISP, "(princ (mod 17 5))");
        lacks(Technique.REMAINDER, PYTHON, "print(2)");
        lacks(Technique.REMAINDER, BASIC, "PRINT 2 : REM mod(17, 5)");
        lacks(Technique.REMAINDER, LISP, "(princ 2)");
    }

    @Test
    void theFirstIdeaATaskNeedsAndTheCodeLacksIsTheOneMissing() {
        List<Technique> needs = List.of(Technique.LOOP, Technique.VARIABLE, Technique.SUM);
        assertEquals(Optional.empty(), Technique.missing(PYTHON, needs, "t = 0\nfor i in range(3):\n    t = t + i"));
        assertEquals(Optional.of(Technique.VARIABLE), Technique.missing(PYTHON, needs, "for i in range(3):\n    print(i)"));
        assertEquals(Optional.of(Technique.LOOP), Technique.missing(PYTHON, needs, "print(3)"));
        assertEquals(Optional.empty(), Technique.missing(PYTHON, List.of(), "print(3)"));
    }

    @Test
    void aTaskFileNamesAnIdeaInSmallLetters() {
        assertEquals(Technique.SUM, Technique.of("sum"));
        assertEquals(Technique.REMAINDER, Technique.of("remainder"));
        assertThrows(IllegalArgumentException.class, () -> Technique.of("SUM"));
        assertThrows(IllegalArgumentException.class, () -> Technique.of("magic"));
    }

    @Test
    void eachIdeaSaysWhatTheBossAsksFor() {
        assertEquals("let the computer do the sum", Technique.SUM.ask());
        for (Technique idea : Technique.values()) assertFalse(idea.ask().isBlank());
    }
}
