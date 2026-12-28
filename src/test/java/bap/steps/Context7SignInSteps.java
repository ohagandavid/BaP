package bap.steps;

import static bap.steps.LibraryDocsSteps.JSON;
import static bap.steps.LibraryDocsSteps.read;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import io.cucumber.java.en.Then;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.StreamSupport;

/**
 * The steps of tests/stories/context7-sign-in.feature (and the one .mcp.json step that
 * context7.feature shares with it). Like LibraryDocsSteps, whose Given steps PicoContainer hands
 * to this class, they read the repo's own files: nothing is signed in and no server is contacted.
 */
public class Context7SignInSteps {
    /**
     * SHA-256 sums of the rule and the skill as Context7's own setup wrote them
     * (`npx ctx7 setup --claude --mcp --oauth --project`, on 2026-12-28). They are Context7's words,
     * not ours, so a sum is the way to say "word for word": taking newer words over is a change made
     * on purpose, with the sum changed beside it.
     */
    private static final String RULE_SUM = "1df320850518c787a8a0b8cc4a18a13ded4a83dd9ee8ba28284359bb5a6ed185";
    private static final String SKILL_SUM = "c4adf205fb49a5bd14e55d0d78ebb784fa528dbf312beadddb1491de7217e925";

    private final LibraryDocsSteps repo;

    public Context7SignInSteps(LibraryDocsSteps repo) {
        this.repo = repo;
    }

    private static String sha256(String file) throws IOException, NoSuchAlgorithmException {
        byte[] bytes = Files.readAllBytes(Path.of("").toAbsolutePath().resolve(file));
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    @Then("{string} names Context7's own server, {string}, with no key in it, and starts no copy on the machine")
    public void namesContext7sOwnServer(String file, String url) throws IOException {
        JsonNode server = JSON.readTree(read(file)).path("mcpServers").path("context7");
        // Exactly these two fields: a headers object would carry a key, and a command would start a copy.
        List<String> fields = StreamSupport.stream(((Iterable<String>) server::fieldNames).spliterator(), false).sorted().toList();
        assertEquals(List.of("type", "url"), fields, file + " must give the context7 entry a type and a url and nothing else (no headers, no key, no command): " + fields);
        assertEquals("http", server.path("type").asText(), file + " does not reach context7 over http");
        assertEquals(url, server.path("url").asText(), file + " does not point context7 at " + url);
    }

    @Then("the rule and the skill that Context7's setup writes for Claude Code are in the repo, word for word")
    public void ruleAndSkillAreContext7s() throws Exception {
        assertEquals(RULE_SUM, sha256(".claude/rules/context7.md"), ".claude/rules/context7.md is not the rule Context7's setup wrote");
        assertEquals(SKILL_SUM, sha256(".claude/skills/context7-mcp/SKILL.md"), ".claude/skills/context7-mcp/SKILL.md is not the skill Context7's setup wrote");
    }

    @Then("it says how the owner signs in: in Claude Code, type \"\\/mcp\", choose context7, then \"Authenticate\"")
    public void howTheOwnerSignsIn() {
        repo.says("Signing in to Context7 is the owner's.");
        repo.says("open BaP in Claude Code, type `/mcp`, choose context7, then \"Authenticate\".");
    }

    @Then("it gives \"claude mcp login context7\" for a machine without a browser")
    public void withoutABrowser() {
        repo.says("On a machine without a browser: open BaP in Claude Code once, leave it, and run `claude mcp login context7` in its folder.");
    }

    @Then("it says that the sign-in covers every project and swarm worker on that machine, and that it can run out")
    public void coversEveryProject() {
        repo.says("The sign-in covers every project and swarm worker on that machine, and it can run out.");
    }

    @Then("it leaves the sign-in to the owner: no agent signs in, or asks for a key or a password")
    public void leavesItToTheOwner() {
        repo.says("Signing in to Context7 is the owner's.");
        repo.says("Never sign in yourself, and never ask for a key or a password.");
        repo.says("Where nobody has signed in, Claude Code may offer you two tools that start it, `mcp__context7__authenticate` and `mcp__context7__complete_authentication`: leave them alone.");
    }

    @Then("it has the session say in one line that Context7 needs the owner to sign in")
    public void saysInOneLine() {
        repo.says("Where nobody has signed in, or the sign-in has run out, say in one line that Context7 needs the owner to sign in, and work on.");
        repo.says("Say nothing when your `tools:` line leaves Context7 out, or when the owner has switched it off: you are meant to be without it.");
    }

    @Then("it says a cloud session still has Context7 only through the owner's connector, because nobody can sign in there")
    public void cloudCannotSignIn() {
        repo.says("A cloud session that does not start the project's servers has Context7 only through the Context7 connector, which the owner connects once on claude.ai.");
        repo.says("Nobody can sign in from a cloud session.");
        repo.says("When you also have the tools of the owner's Context7 connector, use this server's, `mcp__context7__*`: only those run without a question.");
    }

    @Then("it says that lookups are made, and counted, under the account that signed in")
    public void countedUnderTheAccount() {
        repo.says("Lookups are made, and counted, under the account that signed in");
    }

    @Then("it says that every session connects to Context7 when it starts, before anything is looked up")
    public void connectsAtStart() {
        repo.says("every session connects to Context7 when it starts, before anything is looked up");
    }

    @Then("it says the rule to keep a question general also holds for whatever other tools the owner has turned on at Context7, such as the one that sends it feedback")
    public void otherToolsToo() {
        repo.says("So keep the question general: none of BaP's code, no key or password, and nobody's name goes in it. The same holds for whatever other tools the owner has turned on at Context7, such as the one that sends it feedback.");
    }
}
