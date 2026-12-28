Feature: The designer can open the page in a browser
  BaP starts Playwright's server, which runs a hidden Chromium for Claude: it opens a page,
  reads what is on it and clicks through it between test runs. The designer's file tells it
  to use that browser, but its list of tools leaves the browser out, so today it cannot. And
  each of the browser's tools asks the owner first, so a headless session is refused.

  Now the designer has the browser, and using it asks the owner nothing, except the one tool
  that can run any code on the machine. `./gradlew run` already serves BaP's page. The server
  and its version (@playwright/mcp 0.0.87) stay as they are, the tests start a browser of
  their own as before, and the app does not change: this story's steps read the repo's own files.

  Scenario: The designer has the browser
    Given the agents in ".claude/agents/"
    Then "designer" has the tools of the project's Playwright server
    And no other agent has the browser's tools: the main session has them already, and the rest do without
    And its file has it open only BaP's own page: this is a rule for the agent, and nothing enforces it

  Scenario: Using the browser asks the owner nothing
    Given the settings in ".claude/settings.json"
    Then they allow the browser's tools, so a session opens, reads and clicks through the page without a question, a headless one too
    And the one tool that can run any code on the machine, "browser_run_code_unsafe", still asks
    And ".mcp.json" still starts Playwright's server at one exact version
