package bap.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.cucumber.java.en.Then;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * The steps of tests/stories/opus-5-6.feature that are about the agents. They read the repo's
 * own files, from its top folder, where the tests run: each agent's file in .claude/agents/
 * and the table in .claude/orchestra.md, which .claude/check-agents.sh holds to each other.
 */
public class AgentsSteps {
    private static final Path TOP = Path.of("").toAbsolutePath();
    /**
     * Every job but the planner's, with the model and the effort it had before the planner moved.
     * The orchestra says a job moves by changing its file and the table; this list is a third
     * place, for as long as the story holds the other jobs still: a job moved on purpose is
     * moved here too, with the story's step.
     */
    private static final Map<String, String> OTHERS = Map.of(
            "story-writer", "claude-fable-5-2|",
            "reviewer", "claude-fable-5-2|low",
            "unit-tester", "claude-sonnet-5-5|",
            "implementer", "claude-sonnet-5-5|",
            "designer", "claude-sonnet-5-5|",
            "test-runner", "claude-haiku-5-5|",
            "doc-writer", "claude-haiku-5-5|",
            "shipper", "claude-haiku-5-5|low");
    /** The one row of the table with no agent here: a Java project has no screen pictures to describe. */
    private static final Map<String, String> ROW_ONLY = Map.of("screen-describer", "claude-haiku-5-5|low");

    /** A value from the front matter of an agent's file, or nothing when the file does not give it. */
    private static String front(Path file, String key) throws IOException {
        List<String> lines = Files.readAllLines(file);
        for (String line : lines.subList(1, lines.subList(1, lines.size()).indexOf("---") + 1)) {
            if (line.startsWith(key + ":")) return line.substring(key.length() + 1).strip();
        }
        return "";
    }

    /** Each agent with a file, as "model|effort". */
    private static Map<String, String> files() throws IOException {
        Map<String, String> agents = new TreeMap<>();
        try (Stream<Path> list = Files.list(TOP.resolve(".claude/agents"))) {
            for (Path file : list.toList()) {
                agents.put(file.getFileName().toString().replaceFirst("\\.md$", ""), front(file, "model") + "|" + front(file, "effort"));
            }
        }
        return agents;
    }

    /** Each row of the orchestra's table of agents, as "model|effort". */
    private static Map<String, String> table() throws IOException {
        Map<String, String> rows = new TreeMap<>();
        boolean inTable = false;
        for (String line : Files.readAllLines(TOP.resolve(".claude/orchestra.md"))) {
            if (line.startsWith("| Agent | Model | Effort |")) {
                inTable = true;
            } else if (inTable && !line.startsWith("|")) {
                break;
            } else if (inTable && !line.startsWith("| ---")) {
                String[] cells = line.split("\\|");
                rows.put(cells[1].replace("`", "").strip(), cells[2].replace("`", "").strip() + "|" + cells[3].strip());
            }
        }
        return rows;
    }

    @Then("the planner's file and the orchestra's table both name {word}")
    public void plannerNames(String model) throws IOException {
        assertEquals(model + "|", files().get("planner"), "the planner's file");
        assertEquals(model + "|", table().get("planner"), "the planner's row in the orchestra's table");
    }

    @Then("every other agent has the model and the effort it had before")
    public void othersAsBefore() throws IOException {
        Map<String, String> files = files();
        files.remove("planner");
        String moved = " (a job moved on purpose is moved in AgentsSteps.OTHERS too, with this step of tests/stories/opus-5-6.feature)";
        assertEquals(new TreeMap<>(OTHERS), files, "the agents' files, the planner's aside" + moved);
        Map<String, String> rows = table();
        rows.remove("planner");
        Map<String, String> expected = new TreeMap<>(OTHERS);
        expected.putAll(ROW_ONLY);
        assertEquals(expected, rows, "the orchestra's table, the planner's row aside" + moved);
    }
}
