package bap.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.BoundingBox;

/** The player's office: the chat with the boss, the task and code box, and the cheat sheet. */
public final class OfficePage {
    private final Page page;

    public OfficePage(Page page) {
        this.page = page;
    }

    public Locator companyName() {
        return page.getByTestId("company-name");
    }

    public Locator chat() {
        return page.getByRole(AriaRole.LOG, new Page.GetByRoleOptions().setName("Chat with the boss"));
    }

    public Locator task() {
        return page.getByRole(AriaRole.REGION, new Page.GetByRoleOptions().setName("Your task"));
    }

    public Locator hint() {
        return page.getByTestId("hint");
    }

    public Locator cheatSheet() {
        return page.getByRole(AriaRole.REGION, new Page.GetByRoleOptions().setName("Cheat sheet"));
    }

    public Locator codeBox() {
        return page.getByLabel("Your code");
    }

    public Locator helpButton() {
        return page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Help"));
    }

    public void pressHelp() {
        helpButton().click();
    }

    public void typeCode(String code) {
        codeBox().pressSequentially(code);
    }

    /** The colour a piece of typed code is shown in, as the browser computes it. */
    public String colourOf(String piece) {
        return page.getByTestId("code-colours").getByText(piece, new Locator.GetByTextOptions().setExact(true))
                .evaluate("e => getComputedStyle(e).color").toString();
    }

    /** Where the chat, code and cheat sheet columns sit, left to right as the page shows them. */
    public BoundingBox[] columns() {
        return new BoundingBox[] {
            page.getByTestId("chat-column").boundingBox(),
            page.getByTestId("code-column").boundingBox(),
            page.getByTestId("cheat-column").boundingBox()
        };
    }
}
