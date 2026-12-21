package bap.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** How close what the player's code printed is to a task's goal. */
public enum Check {
    /** Exactly the goal, apart from spaces at the end of a line and blank lines before and after. */
    DONE,
    /** The same letters and digits, but a space, comma, capital or punctuation mark is different. */
    CLOSE,
    /** Something else. */
    NOT_YET;

    /** What a run printed, line by line, without the spaces at the end of a line or the blank lines before and after. */
    public static List<String> lines(String output) {
        List<String> lines = new ArrayList<>(output.lines().map(String::stripTrailing).toList());
        while (!lines.isEmpty() && lines.get(0).isEmpty()) lines.remove(0);
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) lines.remove(lines.size() - 1);
        return lines;
    }

    /** Judges what the player's code printed against the goal. */
    public static Check of(List<String> goal, String output) {
        List<String> printed = lines(output);
        if (printed.equals(goal)) return DONE;
        return letters(printed).equals(letters(goal)) ? CLOSE : NOT_YET;
    }

    /**
     * The number of the first line that is not the goal's, counted from 1, or 0 when every
     * line is. A line the goal has and the output lacks counts, and so does one too many.
     */
    public static int firstDifference(List<String> goal, String output) {
        List<String> printed = lines(output);
        int shared = Math.min(goal.size(), printed.size());
        for (int i = 0; i < shared; i++) {
            if (!printed.get(i).equals(goal.get(i))) return i + 1;
        }
        return goal.size() == printed.size() ? 0 : shared + 1;
    }

    private static String letters(List<String> lines) {
        return String.join("", lines).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
