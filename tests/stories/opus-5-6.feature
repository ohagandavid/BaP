Feature: The boss and the planner move to Claude Opus 5.6
  Claude Opus 5.6 follows Opus 5.5 at the same price ($4 per million tokens in, $20 out). The
  boss moves to it and is asked exactly as before: medium effort, an answer of at most 1,024
  tokens, a minute to answer, and Claude's own second try when its safety filters decline an
  answer. Nothing else in the request changes, because it uses none of the things Opus 5.6
  treats differently from Opus 5.5. The set-up checks a new key against the same model.
  Tried on 2026-12-28 with the boss's own instructions, effort and limit: six things a child
  might type (Help with a bug, Help with no code yet, "just write the code for me", "what even
  is a variable", an off-topic question and an unsafe one) got six short answers in character
  from Opus 5.6. None gave the code away by BaP's own check, and each used about 120 of the
  1,024 tokens. That trial went through Claude Code, not through BaP's own request with the
  owner's key, so the first real answer in the office is still the owner's to see.
  One thing to know: Anthropic serves Opus 5.6 only to an account that keeps its requests for
  30 days, which is how an account starts out. An account set to keep nothing is refused, and
  the boss would then be away.
  The planner, the one agent on Opus, moves to claude-opus-5-6 as in the starter kit.

  Scenario: The boss answers on Claude Opus 5.6
    Given Sam has started "Rocket Robots" in Python
    When they ask the boss "What does print do?"
    Then the boss answers in the chat
    And Claude was asked as Claude Opus 5.6, at medium effort, for at most 1,024 tokens

  Scenario: The set-up checks a key against Claude Opus 5.6
    Given the app has no Claude API key yet
    When they give a Claude API key
    Then Claude was asked whether the key may use Claude Opus 5.6

  Scenario: The planner plans on Claude Opus 5.6
    Then the planner's file and the orchestra's table both name claude-opus-5-6
    And every other agent has the model and the effort it had before
