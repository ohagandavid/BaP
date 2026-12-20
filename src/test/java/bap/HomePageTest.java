package bap;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import bap.pages.SignupPage;
import bap.pages.Window;
import bap.store.KeyStore;
import bap.support.BasePlaywrightTest;
import bap.support.TestApp;
import org.junit.jupiter.api.Test;

/** A plain JUnit 5 browser test, for checks that read better as code than as a story. */
class HomePageTest extends BasePlaywrightTest {
    @Test
    void theHomePageIsNamedAfterTheAppAndOffersPythonWithHintsAtFirst() throws Exception {
        // With its key, the app opens on the sign-up (the stories check the screen before it).
        KeyStore keys = new KeyStore(TestApp.data());
        if (!keys.has()) keys.save("sk-ant-api03-not-a-real-key-for-tests");
        new Window(page).open(baseUrl());
        assertThat(page).hasTitle("Build a Programmer");
        SignupPage signup = new SignupPage(page);
        assertThat(signup.languageChoice("Python")).isChecked();
        assertThat(signup.hints()).isChecked();
    }
}
