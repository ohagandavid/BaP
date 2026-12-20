package bap.game;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns what went wrong in a run into a sentence a child can follow. Common Python mistakes
 * get a plain explanation; anything else shows Python's own last line, which is still short.
 */
public final class Explain {
    /** The exit code of a run the sandbox stopped, by time (or, rarely, memory). */
    public static final int STOPPED = 137;
    private static final Pattern UNKNOWN_NAME = Pattern.compile("NameError: name '([^']+)' is not defined");

    private Explain() {}

    /** The explanation of a run's errors and exit code, or null when nothing went wrong. */
    public static String run(String errors, int exitCode, int seconds) {
        if (exitCode == STOPPED) {
            return "Your code was stopped because it ran for more than " + seconds + " seconds. Is there a loop that never ends?";
        }
        if (errors.contains("was never closed")) {
            return "There is a bracket that is never closed. Every ( needs a ) to match it.";
        }
        if (errors.contains("unterminated string literal")) {
            return "There is a quote mark that is never closed. Words need a quote mark at each end.";
        }
        Matcher name = UNKNOWN_NAME.matcher(errors);
        if (name.find()) {
            return "Python does not know the word " + name.group(1) + ". Check its spelling.";
        }
        if (errors.contains("IndentationError")) {
            return "The spaces at the start of a line are not right. Lines that belong together start with the same spaces.";
        }
        if (errors.contains("URLError") || errors.contains("gaierror") || errors.contains("Network is unreachable")) {
            return "Your code could not reach the internet. Code at your company runs without the internet.";
        }
        List<String> lines = errors.strip().lines().toList();
        return lines.isEmpty() ? null : lines.get(lines.size() - 1);
    }
}
