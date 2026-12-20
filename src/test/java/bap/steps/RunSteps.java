package bap.steps;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import bap.pages.OfficePage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

/** The steps of tests/stories/run-code.feature: pressing Run, the output, and the task done. */
public class RunSteps {
    private final World world;

    public RunSteps(World world) {
        this.world = world;
    }

    private OfficePage office() {
        return new OfficePage(world.page);
    }

    @When("they press Run")
    public void pressRun() {
        office().pressRun();
    }

    @When("their code tries to open a web page")
    public void openAWebPage() {
        office().typeCode("import urllib.request; urllib.request.urlopen(\"http://example.com\")");
    }

    @Given("they have finished the first task")
    public void finishFirstTask() {
        office().typeCode("print(\"Hello, world!\")");
        pressRun();
        taskDone();
    }

    @Then("the output reads {string}")
    public void outputReads(String text) {
        assertThat(office().output()).hasText(text + "\n");
    }

    @Then("the task is marked done")
    public void taskDone() {
        assertThat(office().taskDone()).isVisible();
    }

    @Then("the task is not marked done")
    public void taskNotDone() {
        assertThat(office().taskDone()).isHidden();
    }

    @Then("the boss says well done to {string}")
    public void wellDone(String firstName) {
        assertThat(office().chat()).containsText("Well done, " + firstName + "!");
    }

    @Then("the boss says it is close and to check the output against the task")
    public void close() {
        assertThat(office().chat()).containsText("So close");
        assertThat(office().chat()).containsText("Check your output against the task");
    }

    @Then("the output says there is a bracket that is never closed")
    public void bracketNeverClosed() {
        assertThat(office().problem()).hasText("There is a bracket that is never closed. Every ( needs a ) to match it.");
    }

    @Then("the output says the code was stopped because it ran for more than {int} seconds")
    public void stopped(int seconds) {
        assertThat(office().problem()).containsText("stopped because it ran for more than " + seconds + " seconds");
    }

    @Then("the output says the code could not reach the internet")
    public void noInternet() {
        assertThat(office().problem()).containsText("could not reach the internet");
    }

    @Then("the boss asks them to type some code first")
    public void typeFirst() {
        assertThat(office().chat()).containsText("Type some code in the code box first");
    }


    @Then("the output says there is a quote mark that is never closed")
    public void quoteNeverClosed() {
        assertThat(office().problem()).hasText("There is a quote mark that is never closed. Words need a quote mark at each end.");
    }

    @Then("the output says a line is missing its semicolon")
    public void missingSemicolon() {
        assertThat(office().problem()).containsText("A line is missing its semicolon");
    }

    @Then("the output says {word} does not know the word {word}")
    public void unknownWord(String language, String word) {
        assertThat(office().problem()).hasText(language + " does not know the word " + word + ". Check its spelling.");
    }
}
