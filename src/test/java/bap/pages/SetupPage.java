package bap.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/** The set-up screen, where a grown-up gives BaP its Claude API key once. */
public final class SetupPage {
    private final Page page;

    public SetupPage(Page page) {
        this.page = page;
    }

    public Locator heading() {
        return page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Set up Build a Programmer"));
    }

    public Locator keyField() {
        return page.getByLabel("Claude API key");
    }

    public Locator error() {
        return page.getByTestId("key-error");
    }

    public void giveKey(String key) {
        keyField().fill(key);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Save key")).click();
    }
}
