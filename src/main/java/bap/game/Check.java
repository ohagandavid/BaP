package bap.game;

import java.util.Locale;

/** How close what the player's code printed is to what the first task asks for. */
public enum Check {
    /** Exactly what the task asks, apart from spaces or blank lines before and after. */
    DONE,
    /** The same letters, but a space, comma, capital or punctuation mark is different. */
    CLOSE,
    /** Something else. */
    NOT_YET;

    /** The words the first task asks the robot to say. */
    public static final String FIRST_TASK_OUTPUT = "Hello, world!";

    /** Judges the output of the player's code against the first task. */
    public static Check firstTask(String output) {
        String said = output.strip();
        if (said.equals(FIRST_TASK_OUTPUT)) return DONE;
        return letters(said).equals(letters(FIRST_TASK_OUTPUT)) ? CLOSE : NOT_YET;
    }

    private static String letters(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
