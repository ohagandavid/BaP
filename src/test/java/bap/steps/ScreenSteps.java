package bap.steps;

import static org.junit.jupiter.api.Assertions.assertFalse;

import bap.pages.Window;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Then;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

/**
 * The screen checks: the screen fits the window, says nothing broken, and is saved as
 * build/screens/<tag>.png (the scenario's @screen-... tag) for a person or Claude to look at.
 */
public class ScreenSteps {
    private static final Pattern BROKEN = Pattern.compile("\\b(undefined|null|NaN)\\b|\\[object ");
    private final World world;
    private String name = "screen";

    public ScreenSteps(World world) {
        this.world = world;
    }

    @Before
    public void nameTheScreen(Scenario scenario) {
        scenario.getSourceTagNames().stream().filter(t -> t.startsWith("@screen-")).findFirst()
                .ifPresent(t -> name = t.substring("@screen-".length()));
    }

    @Then("the screen reads cleanly")
    public void readsCleanly() throws IOException {
        Window window = new Window(world.page);
        Path file = Path.of("build/screens", name + ".png");
        Files.createDirectories(file.getParent());
        Files.write(file, window.screenshot());
        assertFalse(window.scrolls(), "the " + name + " screen is bigger than the window");
        assertFalse(BROKEN.matcher(window.text()).find(), "the " + name + " screen shows something broken: " + window.text());
    }
}
