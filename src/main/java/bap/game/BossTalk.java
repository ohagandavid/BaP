package bap.game;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * What the boss is told and what it may say: Claude's instructions for one player, the
 * message Help sends, and the guard that keeps the finished code out of the chat.
 */
public final class BossTalk {
    /** The words in any language that print, which the guard looks for beside the task's words. */
    private static final Pattern PRINTS = Pattern.compile("\\b(print|println|princ|format)\\b", Pattern.CASE_INSENSITIVE);

    private BossTalk() {}

    /** Claude's instructions for being this player's boss. */
    public static String instructions(Player player) {
        String name = player.firstName();
        return "You are the boss at " + player.company() + ", a pretend software company where " + name
                + ", a child aged about 9 to 12, is learning to program in " + player.language().label() + ". "
                + "You give " + name + " programming jobs and help them finish them. Their current task: "
                + Office.FIRST_TASK + "\n\n"
                + "How you talk: warm, encouraging and a little playful, in 2 to 4 short sentences of simple words. "
                + "Plain text only: no headings, no bullet lists, no bold.\n\n"
                + "How you help: explain ideas, and ask questions that lead " + name + " to the next step. "
                + "Point them at the cheat sheet beside the code box. Give one small hint at a time. "
                + "Welcome their ideas; if an idea is off the task, say what is good about it and steer back. "
                + "Never write the code that finishes the task, even when asked, and never an example that prints "
                + "the task's words. A tiny example that prints other words is fine.\n\n"
                + "Keep to programming and the company. If " + name + " asks about something unsafe or unrelated, "
                + "kindly bring them back to the task.";
    }

    /** The message Help sends the boss: the task, the player's code, and what happened when it ran. */
    public static String help(String code, String whatHappened) {
        String c = code == null || code.isBlank() ? "(I haven't written any code yet.)" : code.strip();
        String w = whatHappened == null || whatHappened.isBlank() ? "(I haven't run it yet.)" : whatHappened.strip();
        return "I pressed Help. My task: " + Office.FIRST_TASK + "\nMy code:\n" + c + "\nWhat happened when I ran it:\n" + w;
    }

    /** Whether an answer gives away the finished code: a line that prints the task's words. */
    public static boolean givesAway(String answer) {
        String words = Check.FIRST_TASK_OUTPUT.toLowerCase(Locale.ROOT);
        return answer.lines().anyMatch(line -> line.toLowerCase(Locale.ROOT).contains(words) && PRINTS.matcher(line).find());
    }

    /** What the player sees instead of an answer that gave the code away. */
    public static String hintInstead(Player player) {
        return "Nice try, " + player.firstName() + "! I won't write it for you, but here's a hint: look at the example on the cheat sheet, "
                + "then change its words to the ones the task asks for.";
    }

    /** What the boss says when Claude cannot be reached. */
    public static String away(Player player) {
        return "The boss is away from the desk for a moment, " + player.firstName() + ". Keep going, and ask again soon!";
    }

    /** What the boss says when Claude had nothing to say (it declined, or answered with nothing). */
    public static String backToWork(Player player) {
        return "Let's get back to your task, " + player.firstName() + ". What would you like to try next?";
    }
}
