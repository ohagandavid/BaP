package bap.game;

import java.util.List;

/**
 * The languages a player can write in. Each knows how to print a line, which the cheat sheet
 * shows with its own example words, never the task's, so the player still writes the answer.
 */
public enum Language {
    BASIC("BASIC", "PRINT \"Hi there\"", "In BASIC, PRINT shows words on the screen. The words go inside quote marks."),
    JAVA("Java", "System.out.println(\"Hi there\");", "In Java, System.out.println shows words on the screen. The words go inside quote marks, inside the brackets, and the line ends with a semicolon."),
    PYTHON("Python", "print(\"Hi there\")", "In Python, print shows words on the screen. The words go inside quote marks, inside the brackets."),
    LISP("Lisp", "(princ \"Hi there\")", "In Lisp, the whole command goes inside brackets: princ first, then the words inside quote marks.");

    private final String label;
    private final String printExample;
    private final String printHow;

    Language(String label, String printExample, String printHow) {
        this.label = label;
        this.printExample = printExample;
        this.printHow = printHow;
    }

    /** The name a player reads, such as Python. */
    public String label() {
        return label;
    }

    /** A line of code that prints, with example words that are not the task's. */
    public String printExample() {
        return printExample;
    }

    /** How printing works, in a sentence or two of plain English. */
    public String printHow() {
        return printHow;
    }

    /** The languages in the order the sign-up offers them. */
    public static List<Language> offered() {
        return List.of(values());
    }

    /** The language of a form's value, such as PYTHON; anything else is not a language. */
    public static Language of(String value) {
        for (Language l : values()) {
            if (l.name().equals(value)) return l;
        }
        throw new IllegalArgumentException("Pick one of the languages.");
    }
}
