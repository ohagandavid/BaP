package bap.game;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Everything the boss has to hand out at one level: the projects in order, and each
 * language's cheat sheet. Every card a task uses must be on every language's sheet, so a
 * curriculum with a card missing cannot be made.
 */
public record Curriculum(List<Project> projects, Map<Language, CheatSheet> sheets) {
    /** Where a task sits: its project and its own number, both counted from 1, and whether it ends its project or the level. */
    public record Place(int projectNumber, int taskNumber, Project project, Task task, boolean endsProject, boolean endsLevel) {}

    public Curriculum {
        for (Project project : projects) {
            for (Task task : project.tasks()) {
                for (String card : task.uses()) {
                    for (Language language : Language.values()) {
                        CheatSheet sheet = sheets.get(language);
                        if (sheet == null || !sheet.cards().containsKey(card)) {
                            throw new IllegalArgumentException("The task \"" + task.title() + "\" uses the card \"" + card + "\", which " + language.label() + "'s cheat sheet does not have");
                        }
                    }
                }
            }
        }
    }

    /** How many tasks there are in all. */
    public int total() {
        return projects.stream().mapToInt(p -> p.tasks().size()).sum();
    }

    /** The task of a player who has finished this many: the next one, or none when every task is done. */
    public Optional<Place> at(int finished) {
        int before = 0;
        for (int p = 0; p < projects.size(); p++) {
            List<Task> tasks = projects.get(p).tasks();
            if (finished < before + tasks.size()) {
                int t = finished - before;
                boolean endsProject = t == tasks.size() - 1;
                return Optional.of(new Place(p + 1, t + 1, projects.get(p), tasks.get(t), endsProject, endsProject && p == projects.size() - 1));
            }
            before += tasks.size();
        }
        return Optional.empty();
    }

    /** The cards a task shows a player of this language, in the task's order. */
    public List<CheatSheet.Card> cards(Language language, Task task) {
        return task.uses().stream().map(sheets.get(language).cards()::get).toList();
    }
}
