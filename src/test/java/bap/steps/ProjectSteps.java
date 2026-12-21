package bap.steps;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.boss.FakeClaude;
import bap.game.Curriculum;
import bap.game.Player;
import bap.pages.OfficePage;
import bap.store.PlayerStore;
import bap.store.TaskFiles;
import bap.support.TestApp;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.io.IOException;
import java.util.List;

/**
 * The steps of tests/stories/beginner-projects.feature. A player is put on a later task by
 * rewriting their save, as if they had finished the tasks before it, and opening the app again.
 */
public class ProjectSteps {
    private final World world;

    public ProjectSteps(World world) {
        this.world = world;
    }

    private OfficePage office() {
        return new OfficePage(world.page);
    }

    /** The player of this scenario's browser, as the app has them saved. */
    static Player saved(World world) throws IOException {
        return new PlayerStore(TestApp.data()).find(id(world)).orElseThrow();
    }

    private static String id(World world) {
        return world.context.cookies().stream().filter(c -> c.name.equals("bap-player")).findFirst().orElseThrow().value;
    }

    private void haveFinished(int tasks) throws IOException {
        Player p = saved(world);
        new PlayerStore(TestApp.data()).save(id(world), new Player(p.firstName(), p.company(), p.language(), p.hints(), tasks, p.code()));
        new SetupSteps(world).opensTheApp();
    }

    @Given("they have reached task {int} of project {int}")
    public void reached(int task, int project) throws IOException {
        Curriculum beginner = TaskFiles.beginner();
        int before = beginner.projects().stream().limit(project - 1).mapToInt(p -> p.tasks().size()).sum();
        haveFinished(before + task - 1);
        assertThat(office().taskWhere()).containsText("Project " + project + " of ");
        assertThat(office().taskTitle()).containsText("Task " + task + " of ");
    }

    @Given("they have finished every beginner project")
    public void finishedEverything() throws IOException {
        haveFinished(TaskFiles.beginner().total());
    }

    @Then("the task card says project {int} of {int}, {string}")
    public void cardSaysProject(int project, int projects, String name) {
        assertThat(office().taskWhere()).hasText("Project " + project + " of " + projects + " · " + name);
    }

    @Then("the task card says task {int} of {int}, {string}")
    public void cardSaysTask(int task, int tasks, String title) {
        assertThat(office().taskTitle()).hasText("Task " + task + " of " + tasks + " · " + title);
    }

    @Then("the task card says all {int} beginner projects are finished")
    public void cardSaysAllFinished(int projects) {
        assertThat(office().taskTitle()).hasText("All " + projects + " beginner projects finished!");
        assertThat(office().task()).containsText("You have finished all " + projects + " beginner projects");
        assertThat(office().goal()).isHidden();
    }

    @Then("the goal reads {string}")
    public void goalReads(String goal) {
        assertThat(office().goal()).hasText(goal);
    }

    @Then("the goal reads:")
    public void goalReadsLines(String goal) {
        assertThat(office().goal()).isVisible();
        assertEquals(goal, office().goal().textContent(), "the goal, line for line");
    }

    @When("they type this code:")
    public void typeLines(String code) {
        office().writeCode(code);
        world.code = code;
    }

    @When("they press Next task")
    public void pressNext() {
        office().nextButton().click();
    }

    @Then("they are not offered the next task")
    public void noNext() {
        assertThat(office().task()).isVisible();
        assertThat(office().nextButton()).isHidden();
    }

    @Then("their code is still in the code box")
    public void codeStillThere() {
        assertThat(office().codeBox()).hasValue(world.code);
    }

    @Then("the boss welcomes {string} back")
    public void welcomesBack(String firstName) {
        assertThat(office().chat()).containsText("Welcome back, " + firstName + "!");
    }

    @Then("the boss says to look at line {int}")
    public void lookAtLine(int line) {
        assertThat(office().bossMessages().last()).containsText("Start with line " + line + ".");
    }

    @Then("the boss says the answer is right and asks them to let the computer do the sum")
    public void rightButNoSum() {
        assertThat(office().bossMessages().last()).containsText("That is the right answer");
        assertThat(office().bossMessages().last()).containsText("let the computer do the sum");
    }

    @Then("the cheat sheet shows only these cards: {}")
    public void onlyTheseCards(String titles) {
        assertThat(office().cardTitles()).hasText(titles.split(", "));
    }

    @Then("the boss says the project {string} is finished")
    public void projectFinished(String project) {
        assertThat(office().bossMessages().last()).containsText("That finishes " + project + ": project finished!");
    }

    @Then("the boss says the new project is for {string}")
    public void newProjectFor(String customer) {
        assertThat(office().bossMessages().last()).containsText("A new project");
        assertThat(office().bossMessages().last()).containsText(" is for " + customer + ".");
    }

    @Then("the boss is told the project is {string} and the task is {string}")
    public void bossKnows(String project, String task) {
        // The stand-in Claude's answer in the chat marks the moment it has been asked.
        assertThat(office().bossMessages().last()).containsText("Great question!");
        List<String> sent = FakeClaude.get().requests();
        String last = sent.get(sent.size() - 1);
        assertTrue(last.contains("Their project: " + project + ",") && last.contains("\\\"" + task + "\\\""), last);
        assertTrue(last.contains("My task: " + task + ":"), last);
    }
}
