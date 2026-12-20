Feature: The player runs their code and finishes their first task
  The player presses Run and the server runs their code in a throwaway sandbox: no network,
  no files of the server's, at most 5 seconds and 128 MB, gone afterwards. What the code
  printed shows under the code box, in the middle column, so the office still fits the
  window. When the code prints exactly what the task asks for, the task is done and the
  boss says well done; when it goes wrong, the player sees the error in a sentence a child
  can follow, and the boss offers help without giving the answer. This story runs Python;
  BASIC, Java and Lisp follow in the next story, and until then the boss says so.

  Scenario: The player's code runs and they see what it printed
    Given Sam has started "Rocket Robots" in Python
    When they type print("Hi") in the code box
    And they press Run
    Then the output reads "Hi"

  Scenario: Printing what the task asks for finishes the task
    Given Sam has started "Rocket Robots" in Python
    When they type print("Hello, world!") in the code box
    And they press Run
    Then the task is marked done
    And the boss says well done to "Sam"

  Scenario: Printing something else does not finish the task
    Given Sam has started "Rocket Robots" in Python
    When they type print("Hello world") in the code box
    And they press Run
    Then the output reads "Hello world"
    And the task is not marked done
    And the boss says it is close and to check the output against the task

  Scenario: A mistake in the code is explained in plain words
    Given Sam has started "Rocket Robots" in Python
    When they type print("Hello, world!" in the code box
    And they press Run
    Then the output says there is a bracket that is never closed
    And the task is not marked done

  Scenario: Code that never stops is stopped after 5 seconds
    Given Sam has started "Rocket Robots" in Python
    When they type while True: pass in the code box
    And they press Run
    Then the output says the code was stopped because it ran for more than 5 seconds

  Scenario: The player's code cannot reach the internet
    Given Sam has started "Rocket Robots" in Python
    When their code tries to open a web page
    And they press Run
    Then the output says the code could not reach the internet

  Scenario: Empty code is not run
    Given Sam has started "Rocket Robots" in Python
    When they press Run
    Then the boss asks them to type some code first

  Scenario: Languages not yet ready say so
    Given Sam has started "Rocket Robots" in BASIC
    When they type PRINT "Hello, world!" in the code box
    And they press Run
    Then the boss says BASIC is coming soon

  Scenario: A finished task stays finished
    Given Sam has started "Rocket Robots" in Python
    And they have finished the first task
    When they open the app again
    Then the task is marked done

  @screen-office-output
  Scenario: The office with output
    Given Sam has started "Rocket Robots" in Python
    When they type print("Hello, world!") in the code box
    And they press Run
    Then the screen reads cleanly
