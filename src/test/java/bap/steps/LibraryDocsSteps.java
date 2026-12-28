package bap.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The steps of tests/stories/context7.feature. Like RepoSteps they read the repo's own files,
 * not the page: the agents' front matter and rules, the settings, the swarm's tool list,
 * .mcp.json and CLAUDE.md, from the top folder, where the tests run.
 */
public class LibraryDocsSteps {
    private static final Path TOP = Path.of("").toAbsolutePath();
    static final ObjectMapper JSON = new ObjectMapper();
    private static final String PROJECT_TOOLS = "mcp__context7__*";
    private static final String CONNECTOR_TOOLS = "mcp__Context7__*";
    private static final Pattern EXACT_SERVER = Pattern.compile("@upstash/context7-mcp@\\d+\\.\\d+\\.\\d+");
    private static final Pattern LOOK_UP = Pattern.compile("(?i)\\blook(?:ed)? (?:it |an api |something )?up\\b");
    private static final Pattern NOT_USED_YET = Pattern.compile("(?i)\\b(?:does|do) not use yet\\b");

    private Path agentsDir;
    /** The agents that write against a library, as the story names them. */
    private List<String> writers;
    private String settingsFile;
    private String claudeMd;

    static String read(String file) throws IOException {
        return Files.readString(TOP.resolve(file));
    }

    /** Line breaks and runs of spaces become one space, so a reflowed paragraph still matches. */
    static String folded(String text) {
        return text.replaceAll("\\s+", " ");
    }

    /** The lines between the first two "---" lines of an agent's file. */
    private static List<String> frontMatter(String text) {
        List<String> lines = text.lines().toList();
        int end = lines.subList(1, lines.size()).indexOf("---") + 1;
        return end > 0 ? lines.subList(1, end) : List.of();
    }

    /** The agent's tools, split at the commas of its "tools:" line; null when it has no such line. */
    static List<String> toolsOf(String text) {
        return frontMatter(text).stream().filter(l -> l.startsWith("tools:")).findFirst()
                .map(l -> Arrays.stream(l.substring("tools:".length()).split(",")).map(String::strip).toList())
                .orElse(null);
    }

    /** The rules below the front matter as paragraphs and list items, each with its lines folded into one. */
    static List<String> rulesOf(String text) {
        List<String> lines = text.lines().toList();
        int start = lines.subList(1, lines.size()).indexOf("---") + 2;
        List<String> blocks = new ArrayList<>();
        StringBuilder block = new StringBuilder();
        for (String line : lines.subList(start, lines.size())) {
            if (line.isBlank() || line.matches("(?:- |\\d+\\. ).*")) {
                blocks.add(folded(block.toString()));
                block.setLength(0);
            }
            block.append(' ').append(line);
        }
        blocks.add(folded(block.toString()));
        return blocks;
    }

    List<Path> agentFiles() throws IOException {
        try (Stream<Path> files = Files.list(agentsDir)) {
            return files.filter(f -> f.toString().endsWith(".md")).sorted().toList();
        }
    }

    Path agent(String name) {
        return agentsDir.resolve(name + ".md");
    }

    /** The settings file the Given step named, for the steps of another class in the same scenario. */
    String settingsFile() {
        return settingsFile;
    }

    @Given("the agents in {string}")
    public void theAgentsIn(String folder) {
        agentsDir = TOP.resolve(folder);
        assertTrue(Files.isDirectory(agentsDir), folder + " is missing");
    }

    @Then("{string}, {string}, {string} and {string} have Context7's tools, from the project's own server or from the owner's Context7 connector")
    public void haveContext7(String first, String second, String third, String fourth) throws IOException {
        writers = List.of(first, second, third, fourth);
        for (String name : writers) {
            List<String> tools = toolsOf(Files.readString(agent(name)));
            String where = ".claude/agents/" + name + ".md";
            assertTrue(tools != null, where + " has no tools: line in its front matter");
            assertTrue(tools.contains(PROJECT_TOOLS), where + " lacks " + PROJECT_TOOLS + " (the project's own server) on its tools: line: " + tools);
            assertTrue(tools.contains(CONNECTOR_TOOLS), where + " lacks " + CONNECTOR_TOOLS + " (the owner's connector) on its tools: line: " + tools);
        }
    }

    @Then("each one's file says when to look something up")
    public void eachSaysWhen() throws IOException {
        for (String name : writers) {
            // One rule of the file must hold all three: Context7, to look an API up, and that this is for
            // what the project does not use yet. Deleting the rule leaves no paragraph that does.
            boolean says = rulesOf(Files.readString(agent(name))).stream().anyMatch(rule -> rule.contains("Context7")
                    && LOOK_UP.matcher(rule).find() && NOT_USED_YET.matcher(rule).find());
            assertTrue(says, ".claude/agents/" + name + ".md has no rule that says to look an API up with Context7 before using what the project does not use yet");
        }
    }

    @Then("no other agent has them")
    public void noOtherAgent() throws IOException {
        List<Path> others = agentFiles().stream()
                .filter(f -> !writers.contains(f.getFileName().toString().replace(".md", "")))
                .toList();
        assertFalse(others.isEmpty(), "no other agent files were found in .claude/agents/");
        for (Path file : others) {
            List<String> tools = toolsOf(Files.readString(file));
            String where = ".claude/agents/" + file.getFileName();
            assertTrue(tools != null, where + " has no tools: line, so it would have every tool, Context7's too");
            assertEquals(List.of(), tools.stream().filter(t -> t.toLowerCase().contains("context7")).toList(),
                    where + " has Context7's tools but writes against no library");
        }
    }

    @Given("the settings in {string}")
    public void theSettingsIn(String file) throws IOException {
        settingsFile = file;
        assertTrue(Files.exists(TOP.resolve(file)), file + " is missing");
    }

    static List<String> strings(JsonNode array) {
        List<String> out = new ArrayList<>();
        array.forEach(n -> out.add(n.asText()));
        return out;
    }

    @Then("they allow Context7's tools, so a session runs a lookup without a question, a headless one too")
    public void settingsAllow() throws IOException {
        JsonNode settings = JSON.readTree(read(settingsFile));
        JsonNode permissions = settings.path("permissions");
        assertTrue(strings(permissions.path("allow")).contains(PROJECT_TOOLS), settingsFile + " does not allow " + PROJECT_TOOLS + " in permissions.allow");
        for (String list : List.of("ask", "deny")) {
            assertEquals(List.of(), strings(permissions.path(list)).stream().filter(r -> r.toLowerCase().contains("context7")).toList(),
                    settingsFile + " names Context7 in permissions." + list + ", so a lookup would be asked or refused");
        }
        assertTrue(strings(settings.path("enabledMcpjsonServers")).contains("context7"), settingsFile + " does not have context7 in enabledMcpjsonServers");
    }

    @Then("a headless swarm worker is handed Context7's tools by name, because the settings' allow rules do not count in its fresh worktree")
    public void workerTools() throws IOException {
        List<String> lines = read(".claude/swarm-lib.sh").lines().toList();
        int at = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).strip().startsWith("local tools=\"")) at = i;
        }
        assertTrue(at >= 0, ".claude/swarm-lib.sh has no local tools=\"...\" line for the worker");
        List<String> tools = Arrays.stream(lines.get(at).strip().replaceFirst("^local tools=\"", "").replaceFirst("\"$", "").split(",")).toList();
        assertTrue(tools.contains(PROJECT_TOOLS), "the worker's tools in .claude/swarm-lib.sh lack " + PROJECT_TOOLS + ": " + tools);
        StringBuilder comment = new StringBuilder();
        for (int i = at - 1; i >= 0 && lines.get(i).strip().startsWith("#"); i--) comment.insert(0, lines.get(i).strip().substring(1) + " ");
        assertTrue(folded(comment.toString()).contains("a fresh worktree is not trusted"),
                "the comment above the worker's tools in .claude/swarm-lib.sh does not say that a fresh worktree is not trusted");
    }

    @Then("{string} still starts Context7 at one exact version")
    public void oneExactVersion(String file) throws IOException {
        JsonNode server = JSON.readTree(read(file)).path("mcpServers").path("context7");
        assertEquals("npx", server.path("command").asText(), file + " does not start context7 with npx");
        List<String> args = strings(server.path("args"));
        assertTrue(args.size() == 1 && EXACT_SERVER.matcher(args.get(0)).matches(),
                file + " does not start context7 at one exact version (@upstash/context7-mcp@1.2.3, no ^, ~, latest or range): " + args);
    }

    @Given("the repo's {string}")
    public void theRepos(String file) throws IOException {
        String text = folded(read(file));
        int from = text.indexOf("## 2. ");
        int to = text.indexOf("## 3. ");
        assertTrue(from >= 0 && to > from, file + " has no section 2 before a section 3");
        claudeMd = text.substring(from, to);
    }

    private void says(String sentence) {
        assertTrue(claudeMd.contains(folded(sentence)), "CLAUDE.md, section 2, does not say: " + sentence);
    }

    @Then("it says a lookup sends Context7's service the library's name and the question, word for word")
    public void saysWhatIsSent() {
        says("Context7's service gets the library's name and your question, word for word");
    }

    @Then("it has the agent keep the question general: none of BaP's code, no key or password, and nobody's name goes in it")
    public void keepsItGeneral() {
        says("So keep the question general: none of BaP's code, no key or password, and nobody's name goes in it.");
    }

    @Then("it no longer says that nothing of the project's code is sent: this is a rule for the agent, and nothing enforces it")
    public void noLongerClaimsNothingSent() {
        assertFalse(Pattern.compile("(?i)and nothing of (?:this|the) project's code").matcher(claudeMd).find(),
                "CLAUDE.md, section 2, still claims that nothing of the project's code is sent");
        says("Nothing enforces that but you.");
    }

    @Then("it says to switch Context7 off by moving it from the settings' enabled servers to their disabled servers, and no longer that taking it out of the enabled servers is enough")
    public void switchOff() {
        says("The owner moves `context7` from `enabledMcpjsonServers` to `disabledMcpjsonServers` in `.claude/settings.json`.");
        says("Taking it out of the first list is not enough");
        assertFalse(claudeMd.contains("to switch it off, take `context7` out of `enabledMcpjsonServers`"),
                "CLAUDE.md, section 2, still says that taking context7 out of enabledMcpjsonServers switches it off");
    }

    @Then("it says a cloud session that does not start the project's servers has Context7 only through the Context7 connector, which the owner connects once on claude.ai")
    public void cloudConnector() {
        says("A cloud session that does not start the project's servers has Context7 only through the Context7 connector, which the owner connects once on claude.ai.");
    }

    @Then("it has a session without Context7 read the library as it is installed in the project, or say that it is guessing")
    public void withoutContext7() {
        says("read the library as it is installed in the project");
        says("or say that you are guessing");
    }
}
