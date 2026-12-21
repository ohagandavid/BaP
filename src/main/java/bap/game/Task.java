package bap.game;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * One task of a project: its title, what the boss asks, a hint, the cheat-sheet cards it
 * uses, the ideas the code must use, and its goal, which is exactly what the screen should
 * show when the code works.
 */
public record Task(String title, String ask, String hint, List<String> uses, List<Technique> needs, List<String> goal) {
    /** A task shows at most 3 cheat-sheet cards. */
    public static final int MAX_CARDS = 3;
    /** A goal is at most 12 lines. */
    public static final int MAX_GOAL_LINES = 12;
    /** A line of a goal is at most 34 characters. */
    public static final int MAX_GOAL_WIDTH = 34;

    /** The task a block of a project file describes, or an error that says what is wrong with it. */
    public static Task of(Map<String, String> block) {
        String title = Blocks.need(block, "task", "A task");
        String where = "The task \"" + title + "\"";
        List<String> uses = words(Blocks.need(block, "uses", where));
        if (uses.size() > MAX_CARDS) throw new IllegalArgumentException(where + " uses more than " + MAX_CARDS + " cards");
        List<String> goal = Blocks.need(block, "goal", where).lines().toList();
        if (goal.size() > MAX_GOAL_LINES) throw new IllegalArgumentException(where + " has a goal of more than " + MAX_GOAL_LINES + " lines");
        for (String line : goal) {
            if (line.length() > MAX_GOAL_WIDTH) throw new IllegalArgumentException(where + " has a goal line of more than " + MAX_GOAL_WIDTH + " characters: " + line);
            if (!line.equals(line.strip())) throw new IllegalArgumentException(where + " has a goal line with a space at an end: \"" + line + "\"");
        }
        List<Technique> needs = words(block.getOrDefault("needs", "")).stream().map(Technique::of).toList();
        return new Task(title, Blocks.need(block, "ask", where), Blocks.need(block, "hint", where), uses, needs, goal);
    }

    private static List<String> words(String value) {
        return value.isBlank() ? List.of() : Arrays.asList(value.strip().split("\\s+"));
    }
}
