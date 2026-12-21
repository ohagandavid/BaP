package bap.steps;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.pages.OfficePage;
import bap.pages.SetupPage;
import bap.pages.SignupPage;
import bap.pages.Window;
import com.microsoft.playwright.options.BoundingBox;
import io.cucumber.java.en.But;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** The steps of signing up and of the office in tests/stories/new-player.feature. */
public class OfficeSteps {
    private final World world;

    public OfficeSteps(World world) {
        this.world = world;
    }

    private SignupPage signup() {
        return new SignupPage(world.page);
    }

    private OfficePage office() {
        return new OfficePage(world.page);
    }

    @When("they give their first name as {string} and name their company {string}")
    public void nameThemselves(String firstName, String company) {
        signup().firstName().fill(firstName);
        signup().company().fill(company);
    }

    @When("they give their first name as {string}")
    public void giveFirstName(String firstName) {
        signup().firstName().fill(firstName);
    }

    @When("they choose {word}")
    public void choose(String language) {
        signup().language(language);
    }

    @When("they start")
    public void start() {
        signup().start();
    }

    @Given("{word} has started {string} in {word}")
    public void hasStarted(String firstName, String company, String language) {
        new SetupSteps(world).opensTheApp();
        nameThemselves(firstName, company);
        choose(language);
        start();
        assertThat(office().companyName()).hasText(company);
    }

    @When("they start as {string} at {string} in {word} with hints off")
    public void startWithoutHints(String firstName, String company, String language) {
        nameThemselves(firstName, company);
        choose(language);
        signup().hints().uncheck();
        start();
    }

    @Then("the office says {string}")
    @Then("they are in the office of {string} without being asked again")
    public void officeSays(String company) {
        assertThat(office().companyName()).hasText(company);
        assertThat(signup().firstName()).isHidden();
        assertThat(new SetupPage(world.page).keyField()).isHidden();
    }

    @Then("the boss greets them as {string}")
    public void greets(String firstName) {
        assertThat(office().chat()).containsText("Hi " + firstName + "!");
    }

    @Then("they are asked for just their first name")
    public void askedForFirstName() {
        assertThat(signup().nameError()).hasText("Just your first name, please: one word, like Sam.");
    }

    @Then("they can choose BASIC, Java, Python or Lisp")
    public void canChooseFour() {
        assertThat(signup().languages()).hasCount(4);
        for (String label : List.of("BASIC", "Java", "Python", "Lisp")) {
            assertThat(signup().languageChoice(label)).isVisible();
        }
    }

    @Then("the office shows the chat, the code box and the cheat sheet in three columns")
    public void threeColumns() {
        assertThat(office().chat()).isVisible();
        assertThat(office().codeBox()).isVisible();
        assertThat(office().cheatSheet()).isVisible();
        BoundingBox[] c = office().columns();
        for (int i = 1; i < c.length; i++) {
            assertTrue(c[i].x >= c[i - 1].x + c[i - 1].width, "column " + (i + 1) + " is beside column " + i);
            assertEquals(c[0].y, c[i].y, 1, "the columns start at the same height");
        }
    }

    @Then("the office fits in the window without scrolling")
    public void fits() {
        assertFalse(new Window(world.page).scrolls(), "the office is bigger than the window");
    }

    @Then("the task reads {string}")
    public void taskReads(String text) {
        assertThat(office().task()).containsText(text);
    }

    @Then("the task names no test or code from the stories")
    public void noStoryWords() {
        String task = office().task().innerText();
        for (String word : List.of("Scenario", "Given", "Feature", "Then ", ".feature", "Playwright", "assert")) {
            assertFalse(task.contains(word), "the task says " + word);
        }
    }

    @Then("the cheat sheet shows how to print in {word}")
    public void cheatSheetPrints(String language) {
        String example = switch (language) {
            case "Python" -> "print(\"Hi there\")";
            case "BASIC" -> "PRINT \"Hi there\"";
            case "Java" -> "System.out.println(\"Hi there\");";
            default -> "(princ \"Hi there\")";
        };
        assertThat(office().cheatSheet()).containsText("Printing");
        assertThat(office().cheatSheet()).containsText(example);
        assertThat(office().cheatSheet()).containsText("In " + language);
    }

    @Then("the cheat sheet shows nothing about loops")
    public void noLoops() {
        assertFalse(Pattern.compile("(?i)loop|repeat|\\bfor\\b|while").matcher(office().cheatSheet().innerText()).find(),
                "the cheat sheet talks about loops");
    }

    @When("^they type (.+) in the code box$")
    public void typeCode(String code) {
        office().typeCode(code);
        world.code = code;
    }

    @Then("the word print, the brackets and the words in quotes are each a different colour")
    public void rainbow() {
        Set<String> colours = Set.of(office().colourOf("print"), office().colourOf("("), office().colourOf("\"Hello, world!\""));
        assertEquals(3, colours.size(), "colours: " + colours);
        assertEquals(office().colourOf("("), office().colourOf(")"), "a bracket and its partner share a colour");
    }

    @When("they press Help")
    public void pressHelp() {
        office().pressHelp();
    }

    @Then("the boss asks in the chat what part of the task is tricky")
    public void bossAsks() {
        assertThat(office().chat()).containsText("What part of the task is tricky");
    }

    @Then("the task shows no hint")
    public void noHint() {
        assertThat(office().task()).isVisible();
        assertThat(office().hint()).isHidden();
    }

    @But("the Help button is still there")
    public void helpStillThere() {
        assertThat(office().helpButton()).isVisible();
    }
}
