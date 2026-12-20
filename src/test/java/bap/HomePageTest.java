package bap;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import bap.pages.CounterPage;
import bap.support.BasePlaywrightTest;
import org.junit.jupiter.api.Test;

/** A plain JUnit 5 browser test, for checks that read better as code than as a story. */
class HomePageTest extends BasePlaywrightTest {
    @Test
    void theHomePageIsNamedAfterTheApp() {
        CounterPage counter = new CounterPage(page).open(baseUrl());
        assertThat(page).hasTitle("BaP");
        assertThat(counter.heading()).hasText("BaP");
        assertThat(counter.total()).hasText("Not counted yet.");
    }
}
