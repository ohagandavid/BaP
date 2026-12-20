package bap.game;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns what went wrong in a run into a sentence a child can follow. Common mistakes in each
 * language get a plain explanation; anything else shows the language's own error line.
 */
public final class Explain {
    /** The exit code of a run the sandbox stopped, by time (or, rarely, memory). */
    public static final int STOPPED = 137;
    private static final Pattern UNKNOWN_WORD = Pattern.compile(
            "NameError: name '([^']+)' is not defined" // Python
            + "|symbol:\\s+\\w+\\s+(\\w+)" // Java
            + "|The (?:function|variable) [\\w-]+::(\\S+) is (?:undefined|unbound)"); // Lisp

    private Explain() {}

    /** The explanation of a run's errors and exit code, or null when nothing went wrong. */
    public static String run(Language language, String errors, int exitCode, int seconds) {
        if (exitCode == STOPPED) {
            return "Your code was stopped because it ran for more than " + seconds + " seconds. Is there a loop that never ends?";
        }
        if (has(errors, "unterminated string literal", "unclosed string literal", "String not terminated")) {
            return "There is a quote mark that is never closed. Words need a quote mark at each end.";
        }
        if (has(errors, "was never closed", "reached end of file while parsing", "READ error during LOAD")) {
            return "There is a bracket that is never closed. Every ( needs a ) to match it.";
        }
        if (errors.contains("';' expected")) {
            return "A line is missing its semicolon. In Java, each command ends with a ;";
        }
        Matcher word = UNKNOWN_WORD.matcher(errors);
        if (word.find()) {
            String w = word.group(1) != null ? word.group(1) : word.group(2) != null ? word.group(2) : word.group(3).toLowerCase(Locale.ROOT);
            return language.label() + " does not know the word " + w + ". Check its spelling.";
        }
        if (errors.contains("IndentationError")) {
            return "The spaces at the start of a line are not right. Lines that belong together start with the same spaces.";
        }
        if (has(errors, "URLError", "gaierror", "Network is unreachable")) {
            return "Your code could not reach the internet. Code at your company runs without the internet.";
        }
        return ownWords(errors);
    }

    private static boolean has(String text, String... any) {
        for (String a : any) {
            if (text.contains(a)) return true;
        }
        return false;
    }

    /** The language's own error in one line: the line that says what is wrong, or the last line. */
    private static String ownWords(String errors) {
        String said = null;
        for (String line : errors.strip().lines().toList()) {
            String l = line.strip();
            if (l.isEmpty()) continue;
            int java = l.indexOf(": error: ");
            if (java >= 0) return l.substring(java + ": error: ".length());
            if (l.startsWith("---Error: ")) return l.substring("---Error: ".length());
            said = l;
        }
        return said;
    }
}
