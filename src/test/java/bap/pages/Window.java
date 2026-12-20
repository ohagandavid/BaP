package bap.pages;

import com.microsoft.playwright.Page;

/** What the whole window shows, whichever screen is on it. */
public final class Window {
    private final Page page;

    public Window(Page page) {
        this.page = page;
    }

    public Window open(String baseUrl) {
        page.navigate(baseUrl);
        // The page asks the server which screen to show; it is drawn once the body names it.
        page.waitForFunction("() => document.body.dataset.screen");
        return this;
    }

    /** Whether the page is taller or wider than the window, so that it would scroll. */
    public boolean scrolls() {
        return (Boolean) page.evaluate("() => { const d = document.scrollingElement;"
                + " return d.scrollHeight > innerHeight || d.scrollWidth > innerWidth; }");
    }

    /** Every word the page shows the user. */
    public String text() {
        return page.locator("body").innerText();
    }

    /** Everything the browser holds of the page: its markup, hidden parts and typed values included. */
    public String everything() {
        return page.content() + page.evaluate("() => [...document.querySelectorAll('input')].map(i => i.value).join(' ')");
    }

    /** What the server answers this browser at the address, cookies and all. */
    public String fetch(String url) {
        return page.request().get(url).text();
    }

    public byte[] screenshot() {
        return page.screenshot();
    }
}
