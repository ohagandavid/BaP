package bap.game;

import java.util.List;
import java.util.Map;

/** One of the boss's projects: a small app for a customer, and the tasks that build it, in order. */
public record Project(String name, String customer, String brief, String ideas, List<Task> tasks) {
    /** The project a project file describes: its own block first, then a block for each task. */
    public static Project parse(String text) {
        List<Map<String, String>> blocks = Blocks.parse(text);
        if (blocks.size() < 2) throw new IllegalArgumentException("A project file needs the project's block and at least one task");
        Map<String, String> head = blocks.get(0);
        String name = Blocks.need(head, "project", "A project");
        String where = "The project \"" + name + "\"";
        return new Project(name, Blocks.need(head, "customer", where), Blocks.need(head, "brief", where),
                Blocks.need(head, "ideas", where), blocks.stream().skip(1).map(Task::of).toList());
    }
}
