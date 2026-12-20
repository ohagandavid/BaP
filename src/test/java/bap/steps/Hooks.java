package bap.steps;

import bap.store.KeyStore;
import bap.support.Browsers;
import bap.boss.FakeClaude;
import bap.support.TestApp;
import bap.support.Traces;
import java.io.IOException;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

/** Each scenario: a fresh, traced browser context; the trace is kept only if the scenario fails. */
public class Hooks {
    private final World world;

    public Hooks(World world) {
        this.world = world;
    }

    /** Every scenario starts on an app that has its key, unless it says the app has none yet. */
    @Before(order = 0)
    public void giveTheAppAKey() throws IOException {
        FakeClaude.get().reset();
        KeyStore keys = new KeyStore(TestApp.data());
        if (!keys.has()) keys.save(SetupSteps.A_KEY);
    }

    @Before(order = 1)
    public void openBrowser(Scenario scenario) {
        world.context = Browsers.chromium().newContext();
        Traces.start(world.context, scenario.getName());
        world.page = world.context.newPage();
    }

    @After
    public void closeBrowser(Scenario scenario) {
        try {
            Traces.finish(world.context, scenario.getName(), scenario.isFailed());
        } finally {
            world.context.close();
        }
    }
}
