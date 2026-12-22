package bap.game;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the boss is told and what it may say: Claude's instructions for one player, the
 * message Help sends, and the guard that keeps the finished code out of the chat.
 */
public final class BossTalk {
    /** A print command as code writes it with brackets: print( or println(, (princ or (format. */
    private static final Pattern PRINT_COMMAND = Pattern.compile("\\b(?:print|println)\\s*\\(|\\(\\s*(?:princ|format)\\b", Pattern.CASE_INSENSITIVE);
    /** BASIC's print command needs no bracket; in any other language print "these words" is just a sentence. */
    private static final Pattern BASIC_PRINT = Pattern.compile("\\bprint\\s*[(\"]", Pattern.CASE_INSENSITIVE);
    /** Words in quote marks, as code would print them. */
    private static final Pattern QUOTED = Pattern.compile("\"([^\"\\n]+)\"|'([^'\\n]+)'");
    /** A quoted piece this short says nothing about the goal. */
    static final int SHORTEST_PIECE = 3;
    /** An answer may show one line of code, as a tiny example; this many is a program. */
    static final int LINES_OF_A_PROGRAM = 2;
    /**
     * A line that is code in one of the four languages, whatever it does. It must start as
     * code or end as Java's lines do: a sentence that only mentions print(cats) is not one.
     */
    private static final Pattern CODE = Pattern.compile(
            "^[\\s`]*(?:System\\.out\\.)?(?:print|println)\\s*\\(\\s*[^)\\s]" // Python and Java printing something
            + "|^[\\s`]*PRINT\\b"                                     // BASIC, in the cheat sheet's capitals
            + "|^[\\s`]*\\(\\s*(?:princ|terpri|defvar|defun|setq|setf|dotimes|dolist|loop|cond|progn)\\b" // Lisp
            + "|[;{}][\\s`]*$"                                        // how Java's lines end
            + "|^[\\s`]*[A-Za-z_]\\w*\\$?\\s*[-+*/%]?=(?!=)\\s*\\S"   // filling or changing a variable
            + "|^\\s*(?:for\\s+\\w+\\s+in\\b|(?:while|if|elif)\\b.*[<>=!(]|def\\s+\\w+\\s*\\().*:\\s*$" // Python's block openers
            + "|^\\s*(?:else\\s*:|return\\s+\\S.*)\\s*$"                // and what follows them
            + "|^\\s*(?:FOR|NEXT|WHILE|WEND|IF|ELSIF|ELSE|ENDIF|SUB|END SUB|DIM)\\b"); // BASIC's

    private BossTalk() {}

    /** Claude's instructions for being this player's boss, on the task they have reached (null when they have finished them all). */
    public static String instructions(Player player, Curriculum.Place place) {
        String name = player.firstName();
        return "You are the boss at " + player.company() + ", a pretend software company where " + name
                + ", a child aged about 9 to 12, is learning to program in " + player.language().label() + ". "
                + "You give " + name + " programming jobs and help them finish them. " + task(name, place) + "\n\n"
                + "How you talk: warm, encouraging and a little playful, in 2 to 4 short sentences of simple words. "
                + "Plain text only: no headings, no bullet lists, no bold.\n\n"
                + "How you help: explain ideas, and ask questions that lead " + name + " to the next step. "
                + "Point them at the cheat sheet beside the code box. Give one small hint at a time. "
                + "Welcome their ideas; if an idea is off the task, say what is good about it and steer back. "
                + "Never write the code that finishes the task, even when asked, and never an example that prints "
                + "the task's words. A tiny example of one line that prints other words is fine.\n\n"
                + "Keep to programming and the company. If " + name + " asks about something unsafe or unrelated, "
                + "kindly bring them back to the task.";
    }

    private static String task(String name, Curriculum.Place place) {
        if (place == null) return name + " has finished every beginner project and is free to try things out in the code box.";
        Task task = place.task();
        String needs = task.needs().isEmpty() ? "" : "\nTo finish it their code must "
                + String.join(" and ", task.needs().stream().map(Technique::ask).toList()) + ".";
        return "Their project: " + place.project().name() + ", for " + place.project().customer() + ". Their current task ("
                + place.taskNumber() + " of " + place.project().tasks().size() + "), \"" + task.title() + "\": " + task.ask()
                + "\nThe goal, which is exactly what the screen must show when their code works:\n" + String.join("\n", task.goal())
                + needs;
    }

    /** The message Help sends the boss: the task, the player's code, and what happened when it ran. */
    public static String help(Curriculum.Place place, String code, String whatHappened) {
        String t = place == null ? "(I have finished every task.)" : place.task().title() + ": " + place.task().ask();
        String c = code == null || code.isBlank() ? "(I haven't written any code yet.)" : code.strip();
        String w = whatHappened == null || whatHappened.isBlank() ? "(I haven't run it yet.)" : whatHappened.strip();
        return "I pressed Help. My task: " + t + "\nMy code:\n" + c + "\nWhat happened when I ran it:\n" + w;
    }

    /**
     * Whether an answer gives away the finished code to a player of this language: a print
     * command with quoted words of the goal after it on its line, or two or more lines of
     * code. Words about printing, or the goal's words quoted in a sentence, give nothing
     * away. It is a backstop behind Claude's instructions, not a proof.
     */
    public static boolean givesAway(String answer, List<String> goal, Language language) {
        Pattern print = language == Language.BASIC ? BASIC_PRINT : PRINT_COMMAND;
        List<String> lines = answer.lines().toList();
        return lines.stream().anyMatch(line -> printsTheGoal(line, goal, print))
                || lines.stream().filter(line -> CODE.matcher(line).find()).count() >= LINES_OF_A_PROGRAM;
    }

    private static boolean printsTheGoal(String line, List<String> goal, Pattern print) {
        Matcher command = print.matcher(line);
        if (!command.find()) return false;
        Matcher quoted = QUOTED.matcher(line.substring(command.start()));
        while (quoted.find()) {
            String piece = (quoted.group(1) != null ? quoted.group(1) : quoted.group(2)).strip().toLowerCase(Locale.ROOT);
            if (piece.length() < SHORTEST_PIECE || piece.chars().noneMatch(Character::isLetter)) continue;
            if (goal.stream().anyMatch(g -> g.toLowerCase(Locale.ROOT).contains(piece))) return true;
        }
        return false;
    }

    /** What the player sees instead of an answer that gave the code away. */
    public static String hintInstead(Player player) {
        return "I won't write it for you, " + player.firstName() + ", but here's a hint: look at the examples on the cheat sheet, "
                + "then change them to do what the task asks.";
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
