Feature: BASIC, Java and Lisp run too
  Every language the sign-up offers now runs, in the same kind of throwaway sandbox as
  Python: no network, a read-only disk, at most 5 seconds, gone afterwards. BASIC is
  Yabasic, so line numbers are not needed. In Java the player writes just the lines that
  go inside main, and BaP wraps them in a class for them, so the first tasks are about
  printing, not about class and method words; a whole program with its own class runs as
  it is. Java may use 256 MB, the others 128 MB. In Lisp the cheat sheet teaches princ,
  which prints the words without their quote marks. Mistakes are explained in plain words
  in every language.

  Scenario Outline: Hello, world! finishes the first task in every language
    Given Sam has started "Rocket Robots" in <language>
    When they type <code> in the code box
    And they press Run
    Then the output reads "Hello, world!"
    And the task is marked done

    Examples:
      | language | code                                  |
      | BASIC    | PRINT "Hello, world!"                 |
      | Java     | System.out.println("Hello, world!");  |
      | Lisp     | (princ "Hello, world!")               |

  Scenario: A whole Java program with its own class runs as it is
    Given Sam has started "Rocket Robots" in Java
    When they type public class Hello { public static void main(String[] args) { System.out.println("Hi"); } } in the code box
    And they press Run
    Then the output reads "Hi"

  Scenario Outline: A quote mark never closed is explained in every language
    Given Sam has started "Rocket Robots" in <language>
    When they type <code> in the code box
    And they press Run
    Then the output says there is a quote mark that is never closed
    And the task is not marked done

    Examples:
      | language | code                                  |
      | BASIC    | PRINT "Hello, world!                  |
      | Java     | System.out.println("Hello, world!);   |

  Scenario: A missing semicolon in Java is explained
    Given Sam has started "Rocket Robots" in Java
    When they type System.out.println("Hello, world!") in the code box
    And they press Run
    Then the output says a line is missing its semicolon

  Scenario: A bracket never closed in Lisp is explained
    Given Sam has started "Rocket Robots" in Lisp
    When they type (princ "Hello, world!" in the code box
    And they press Run
    Then the output says there is a bracket that is never closed

  Scenario Outline: An unknown word is named in plain words
    Given Sam has started "Rocket Robots" in <language>
    When they type <code> in the code box
    And they press Run
    Then the output says <language> does not know the word <word>

    Examples:
      | language | code                          | word |
      | Java     | System.out.prnt("Hi");        | prnt |
      | Lisp     | (prnc "Hi")                   | prnc |

  Scenario Outline: Code that never stops is stopped in every language
    Given Sam has started "Rocket Robots" in <language>
    When they type <code> in the code box
    And they press Run
    Then the output says the code was stopped because it ran for more than 5 seconds

    Examples:
      | language | code                 |
      | BASIC    | DO : LOOP            |
      | Java     | while (true) { }     |
      | Lisp     | (loop)               |

  Scenario: The Lisp cheat sheet prints with princ
    Given Sam has started "Rocket Robots" in Lisp
    Then the cheat sheet shows how to print in Lisp
