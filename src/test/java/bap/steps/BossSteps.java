package bap.steps;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.boss.FakeClaude;
import bap.game.Curriculum;
import bap.game.Player;
import bap.pages.OfficePage;
import bap.pages.SetupPage;
import bap.store.TaskFiles;
import bap.support.Solutions;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.io.IOException;
import java.util.List;

/**
 * The steps of tests/stories/real-boss.feature, and of opus-5-6.feature where it is about the
 * boss. Claude is the stand-in FakeClaude: it gives set answers and keeps what it was sent,
 * so the steps can check what the boss was told.
 */
public class BossSteps {
    private final World world;

    public BossSteps(World world) {
        this.world = world;
    }

    private OfficePage office() {
        return new OfficePage(world.page);
    }

    private static String lastSent() {
        List<String> sent = FakeClaude.get().requests();
        return sent.get(sent.size() - 1);
    }

    @When("they ask the boss {string}")
    public void ask(String message) {
        office().askBoss(message);
    }

    @When("they ask the boss {int} questions")
    public void askMany(int count) {
        for (int i = 1; i <= count; i++) office().askBoss("Question " + i);
    }

    /** The first line of the reference solution of the task the player is on: the code that prints its goal. */
    private String finished() throws IOException {
        Player player = ProjectSteps.saved(world);
        Curriculum.Place place = TaskFiles.beginner().at(player.done()).orElseThrow();
        return Solutions.of(player.language(), place.projectNumber(), place.taskNumber()).lines().findFirst().orElseThrow();
    }

    @Given("Claude would answer with the finished code")
    public void wouldGiveItAway() throws IOException {
        FakeClaude.get().reply("Sure! Type " + finished() + " and press Run.");
    }

    @Given("Claude cannot be reached")
    public void unreachable() {
        FakeClaude.get().down();
    }

    @Then("the boss answers in the chat")
    public void answers() {
        assertThat(office().bossMessages().last()).containsText("Great question!");
    }

    /** "5.6" as the model id Anthropic gives that Opus. */
    private static String opus(String version) {
        return "claude-opus-" + version.replace('.', '-');
    }

    @Then("Claude was asked as Claude Opus {word}, at {word} effort, for at most {word} tokens")
    public void askedAs(String version, String effort, String tokens) {
        assertThat(office().bossMessages().last()).containsText("Great question!");
        String sent = lastSent();
        assertTrue(sent.contains("\"model\":\"" + opus(version) + "\""), sent);
        assertTrue(sent.contains("\"effort\":\"" + effort + "\""), sent);
        assertTrue(sent.matches("(?s).*\"max_tokens\":" + tokens.replace(",", "") + "\\b.*"), sent);
    }

    @Then("Claude was asked whether the key may use Claude Opus {word}")
    public void keyCheckedAgainst(String version) {
        List<String> checks = FakeClaude.get().modelChecks();
        assertFalse(checks.isEmpty(), "Claude was asked about the key");
        assertEquals(List.of(world.givenKey + " " + opus(version)), checks.stream().distinct().toList());
    }

    @Then("the chat shows their question as theirs")
    public void questionIsTheirs() {
        assertThat(office().myMessages().last()).hasText("You: What does print do?");
    }

    @Then("the boss is asked about the task, their code and the error")
    public void askedAboutEverything() {
        assertThat(office().bossMessages().last()).containsText("Great question!");
        String sent = lastSent();
        assertTrue(sent.contains("Make the robot say hello"), sent);
        assertTrue(sent.contains("print(Hello, world!)"), sent);
        assertTrue(sent.contains("SyntaxError") || sent.contains("never closed") || sent.contains("invalid syntax"), sent);
    }

    @Then("the chat does not show the finished code")
    public void finishedCodeHidden() throws IOException {
        assertThat(office().bossMessages().last()).not().containsText(finished());
        assertFalse(office().chat().innerText().contains(finished()));
    }

    @Then("the boss gives a hint instead")
    public void hintInstead() {
        assertThat(office().bossMessages().last()).containsText("I won't write it for you");
    }

    @Then("the boss was sent their earlier message too")
    public void rememberedEarlier() {
        String sent = lastSent();
        assertTrue(sent.contains("My robot is called Zed") && sent.contains("What is my robot called?"), sent);
    }

    @Then("the boss was sent no more than the last {int} messages")
    public void boundedMemory(int remembered) {
        String sent = lastSent();
        int messages = sent.split("\"role\":").length - 1;
        assertEquals(remembered + 1, messages, "the last " + remembered + " messages and the new question");
        assertFalse(sent.contains("\"Question 1\""), "the oldest question is forgotten");
        assertTrue(sent.contains("\"Question 12\""));
    }

    @Then("the boss says they are away for a moment")
    public void away() {
        assertThat(office().bossMessages().last()).containsText("away from the desk for a moment");
    }

    @Then("they can still run their code")
    public void stillRuns() {
        office().typeCode("print(\"Hi\")");
        office().pressRun();
        assertThat(office().output()).hasText("Hi\n");
    }

    @When("they give a Claude API key that Claude does not accept")
    public void rejectedKey() {
        new SetupSteps(world).giveKey(FakeClaude.REJECTED + "0000000000");
    }

    @Then("they are told Claude did not accept the key")
    public void toldRejected() {
        assertThat(new SetupPage(world.page).error()).hasText("Claude did not accept that key. Check it and try again.");
    }

    @Then("they are still asked for a Claude API key")
    public void stillAsked() {
        assertThat(new SetupPage(world.page).keyField()).isVisible();
    }
}
