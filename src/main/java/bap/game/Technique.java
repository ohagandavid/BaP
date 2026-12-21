package bap.game;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The ideas a task can ask the player's code to use, and how to spot each one in each
 * language. The check is a light one, done on the code with its quoted words (and, for all
 * but notes, its notes) taken out: it asks whether the idea is there at all, not whether it
 * is used well.
 */
public enum Technique {
    SUM("let the computer do the sum",
            // a sign between two things (12 + 30), or one that changes a variable by itself (sold += 1, sold++)
            "[0-9A-Za-z_)$\\]]\\s*(?:(?:[-+*/%]|//|\\*\\*)\\s*[0-9A-Za-z_(]|[-+*/%]=|\\+\\+|--)|(?:\\+\\+|--)[A-Za-z_]", null, null,
            "\\(\\s*(?:[-+*/]|incf|decf|1[+-]|mod|rem)(?=[\\s()])"),
    VARIABLE("use a variable",
            "(?mi)^\\s*(let\\s+)?[a-z_]\\w*\\$?\\s*=", "\\b[A-Za-z_]\\w*\\s*[-+*/%]?=(?!=)",
            "(?m)^\\s*[A-Za-z_]\\w*(?:\\s*,\\s*[A-Za-z_]\\w*)*\\s*(?:[-+*/%]|//|\\*\\*)?=(?!=)",
            "\\(\\s*(defvar|defparameter|setq|setf|let\\*?)\\b"),
    DECISION("use an if",
            "(?i)\\bif\\b", "\\bif\\b|\\?", null, "\\(\\s*(if|when|unless|cond)\\b"),
    LOOP("use a loop",
            "(?i)\\b(for|while|repeat|do)\\b", "\\b(for|while)\\b", null, "\\(\\s*(loop|dotimes|dolist|do)\\b"),
    WHILE("use a while loop",
            "(?i)\\b(while|until)\\b", "\\bwhile\\b", null, "\\b(while|until)\\b"),
    FUNCTION("write a function of your own",
            "(?i)\\bsub\\s+\\w+",
            "\\b[A-Za-z_][\\w<>\\[\\]]*\\s+(?!main\\b|if\\b|for\\b|while\\b|switch\\b)[A-Za-z_]\\w*\\s*\\([^()]*\\)\\s*\\{",
            "\\bdef\\s+\\w+\\s*\\(", "\\(\\s*defun\\s"),
    LIST("use a list",
            "(?i)\\bdim\\b", "\\[|\\b(?:Array)?List\\b", null, "\\(\\s*(list|vector|make-array)\\b|['#]\\("),
    NOTE("leave a note in your code",
            "(?im)^\\s*[#']|\\brem\\b|//", "//|/\\*", "#", ";"),
    REMAINDER("ask the computer for the remainder",
            "(?i)\\bmod\\b", "%", null, "\\(\\s*(mod|rem)\\s");

    private static final Pattern QUOTED = Pattern.compile("\"(?:\\\\.|[^\"\\\\\\n])*\"");
    private static final Pattern SINGLE_QUOTED = Pattern.compile("'(?:\\\\.|[^'\\\\\\n])*'");
    private static final Pattern BASIC_NOTE = Pattern.compile("(?im)^\\s*[#'].*|\\brem\\b.*|//.*");
    private static final Pattern JAVA_NOTE = Pattern.compile("//.*|(?s)/\\*.*?\\*/");
    private static final Pattern PYTHON_NOTE = Pattern.compile("#.*");
    private static final Pattern LISP_NOTE = Pattern.compile(";.*");

    private final String ask;
    private final Pattern basic;
    private final Pattern java;
    private final Pattern python;
    private final Pattern lisp;

    /** Java's sign of the idea is BASIC's unless it has its own, and Python's is Java's unless it has its own. */
    Technique(String ask, String basic, String java, String python, String lisp) {
        this.ask = ask;
        this.basic = Pattern.compile(basic);
        this.java = java == null ? this.basic : Pattern.compile(java);
        this.python = python == null ? this.java : Pattern.compile(python);
        this.lisp = Pattern.compile(lisp);
    }

    /** What the boss asks for when the idea is missing, to end "But this task asks you to ...". */
    public String ask() {
        return ask;
    }

    /** The idea a task file names, such as "sum" or "loop". */
    public static Technique of(String word) {
        for (Technique t : values()) {
            if (t.name().toLowerCase(Locale.ROOT).equals(word)) return t;
        }
        throw new IllegalArgumentException("\"" + word + "\" is not an idea a task can ask for");
    }

    /** Whether code in the language uses this idea. */
    public boolean usedIn(Language language, String code) {
        String bare = bare(language, code);
        return sign(language).matcher(this == NOTE ? bare : withoutNotes(language, bare)).find();
    }

    /** The first of the ideas a task needs that the code does not use, if any. */
    public static Optional<Technique> missing(Language language, List<Technique> needs, String code) {
        return needs.stream().filter(t -> !t.usedIn(language, code)).findFirst();
    }

    private Pattern sign(Language language) {
        return switch (language) {
            case BASIC -> basic;
            case JAVA -> java;
            case PYTHON -> python;
            case LISP -> lisp;
        };
    }

    /** The code with whatever is inside quote marks taken out, so words the player prints are not taken for code. */
    static String bare(Language language, String code) {
        String bare = QUOTED.matcher(code).replaceAll("\"\"");
        return language == Language.PYTHON ? SINGLE_QUOTED.matcher(bare).replaceAll("''") : bare;
    }

    /** The code without its notes, so a note that says "use a loop" is not taken for a loop. */
    static String withoutNotes(Language language, String code) {
        Pattern note = switch (language) {
            case BASIC -> BASIC_NOTE;
            case JAVA -> JAVA_NOTE;
            case PYTHON -> PYTHON_NOTE;
            case LISP -> LISP_NOTE;
        };
        return note.matcher(code).replaceAll("");
    }
}
