package bap.game;

/**
 * How a run did against its task: how close the output is to the goal, the first line that
 * differs (0 when none does), and the idea the task needs that the code lacks (null when
 * none is missing, and never looked for until the output is right).
 */
public record Marking(Check check, int line, Technique missing) {
    /** Marks what code in the language printed against the task. */
    public static Marking of(Task task, Language language, String code, String output) {
        Check check = Check.of(task.goal(), output);
        Technique missing = check == Check.DONE ? Technique.missing(language, task.needs(), code).orElse(null) : null;
        return new Marking(check, Check.firstDifference(task.goal(), output), missing);
    }

    /** Whether the task is finished: the goal is printed and no idea it needs is missing. */
    public boolean done() {
        return check == Check.DONE && missing == null;
    }
}
