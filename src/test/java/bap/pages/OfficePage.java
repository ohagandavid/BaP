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

    public Locator output() {
        return page.getByTestId("output");
    }

    public Locator problem() {
        return page.getByTestId("problem");
    }

    public Locator taskDone() {
        return page.getByTestId("task-done");
    }

    /** Presses Run and waits until the run has finished and the button is back. */
    public void pressRun() {
        Locator run = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Run"));
        int said = chat().getByRole(AriaRole.LISTITEM).count();
        run.click();
        // Every press of Run ends with the boss saying something; that line marks the run's end.
        // A run may take the sandbox's 5 seconds plus a container's start, past the usual 5 s wait.
        com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat(chat().getByRole(AriaRole.LISTITEM))
                .hasCount(said + 1, new com.microsoft.playwright.assertions.LocatorAssertions.HasCountOptions().setTimeout(20_000));
    }

    /** The player's own messages in the chat. */
    public Locator myMessages() {
        return chat().getByRole(AriaRole.LISTITEM).filter(new Locator.FilterOptions().setHasText("You: "));
    }

    /** The boss's messages in the chat. */
    public Locator bossMessages() {
        return chat().getByRole(AriaRole.LISTITEM).filter(new Locator.FilterOptions().setHasText("Boss: "));
    }

    /** Types to the boss, sends it, and waits for the boss's answer. */
    public void askBoss(String message) {
        int said = chat().getByRole(AriaRole.LISTITEM).count();
        page.getByLabel("Ask the boss").fill(message);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Send")).click();
        // The player's message shows at once and the boss's answer after it: two new lines.
        com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat(chat().getByRole(AriaRole.LISTITEM)).hasCount(said + 2);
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
