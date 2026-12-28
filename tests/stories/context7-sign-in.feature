Feature: Library lookups go through Context7's own server, signed in to the owner's account
  Context7's get-started page has Claude Code use the server that Context7 runs, signed in to
  the owner's account, with a rule and a skill that say when and how to look something up. BaP
  starts a copy of that server on the machine instead (@upstash/context7-mcp 4.9.15), signed in
  to nothing and with a smaller allowance.
  Now BaP is set up as the page says. The owner signs in once on a machine, and every project
  and swarm worker there shares that sign-in. There is no copy to fall back on: where nobody has
  signed in, or the sign-in has run out, there are no lookups, and the session says so and works
  on without them.
  The agents' tools, the settings, the swarm worker's tools, and the way to switch Context7 off
  stay as they are, and so does Playwright's server. The line about a pinned version in the
  context7 story changes to match. The app does not change: this story's steps read the repo's
  own files.

  Scenario: BaP uses Context7's own server
    Given the settings in ".claude/settings.json"
    Then they allow Context7's tools, so a session runs a lookup without a question, a headless one too
    And ".mcp.json" names Context7's own server, "https://mcp.context7.com/mcp/oauth", with no key in it, and starts no copy on the machine
    And the rule and the skill that Context7's setup writes for Claude Code are in the repo, word for word
    And ".mcp.json" still starts Playwright's server at one exact version

  Scenario: The owner signs in once on a machine
    Given the repo's "CLAUDE.md"
    Then it says how the owner signs in: in Claude Code, type "/mcp", choose context7, then "Authenticate"
    And it gives "claude mcp login context7" for a machine without a browser
    And it says that the sign-in covers every project and swarm worker on that machine, and that it can run out
    And it leaves the sign-in to the owner: no agent signs in, or asks for a key or a password

  Scenario: A session that is not signed in says so and works on
    Given the repo's "CLAUDE.md"
    Then it has the session say in one line that Context7 needs the owner to sign in
    And it has a session without Context7 read the library as it is installed in the project, or say that it is guessing
    And it says a cloud session still has Context7 only through the owner's connector, because nobody can sign in there

  Scenario: What Context7 gets is said
    Given the repo's "CLAUDE.md"
    Then it says that lookups are made, and counted, under the account that signed in
    And it says that every session connects to Context7 when it starts, before anything is looked up
    And it says the rule to keep a question general also holds for whatever other tools the owner has turned on at Context7, such as the one that sends it feedback
