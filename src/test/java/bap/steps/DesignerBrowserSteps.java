package bap.steps;

import static bap.steps.LibraryDocsSteps.JSON;
import static bap.steps.LibraryDocsSteps.folded;
import static bap.steps.LibraryDocsSteps.read;
import static bap.steps.LibraryDocsSteps.rulesOf;
import static bap.steps.LibraryDocsSteps.strings;
import static bap.steps.LibraryDocsSteps.toolsOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import io.cucumber.java.en.Then;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The steps of tests/stories/designer-browser.feature. Its two Given steps are LibraryDocsSteps',
 * which PicoContainer hands to this class, so both read what the scenario named. Like those, these
 * steps read the repo's own files, not the page.
 */
public class DesignerBrowserSteps {
    private static final String BROWSER_TOOLS = "mcp__playwright__*";
    private static final String DESIGNER = ".claude/agents/designer.md";
    private static final Pattern EXACT_SERVER = Pattern.compile("@playwright/mcp@\\d+\\.\\d+\\.\\d+");

    private final LibraryDocsSteps repo;
    /** The agent the story gives the browser to, as its first step names it. */
    private String browserAgent;

    public DesignerBrowserSteps(LibraryDocsSteps repo) {
        this.repo = repo;
    }

    private static boolean namesPlaywright(String rule) {
        return rule.toLowerCase().contains("playwright");
    }

    @Then("{string} has the tools of the project's Playwright server")
    public void hasTheBrowser(String name) throws IOException {
        browserAgent = name;
        assertTrue(JSON.readTree(read(".mcp.json")).path("mcpServers").has("playwright"), ".mcp.json has no server called playwright");
        String where = ".claude/agents/" + name + ".md";
        List<String> tools = toolsOf(Files.readString(repo.agent(name)));
        assertTrue(tools != null, where + " has no tools: line in its front matter");
        assertTrue(tools.contains(BROWSER_TOOLS), where + " lacks " + BROWSER_TOOLS + " on its tools: line: " + tools);
        assertTrue(tools.contains("TaskStop"), where + " lacks TaskStop on its tools: line, so it could not stop the app it started to look at: " + tools);
    }

    @Then("no other agent has the browser's tools: the main session has them already, and the rest do without")
    public void noOtherAgentHasTheBrowser() throws IOException {
        List<Path> others = repo.agentFiles().stream()
                .filter(f -> !f.equals(repo.agent(browserAgent)))
                .toList();
        assertFalse(others.isEmpty(), "no other agent files were found in .claude/agents/");
        for (Path file : others) {
            List<String> tools = toolsOf(Files.readString(file));
            String where = ".claude/agents/" + file.getFileName();
            assertTrue(tools != null, where + " has no tools: line, so it would have every tool, the browser's too");
            assertEquals(List.of(), tools.stream().filter(DesignerBrowserSteps::namesPlaywright).toList(),
                    where + " has the browser's tools, which only the " + browserAgent + " is to have");
        }
    }

    @Then("its file has it open only BaP's own page: this is a rule for the agent, and nothing enforces it")
    public void opensOnlyBapsPage() throws IOException {
        String rule = "Open only BaP's own page with it: nothing enforces that but you.";
        assertTrue(rulesOf(Files.readString(repo.agent(browserAgent))).stream().anyMatch(r -> r.contains(rule)),
                ".claude/agents/" + browserAgent + ".md does not say: " + rule);
    }

    @Then("they allow the browser's tools, so a session opens, reads and clicks through the page without a question, a headless one too")
    public void settingsAllowTheBrowser() throws IOException {
        String file = repo.settingsFile();
        JsonNode settings = JSON.readTree(read(file));
        JsonNode permissions = settings.path("permissions");
        List<String> allow = strings(permissions.path("allow"));
        assertTrue(allow.contains(BROWSER_TOOLS), file + " does not allow " + BROWSER_TOOLS + " in permissions.allow");
        assertEquals(List.of(), strings(permissions.path("deny")).stream().filter(DesignerBrowserSteps::namesPlaywright).toList(),
                file + " names a Playwright tool in permissions.deny, so it would be refused");
        assertEquals(List.of(), strings(permissions.path("ask")).stream()
                        .filter(r -> r.startsWith("mcp__playwright") && !r.equals("mcp__playwright__browser_run_code_unsafe")).toList(),
                file + " names a browser tool in permissions.ask, so it would ask the owner");
        assertTrue(strings(settings.path("enabledMcpjsonServers")).contains("playwright"), file + " does not have playwright in enabledMcpjsonServers");
        // A session can open the page only if something serves it. BAP_DATA keeps that look off the
        // owner's real data, ~/.bap, which holds the players' saves and the Claude API key.
        allowsToServe(file, allow, "BAP_DATA=build/look ./gradlew run --args=0", "Bash(BAP_DATA=build/look ./gradlew run:*)");
        allowsToServe(file, allow, "install -D /dev/null build/look/claude-api-key", "Bash(install -D /dev/null build/look/claude-api-key)");
    }

    private static void allowsToServe(String settings, List<String> allow, String command, String rule) throws IOException {
        // The main session has the browser too, and it reads CLAUDE.md, not the designer's file.
        for (String file : List.of(DESIGNER, "CLAUDE.md")) {
            assertTrue(folded(read(file)).contains("`" + command + "`"),
                    file + " does not give the command `" + command + "`, which serves the page on a scratch data folder, never the owner's ~/.bap");
        }
        assertTrue(allow.contains(rule), settings + " does not allow " + rule + " in permissions.allow, so `" + command + "` would ask or be refused");
    }

    @Then("the one tool that can run any code on the machine, {string}, still asks")
    public void runningCodeStillAsks(String tool) throws IOException {
        String file = repo.settingsFile();
        String rule = "mcp__playwright__" + tool;
        assertTrue(strings(JSON.readTree(read(file)).path("permissions").path("ask")).contains(rule),
                file + " does not have " + rule + " in permissions.ask, so any code could run on the machine without a question");
    }

    @Then("{string} still starts Playwright's server at one exact version")
    public void oneExactPlaywright(String file) throws IOException {
        JsonNode server = JSON.readTree(read(file)).path("mcpServers").path("playwright");
        assertEquals("npx", server.path("command").asText(), file + " does not start playwright with npx");
        List<String> args = strings(server.path("args"));
        assertTrue(!args.isEmpty() && EXACT_SERVER.matcher(args.get(0)).matches(),
                file + " does not start playwright at one exact version (@playwright/mcp@1.2.3, no ^, ~, latest or range): " + args);
        String all = " " + String.join(" ", args) + " ";
        assertTrue(all.contains(" --headless "), file + " does not start playwright with --headless: " + args);
        assertTrue(all.contains(" --browser chromium "), file + " does not start playwright with --browser chromium: " + args);
    }
}
