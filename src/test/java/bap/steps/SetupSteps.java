package bap.steps;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;

import bap.pages.SetupPage;
import bap.pages.SignupPage;
import bap.pages.Window;
import bap.store.KeyStore;
import bap.support.TestApp;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.io.IOException;
import java.nio.file.Files;

/** The steps of the Claude API key set-up in tests/stories/new-player.feature. */
public class SetupSteps {
    /** A key of the right form; no real key is ever in the tests. */
    static final String A_KEY = "sk-ant-api03-not-a-real-key-for-tests";
    private final World world;

    public SetupSteps(World world) {
        this.world = world;
    }

    private SetupPage setup() {
        return new SetupPage(world.page);
    }

    @Given("the app has no Claude API key yet")
    public void noKeyYet() throws IOException {
        Files.deleteIfExists(TestApp.data().resolve(KeyStore.FILE));
    }

    @Given("a new player opens the app")
    @When("they open the app again")
    public void opensTheApp() {
        new Window(world.page).open(TestApp.url());
    }

    @When("they give {string} as the Claude API key")
    public void giveKey(String key) {
        opensTheApp();
        setup().giveKey(key);
    }

    @When("they give a Claude API key")
    public void giveAKey() {
        world.givenKey = "sk-ant-api03-another-test-key-" + System.nanoTime();
        giveKey(world.givenKey);
        assertThat(new SignupPage(world.page).firstName()).isVisible();
    }

    @When("the app is restarted")
    public void restart() {
        TestApp.restart();
    }

    @Then("they are asked for a Claude API key before their name or company")
    public void askedForKey() {
        assertThat(setup().heading()).isVisible();
        assertThat(setup().keyField()).isVisible();
        assertThat(new SignupPage(world.page).firstName()).isHidden();
        assertThat(new SignupPage(world.page).company()).isHidden();
    }

    @Then("they are told that does not look like a Claude API key")
    public void toldNotAKey() {
        assertThat(setup().error()).hasText("That does not look like a Claude API key. A Claude API key starts with sk-ant-.");
        assertThat(new SignupPage(world.page).firstName()).isHidden();
    }

    @Then("they are not asked for a Claude API key")
    public void notAskedForKey() {
        assertThat(new SignupPage(world.page).firstName()).isVisible();
        assertThat(setup().keyField()).isHidden();
    }

    @Then("the page never shows the key")
    public void neverShowsKey() {
        assertFalse(new Window(world.page).everything().contains(world.givenKey), "the page holds the key");
        String state = new Window(world.page).fetch(TestApp.url() + "api/state");
        assertFalse(state.contains(world.givenKey), "the server sent the key back");
    }
}
