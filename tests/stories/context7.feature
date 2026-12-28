Feature: The agents that write against a library can look it up
  BaP already starts Context7, a documentation server: an agent finds a library, then asks
  its documentation a question. But only the main session can use it. The agents that write
  against Playwright for Java and Cucumber-JVM are shut out, a headless session is refused,
  and the way CLAUDE.md gives to switch it off does not work in one.

  Now the four agents that write against a library can use it, a lookup asks the owner
  nothing, and CLAUDE.md says truly what a lookup sends, how to switch it off, and what a
  session without it does. The server is Context7's own, which the owner signs in to (the
  context7-sign-in story), and the app does not change: this story's steps read the repo's own files.

  Scenario: The agents that write against a library can use Context7
    Given the agents in ".claude/agents/"
    Then "planner", "unit-tester", "implementer" and "designer" have Context7's tools, from the project's own server or from the owner's Context7 connector
    And each one's file says when to look something up
    And no other agent has them

  Scenario: A lookup asks the owner nothing
    Given the settings in ".claude/settings.json"
    Then they allow Context7's tools, so a session runs a lookup without a question, a headless one too
    And a headless swarm worker is handed Context7's tools by name, because the settings' allow rules do not count in its fresh worktree
    And ".mcp.json" names Context7's own server, "https://mcp.context7.com/mcp/oauth", with no key in it, and starts no copy on the machine

  Scenario: CLAUDE.md says what a lookup sends
    Given the repo's "CLAUDE.md"
    Then it says a lookup sends Context7's service the library's name and the question, word for word
    And it has the agent keep the question general: none of BaP's code, no key or password, and nobody's name goes in it
    And it no longer says that nothing of the project's code is sent: this is a rule for the agent, and nothing enforces it

  Scenario: CLAUDE.md says how to be without it
    Given the repo's "CLAUDE.md"
    Then it says to switch Context7 off by moving it from the settings' enabled servers to their disabled servers, and no longer that taking it out of the enabled servers is enough
    And it says a cloud session that does not start the project's servers has Context7 only through the Context7 connector, which the owner connects once on claude.ai
    And it has a session without Context7 read the library as it is installed in the project, or say that it is guessing
