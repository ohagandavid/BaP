Feature: The boss is Claude
  The boss now talks for real: Claude answers the player in the chat, using the Claude API
  key given at set-up. The player can type to the boss at any time, and Help sends the boss
  the task, the player's code and what went wrong, so the boss can see where they are stuck.
  The boss is told who it is talking to (a child learning to program), welcomes their ideas,
  explains and asks questions, and never writes the finished code for the task: if an
  answer would give it away, BaP shows a hint instead. Answers are short, a few sentences,
  so they fit the chat. The boss remembers the last 20 messages of the conversation. When
  Claude cannot be reached, the boss says so kindly and the rest of the office keeps working.
  The set-up checks the key with Claude before keeping it.

  Scenario: The player asks the boss a question
    Given Sam has started "Rocket Robots" in Python
    When they ask the boss "What does print do?"
    Then the boss answers in the chat
    And the chat shows their question as theirs

  Scenario: Help shows the boss the task and the player's code
    Given Sam has started "Rocket Robots" in Python
    When they type print(Hello, world!) in the code box
    And they press Run
    And they press Help
    Then the boss is asked about the task, their code and the error
    And the boss answers in the chat

  Scenario: The boss never gives the finished code
    Given Sam has started "Rocket Robots" in Python
    And Claude would answer with the finished code
    When they ask the boss "Just tell me the answer"
    Then the chat does not show the finished code
    And the boss gives a hint instead

  Scenario: The boss remembers the conversation
    Given Sam has started "Rocket Robots" in Python
    When they ask the boss "My robot is called Zed"
    And they ask the boss "What is my robot called?"
    Then the boss was sent their earlier message too

  Scenario: The boss keeps the conversation to 20 messages
    Given Sam has started "Rocket Robots" in Python
    When they ask the boss 12 questions
    Then the boss was sent no more than the last 20 messages

  Scenario: When Claude cannot be reached the office keeps working
    Given Sam has started "Rocket Robots" in Python
    And Claude cannot be reached
    When they ask the boss "Are you there?"
    Then the boss says they are away for a moment
    And they can still run their code

  Scenario: A key Claude does not accept is refused at set-up
    Given the app has no Claude API key yet
    When they give a Claude API key that Claude does not accept
    Then they are told Claude did not accept the key
    And they are still asked for a Claude API key

  @screen-office-chat
  Scenario: The office with a conversation
    Given Sam has started "Rocket Robots" in Python
    When they ask the boss "What does print do?"
    Then the screen reads cleanly
