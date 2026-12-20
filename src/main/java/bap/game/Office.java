package bap.game;

import java.util.List;

/**
 * What a player finds in their office: the task on the board, its hint, the cheat sheet for
 * just that task, and the boss's words. The first task is the same for everyone for now.
 */
public record Office(String task, String hint, List<CheatSheetEntry> cheatSheet, String greeting, String helpLine, boolean done) {
    /** One line of the cheat sheet: what it is for, how it works, and an example. */
    public record CheatSheetEntry(String title, String how, String example) {}

    public static final String FIRST_TASK = "Make the robot say hello: print the words Hello, world!";
    public static final String FIRST_HINT = "Hint: words you want to show go inside quote marks.";

    /** The office of this player, on their first task. */
    public static Office of(Player player) {
        Language l = player.language();
        return new Office(
                FIRST_TASK,
                player.hints() ? FIRST_HINT : null,
                List.of(new CheatSheetEntry("Printing", l.printHow(), l.printExample())),
                "Hi " + player.firstName() + "! Welcome to " + player.company() + ". I'm the boss. Your first job is on the board. Press Help any time you're stuck.",
                "What part of the task is tricky, " + player.firstName() + "? Tell me and we'll work it out together.",
                player.firstTaskDone());
    }

    /** What the boss says after a run, from how it went. */
    public static String afterRun(Player player, Check check, boolean problem) {
        String name = player.firstName();
        if (problem) return "Something went wrong, " + name + ". Read the message under your code, and press Help if you're stuck.";
        return switch (check) {
            case DONE -> "Well done, " + name + "! The robot said hello. Task finished!";
            case CLOSE -> "So close, " + name + "! Check your output against the task, letter by letter and comma by comma.";
            case NOT_YET -> "Your code ran, " + name + "! Now compare what it printed with what the task asks for.";
        };
    }

    /** What the boss says when Run is pressed on an empty code box. */
    public static String typeFirst(Player player) {
        return "Type some code in the code box first, " + player.firstName() + ", then press Run.";
    }

    /** What the boss says when the player's language cannot run yet. */
    public static String comingSoon(Player player) {
        return player.language().label() + " is coming soon, " + player.firstName() + "! I'm still setting up its computer. Your code is safe in the box.";
    }
}
