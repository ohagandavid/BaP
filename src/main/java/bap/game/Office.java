package bap.game;

import java.util.List;
import java.util.Optional;

/**
 * What a player finds in their office: where they are (which project, which task), what the
 * boss asks, the hint, the goal, the cheat sheet for just this task, and the boss's set
 * lines. A player who has finished every task finds the level's closing words instead.
 */
public record Office(String where, String title, int index, String ask, String hint, List<String> goal,
                     List<CheatSheet.Card> cheatSheet, String greeting, String news, String helpLine, boolean finished) {

    /** The office of this player, on the task after the ones they have finished. */
    public static Office of(Player player, Curriculum curriculum) {
        String name = player.firstName();
        String helpLine = "What part of the task is tricky, " + name + "? Tell me and we'll work it out together.";
        Optional<Curriculum.Place> found = curriculum.at(player.done());
        if (found.isEmpty()) {
            int projects = curriculum.projects().size();
            String all = "You have finished all " + projects + " beginner projects, " + name + ": " + curriculum.total() + " tasks!";
            return new Office("Beginner level", "All " + projects + " beginner projects finished!", player.done(),
                    all + " The boss is getting the intermediate projects ready. Until then, the code box is yours to play with.",
                    null, List.of(), List.of(), "Welcome back, " + name + "! " + all, null, helpLine, true);
        }
        Curriculum.Place place = found.get();
        Project project = place.project();
        String about = project.name() + " is for " + project.customer() + ". " + project.brief();
        String greeting;
        if (player.done() == 0) {
            greeting = "Hi " + name + "! Welcome to " + player.company() + ". I'm the boss. Our first project: " + about
                    + " Your first job is on the board. Press Help any time you're stuck.";
        } else if (place.taskNumber() == 1) {
            greeting = "Welcome back, " + name + "! A new project: " + about;
        } else {
            greeting = "Welcome back, " + name + "! You are on task " + place.taskNumber() + " of " + project.name() + ".";
        }
        return new Office(
                "Project " + place.projectNumber() + " of " + curriculum.projects().size() + " · " + project.name(),
                "Task " + place.taskNumber() + " of " + project.tasks().size() + " · " + place.task().title(),
                player.done(), place.task().ask(), player.hints() ? "Hint: " + place.task().hint() : null, place.task().goal(),
                curriculum.cards(player.language(), place.task()), greeting,
                place.taskNumber() == 1 ? "A new project, " + name + "! " + about : null, helpLine, false);
    }

    /** What the boss says after a run of a task, from how it went. */
    public static String afterRun(Player player, Curriculum.Place place, Marking marking, boolean problem) {
        String name = player.firstName();
        if (problem) return "Something went wrong, " + name + ". Read the message under your code, and press Help if you're stuck.";
        if (marking.missing() != null) {
            return "That is the right answer, " + name + "! But this task asks you to " + marking.missing().ask() + ". Have another go.";
        }
        String line = place.task().goal().size() > 1 ? " Start with line " + marking.line() + "." : "";
        return switch (marking.check()) {
            case DONE -> "Well done, " + name + "! " + (place.endsLevel()
                    ? "That was the last task of the last project. You have finished every beginner project!"
                    : place.endsProject()
                    ? "That finishes " + place.project().name() + ": project finished! Press Next task to see what comes next."
                    : "Task finished! Press Next task when you're ready.");
            case CLOSE -> "So close, " + name + "! Check your output against the task's goal, letter by letter and comma by comma." + line;
            case NOT_YET -> "Your code ran, " + name + "! Now compare what it printed with the goal." + line;
        };
    }

    /** What the boss says after a run when there is no task left to mark it against. */
    public static String freePlay(Player player, boolean problem) {
        return problem ? "Something went wrong, " + player.firstName() + ". Read the message under your code."
                : "Your code ran, " + player.firstName() + "! There are no more beginner tasks, so try anything you like.";
    }

    /** What the boss says when Run is pressed on an empty code box. */
    public static String typeFirst(Player player) {
        return "Type some code in the code box first, " + player.firstName() + ", then press Run.";
    }
}
