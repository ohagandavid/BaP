package bap.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/** The sign-up screen: the character's first name, the company, the language and hints. */
public final class SignupPage {
    private final Page page;

    public SignupPage(Page page) {
        this.page = page;
    }

    public Locator firstName() {
        return page.getByLabel("Your first name");
    }

    public Locator company() {
        return page.getByLabel("Your company's name");
    }

    public Locator nameError() {
        return page.getByTestId("name-error");
    }

    /** The language choices, in the order they are offered. */
    public Locator languages() {
        return page.getByRole(AriaRole.GROUP, new Page.GetByRoleOptions().setName("Language")).getByRole(AriaRole.RADIO);
    }

    public Locator languageChoice(String label) {
        return page.getByRole(AriaRole.RADIO, new Page.GetByRoleOptions().setName(label).setExact(true));
    }

    public void language(String label) {
        languageChoice(label).check();
    }

    public Locator hints() {
        return page.getByLabel("Give me hints");
    }

    public void start() {
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Start my company")).click();
    }
}
