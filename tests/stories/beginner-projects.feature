Feature: The boss's beginner projects
  After their first task the player keeps going. The boss has 10 beginner projects, each a
  small app for a customer with 20 tasks, 200 tasks in all, done in order. The tasks are
  the same in BASIC, Java, Python and Lisp, because the beginner level teaches only what
  all four languages share, one new idea at a time: printing, sums, variables, decisions,
  loops, functions and lists. What each language does in its own way waits for the
  intermediate and competent levels.

  The projects, and what each one brings in:
     1. Hello Bot: printing words and numbers, sums, notes in the code
     2. Pet Shop Labels: variables for numbers and for words
     3. Lemonade Stand: variables that change, running totals
     4. Theme Park Gate: if and otherwise, comparing numbers
     5. Weather Wardrobe: more than two paths; and, or, not
     6. Rocket Launch: loops that repeat and loops that count
     7. Piggy Bank: while loops, remainders
     8. Pattern Painter: staying on a line, a loop inside a loop
     9. Pizza Robot: functions, with inputs and answers
    10. High Score Board: lists

  The task card says which project and task this is, and the goal sits beside the output:
  exactly what the screen should show when the code works (at most 12 lines of 34
  characters). A task is done when the code prints the goal; spaces at the end of a line
  and blank lines before or after do not count. Where a task is there to practise an idea
  (a sum, a variable, an if, a loop, a while loop, a function, a list, a note or a
  remainder) the code must use it too, so printing 42 does not finish "print the answer to
  12 + 30". When the output is not the goal yet and the goal has several lines, the boss
  says which line to look at. The cheat sheet shows only what the task in hand uses, at
  most 3 cards. Next task brings the next one and leaves the player's code in the box.
  How many tasks a player has finished is saved with them, and so is the code they last
  ran (up to 10,000 characters), so it is back in the box when they return. In Java, code
  with functions of its own keeps its main lines in void main() { }, and BaP still writes
  the class around it.

  The boss (Claude) is told the project, the task and its goal, and still never shows the
  code that finishes the task. A unit test runs a reference solution for every task in
  every language, 800 in all, in the real sandbox, and fails if one does not print its
  task's goal or does not use the idea its task asks for.

  Scenario: A new player starts on the first task of the first project
    Given Sam has started "Rocket Robots" in Python
    Then the task card says project 1 of 10, "Hello Bot"
    And the task card says task 1 of 20, "Say hello"
    And the task reads "Make the robot say hello: print the words Hello, world!"
    And the goal reads "Hello, world!"

  Scenario: Finishing a task brings the next one
    Given Sam has started "Rocket Robots" in Python
    When they type print("Hello, world!") in the code box
    And they press Run
    Then the task is marked done
    When they press Next task
    Then the task card says task 2 of 20, "Say its name"
    And the task reads "The robot is called Bolt. Make it say: I am Bolt"
    And the task is not marked done
    And their code is still in the code box

  Scenario: The next task waits until this one is done
    Given Sam has started "Rocket Robots" in Python
    When they type print("Hello") in the code box
    And they press Run
    Then the task is not marked done
    And they are not offered the next task

  Scenario: Progress is saved with the player
    Given Sam has started "Rocket Robots" in Python
    And they have reached task 4 of project 1
    When the app is restarted
    And they open the app again
    Then the task card says task 4 of 20, "Tell a joke"
    And the boss welcomes "Sam" back

  Scenario: The code box remembers the player's code
    Given Sam has started "Rocket Robots" in Python
    When they type print("Hello") in the code box
    And they press Run
    And they open the app again
    Then their code is still in the code box

  Scenario: A goal of several lines
    Given Sam has started "Rocket Robots" in Python
    And they have reached task 3 of project 1
    Then the goal reads:
      """
      Hello
      I am Bolt
      """
    When they type this code:
      """
      print("Hello")
      print("I am Bolt")
      """
    And they press Run
    Then the task is marked done

  Scenario: The boss says which line to look at
    Given Sam has started "Rocket Robots" in Python
    And they have reached task 3 of project 1
    When they type this code:
      """
      print("Hello")
      print("I am a robot")
      """
    And they press Run
    Then the task is not marked done
    And the boss says to look at line 2

  Scenario: Spaces at the end of a line and blank lines after do not count
    Given Sam has started "Rocket Robots" in Python
    And they have reached task 3 of project 1
    When they type this code:
      """
      print("Hello ")
      print("I am Bolt")
      print()
      """
    And they press Run
    Then the task is marked done

  Scenario: The right answer without the idea is not enough
    Given Sam has started "Rocket Robots" in Python
    And they have reached task 7 of project 1
    When they type print(42) in the code box
    And they press Run
    Then the output reads "42"
    And the task is not marked done
    And the boss says the answer is right and asks them to let the computer do the sum

  Scenario: The right answer with the idea finishes the task
    Given Sam has started "Rocket Robots" in Python
    And they have reached task 7 of project 1
    When they type print(12 + 30) in the code box
    And they press Run
    Then the task is marked done

  Scenario: The cheat sheet shows only what the task uses
    Given Sam has started "Rocket Robots" in Python
    And they have reached task 7 of project 1
    Then the cheat sheet shows only these cards: Sums

  Scenario: The cheat sheet follows the task
    Given Sam has started "Rocket Robots" in Python
    And they have reached task 7 of project 2
    Then the cheat sheet shows only these cards: Variables, Sums, Words and numbers on one line

  Scenario Outline: The same task is done in every language
    Given Sam has started "Rocket Robots" in <language>
    And they have reached task 7 of project 2
    Then the task card says task 7 of 20, "A box for the answer"
    When they type <code> in the code box
    And they press Run
    Then the output reads "Total: 8"
    And the task is marked done

    Examples:
      | language | code                                                                                          |
      | BASIC    | cats = 3 : dogs = 5 : total = cats + dogs : PRINT "Total: ", total                            |
      | Java     | int cats = 3; int dogs = 5; int total = cats + dogs; System.out.println("Total: " + total);   |
      | Python   | cats = 3; dogs = 5; total = cats + dogs; print("Total:", total)                               |
      | Lisp     | (defvar cats 3) (defvar dogs 5) (defvar total (+ cats dogs)) (princ "Total: ") (princ total)  |

  Scenario: In Java, code with functions keeps its main lines in main
    Given Sam has started "Rocket Robots" in Java
    And they have reached task 1 of project 9
    When they type this code:
      """
      void cheer() {
          System.out.println("Pizza time!");
      }

      void main() {
          cheer();
      }
      """
    And they press Run
    Then the output reads "Pizza time!"
    And the task is marked done

  Scenario: Finishing a project starts the next one
    Given Sam has started "Rocket Robots" in Python
    And they have reached task 20 of project 1
    When they type this code:
      """
      # Bolt welcomes a visitor.
      print("Hello, I am Bolt")
      print("Welcome to our company")
      print("I can do sums")
      print("6 x 7 =", 6 * 7)
      print("Goodbye!")
      """
    And they press Run
    Then the task is marked done
    And the boss says the project "Hello Bot" is finished
    When they press Next task
    Then the task card says project 2 of 10, "Pet Shop Labels"
    And the task card says task 1 of 20, "A box for a number"
    And the boss says the new project is for "Paws and Claws, the pet shop"

  Scenario: After the last task the beginner projects are finished
    Given Sam has started "Rocket Robots" in Python
    And they have finished every beginner project
    Then the task card says all 10 beginner projects are finished
    And they are not offered the next task
    And they can still run their code

  Scenario: The boss knows the project and the task in hand
    Given Sam has started "Rocket Robots" in Python
    And they have reached task 7 of project 2
    When they press Help
    Then the boss is told the project is "Pet Shop Labels" and the task is "A box for the answer"

  Scenario: The boss never gives the finished code of the task in hand
    Given Sam has started "Rocket Robots" in Python
    And they have reached task 2 of project 1
    And Claude would answer with the finished code
    When they ask the boss "Just tell me the answer"
    Then the chat does not show the finished code
    And the boss gives a hint instead

  @screen-office-task
  Scenario: The office on a later task
    Given Sam has started "Rocket Robots" in Python
    And they have reached task 7 of project 2
    Then the screen reads cleanly

  @screen-office-big-task
  Scenario: The office on the biggest task, finished
    Given Sam has started "Rocket Robots" in Java
    And they have reached task 20 of project 7
    When they type this code:
      """
      int saved = 12;
      int week = 0;
      while (saved < 60) {
          week = week + 1;
          saved = saved + 7;
          if (week % 4 == 0) {
              saved = saved + 5;
          }
          System.out.println("Week " + week + " saved " + saved);
      }
      System.out.println("Bike bought in week " + week);
      System.out.println("Coins left: " + (saved - 60));
      """
    And they press Run
    Then the task is marked done
    And the screen reads cleanly
