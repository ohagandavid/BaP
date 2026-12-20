Feature: A new player starts their company and gets their first task
  Build a Programmer teaches children to program by giving them small, fun programming
  jobs at their own pretend software company, with the boss (Claude) there to guide them.
  BaP runs on a home network. Before anything else, whoever sets it up gives it a Claude
  API key; the server keeps the key, so every player and every saved game uses it without
  asking again, and the page never shows it back. Then a new player names their character (first name
  only) and their company, picks a language (BASIC, Java, Python or Lisp) and whether they
  want hints, then lands in their office. The office fits on one screen without scrolling,
  in three columns: the chat with the boss on the left, the code box in the middle with
  rainbow code colouring, and the cheat sheet on the right showing only what today's task
  uses. Their first task is written in plain English. The boss's words in this story are
  set lines; talking with Claude for real, running the child's code and the break-time
  games come in later stories.

  Scenario: The app asks for a Claude API key before anything else
    Given the app has no Claude API key yet
    When a new player opens the app
    Then they are asked for a Claude API key before their name or company

  Scenario: A key that is not a Claude API key is refused
    Given the app has no Claude API key yet
    When they give "hello" as the Claude API key
    Then they are told that does not look like a Claude API key

  Scenario: The key is kept for every player and saved game
    Given the app has no Claude API key yet
    When they give a Claude API key
    And the app is restarted
    And a new player opens the app
    Then they are not asked for a Claude API key
    And the page never shows the key

  Scenario: A new player names their character and their company
    Given a new player opens the app
    When they give their first name as "Sam" and name their company "Rocket Robots"
    And they choose Python
    And they start
    Then the office says "Rocket Robots"
    And the boss greets them as "Sam"

  Scenario: Only a first name is asked for
    Given a new player opens the app
    When they give their first name as "Sam Lee"
    Then they are asked for just their first name

  Scenario: The player picks one of four languages
    Given a new player opens the app
    Then they can choose BASIC, Java, Python or Lisp

  Scenario: The office has the chat, the code box and the cheat sheet side by side
    Given Sam has started "Rocket Robots" in Python
    Then the office shows the chat, the code box and the cheat sheet in three columns
    And the office fits in the window without scrolling

  Scenario: The first task is a plain English job
    Given Sam has started "Rocket Robots" in Python
    Then the task reads "Make the robot say hello: print the words Hello, world!"
    And the task names no test or code from the stories

  Scenario: The cheat sheet shows only what the task needs
    Given Sam has started "Rocket Robots" in Python
    Then the cheat sheet shows how to print in Python
    And the cheat sheet shows nothing about loops

  Scenario: The cheat sheet follows the chosen language
    Given Sam has started "Rocket Robots" in BASIC
    Then the cheat sheet shows how to print in BASIC

  Scenario: Code in the code box is in rainbow colours
    Given Sam has started "Rocket Robots" in Python
    When they type print("Hello, world!") in the code box
    Then the word print, the brackets and the words in quotes are each a different colour

  Scenario: The help button brings the boss
    Given Sam has started "Rocket Robots" in Python
    When they press Help
    Then the boss asks in the chat what part of the task is tricky

  Scenario: Hints can be turned off
    Given a new player opens the app
    When they start as "Sam" at "Rocket Robots" in Python with hints off
    Then the task shows no hint
    But the Help button is still there

  Scenario: A returning player comes back to their office
    Given Sam has started "Rocket Robots" in Python
    When they open the app again
    Then they are in the office of "Rocket Robots" without being asked again

  @screen-api-key
  Scenario: The API key screen
    Given the app has no Claude API key yet
    When a new player opens the app
    Then the screen reads cleanly

  @screen-new-player
  Scenario: The sign-up screen
    Given a new player opens the app
    Then the screen reads cleanly

  @screen-office
  Scenario: The office screen
    Given Sam has started "Rocket Robots" in Python
    Then the screen reads cleanly
