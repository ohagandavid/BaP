# BaP's tests

Every request starts as a story here, approved by the owner before any code is written.

## Stories

- `tests/stories/*.feature` are Gherkin stories in a user's words. `RunStoriesTest`
  (`src/test/java/bap/`) plays them all with Cucumber-JVM on JUnit 5.
- Step definitions live in `src/test/java/bap/steps/`, one class per area
  (`SetupSteps` for the API key, `OfficeSteps` for sign-up and the office, `RunSteps`, `BossSteps` for talking with the boss, `ScreenSteps`). PicoContainer hands each step class the scenario's `World` (its
  browser context and page).
- `Hooks` gives every scenario a fresh browser context in one shared headless Chromium,
  traced; a failed scenario's trace is saved as `build/traces/<scenario-name>.zip`.
- Known steps (new-player.feature): `Given the app has no Claude API key yet`,
  `Given a new player opens the app`, `When they give {string} as the Claude API key`,
  `When they give a Claude API key`, `When the app is restarted`,
  `Given {word} has started {string} in {word}` (a name, a company and a language),
  `When they give their first name as {string} [and name their company {string}]`,
  `When they choose {word}`, `When they start`, `When they press Help`,
  `When they type <code> in the code box`, `Then the office says {string}`,
  `Then the boss greets them as {string}`, `Then the task reads {string}`,
  `Then the cheat sheet shows how to print in {word}`. run-code.feature adds
  `When they press Run`, `Then the output reads {string}`, `Then the task is [not] marked done`,
  `Given they have finished the first task`; more-languages.feature adds `Then the output says {word} does not know the word {word}` and the quote-mark and semicolon checks; real-boss.feature adds `When they ask the boss {string}`, `When they ask the boss {int} questions`, `Then the boss answers in the chat`, `Then the chat shows their question as theirs`, `Given Claude cannot be reached`, `Given Claude would answer with the finished code`, `Then the boss says they are away for a moment` and `When they give a Claude API key that Claude does not accept`.
- beginner-projects.feature adds `Given they have reached task {int} of project {int}` and
  `Given they have finished every beginner project` (both rewrite the player's save and open
  the app again), `Then the task card says project {int} of {int}, {string}`,
  `Then the task card says task {int} of {int}, {string}`, `Then the goal reads {string}` (or
  `Then the goal reads:` with the lines below it), `When they type this code:` (code of several
  lines, below it), `When they press Next task`, `Then they are not offered the next task`,
  `Then their code is still in the code box`, `Then the cheat sheet shows only these cards: A, B`,
  `Then the boss says to look at line {int}`, and the boss's lines about a finished or a new project.
  `Given Claude would answer with the finished code` now answers with the reference solution of
  the task the player is on.
- relative-paths.feature adds `Given the text files of the repo`,
  `Then none of them holds an absolute path to a mounted drive or a home folder`,
  `Given the plan {string}` and `Then the files it reads beside the repo are named from {string}`
  (`RepoSteps`). They read the repo's own files, not the page: everything `.gitignore` does not
  name, from the top folder, where the tests run. `build.gradle.kts` makes those files inputs of
  the test run, so a change to any of them reruns the tests.
- opus-5-6.feature adds `Then Claude was asked as Claude Opus {word}, at {word} effort, for at most {word} tokens`
  and `Then Claude was asked whether the key may use Claude Opus {word}` (`BossSteps`), and
  `Then the planner's file and the orchestra's table both name {word}` and
  `Then every other agent has the model and the effort it had before` (`AgentsSteps`, which reads
  `.claude/agents/` and the table in `.claude/orchestra.md`, and holds the other jobs' models in its
  own list: a job moved on purpose is moved there too).
- context7.feature adds `Given the agents in {string}`, `Given the settings in {string}` and
  `Given the repo's {string}`, with the `Then` steps that check the agents' `tools:` lines and
  rules, the settings, the swarm worker's tools, `.mcp.json` and section 2 of `CLAUDE.md`
  (`LibraryDocsSteps`). They too read the repo's own files, not the page: JSON as JSON, the
  rest as text with line breaks and runs of spaces folded into one space.
- context7-sign-in.feature reuses `Given the settings in {string}` and `Given the repo's {string}`,
  and adds the `Then` steps that check `.mcp.json` (Context7's own server, the `type` and `url`
  and nothing else), that the rule and the skill of Context7's setup are in the repo word for
  word (their SHA-256 sums, in `Context7SignInSteps`), and what section 2 of `CLAUDE.md` says
  of signing in, of what Context7 gets and of a session that is not signed in. They read the
  repo's own files: nothing is signed in and no server is contacted.
- designer-browser.feature reuses `Given the agents in {string}` and `Given the settings in
  {string}`, and adds the `Then` steps that check which agent has the browser's tools, what the
  settings let it do without a question, and how `.mcp.json` starts the server
  (`DesignerBrowserSteps`).
- **The stand-in Claude.** No test calls the real Claude. `FakeClaude` (`src/test/java/bap/boss/`) is a local HTTP server the test app is pointed at: `reply(text)` sets its answer, `down()` makes it fail, `requests()` gives the Messages request bodies it was sent, `modelChecks()` the questions it was asked about a key and a model (each as "key model"), and keys starting `FakeClaude.REJECTED` are refused. `Hooks` and the unit tests `reset()` it. The SDK sends the key as `Authorization: Bearer`. The runs are real Docker sandboxes, so the
  machine running the tests needs Docker (`docker-test.sh` hands the container the host's). Every scenario starts on an app
  that has its key (`Hooks`); the test app keeps its data in a throwaway folder.
- **Screens.** A scenario tagged `@screen-<name>` that ends `Then the screen reads cleanly`
  saves `build/screens/<name>.png` and fails if the screen scrolls or shows "undefined",
  "null" or "NaN". Look at the picture after a visible change. Reuse them, and write new
  steps in the same voice.

## The tasks and their solutions

The beginner tasks are text files in `src/main/resources/tasks/beginner/` (a project file for
each project, `projects.txt` naming them in order, and `cards/<language>.txt` for the cheat
sheets). Three tests hold them:

- `TaskFilesTest` (`bap.store`): 10 projects of 20 tasks, every title its own, the same cards
  under the same titles in every language, no line of a card's example over 42 characters.
- `SolutionsTest` (`bap`): `src/test/resources/solutions/beginner/<project>/<language>.txt`
  has a reference solution for every task in every language, "=== 7" starting task 7's. The
  test runs all 800 in the real sandbox, four at a time, and marks each as a player's run: it
  must print its task's goal and use the idea its task asks for. It runs the example of every
  card too. `Solutions.of(language, project, task)` (`bap.support`) gives a solution to a test
  or a step that needs one.
- `OfficeFitTest` (`bap`): opens, in each language, the tasks that ask the most of the page
  (the most cheat-sheet text, the longest task card, the tallest and the widest goal), finishes
  them, and fails if the page scrolls or the cheat sheet, a card's code or the goal is cut off.

When a task changes, change its Python solution, then run
`python3 tests/tools/translate-solutions.py`: it writes the BASIC, Java and Lisp solutions from
the Python ones, line for line, in the style the cheat sheets teach (it knows the constructs
the beginner tasks use, no more). `SolutionsTest` then says whether all four still print the goal.

## Page objects

Steps and tests reach the page through `src/test/java/bap/pages/` (`SetupPage`, `SignupPage`,
`OfficePage`, and `Window` for the whole window), which only the designer changes. Locators go by role, label, text or test id.

## Unit tests

**Code is not done until it has unit tests.** Every class under `src/main/java` has a test
class of its name with `Test`, in the same package under `src/test/java`, and every method
gets a JUnit 5 test there, written with the code. `LayoutTest` fails a run with a class that
has no test class.

```java
class AppTest {
    @Test
    void thePortIsTheFirstArgumentThenThePortVariableThen8080() {
        assertEquals("9000", App.port(new String[] {"9000"}, Map.of("PORT", "7000")));
        assertEquals("7000", App.port(new String[0], Map.of("PORT", "7000")));
        assertEquals("8080", App.port(new String[0], Map.of()));
    }
}
```

- **A rule with a number in it** gets a test of its own whose name holds the number, as
  above (or `@DisplayName("...")` with the rule as a plain sentence). Check each number in
  one test only, so a wrong number fails the test named for its rule.
- **No browser and no server, outside the web layer.** The map
  (`src/main/java/bap/README.md`) says which packages serve the web. The tests of any
  other package are plain JUnit: no Playwright, no page objects, no `TestApp`; `LayoutTest`
  fails one that imports them. So put what changes, and by how much, in a package a plain
  test can call, and keep handlers thin.
- **The web layer's own tests**: `AppTest` talks to the server over HTTP (`TestApp` starts it
  once on a free port); `HomePageTest` extends `support/BasePlaywrightTest`, which gives
  each test a traced page on the app and keeps the trace only when the test fails.
- Make a method testable rather than leave it untested: `App.main` hands its arguments,
  the environment and the output to `App.run`, which a test calls with its own.

## Coverage: every line and every branch

`./gradlew test` with no filter ends with the coverage, measured by
[JaCoCo](https://www.jacoco.org/jacoco/) (Gradle's own plugin, its version pinned in
`build.gradle.kts`) over the JUnit tests and the stories together:

    Coverage: 100% of lines, 100% of branches (line by line: build/reports/jacoco/test/html/index.html)

Below 100% of lines or of branches the `coverage` task fails the run and names what never ran:

      src/main/java/bap/App.java: lines never run: 41, 42
      src/main/java/bap/App.java: line 57: 1 of 2 branches never taken

The HTML report shows every class line by line (green ran, red never ran, yellow a branch
not taken). The answer to a gap is a test, or deleting code nothing needs. The 100% is not
a setting: lowering it, or excluding a class from JaCoCo, is the owner's decision alone. A
narrowed run (`--tests`, `-Dcucumber.filter.name`) ran only some tests, so its coverage is
neither reported nor held. The page's own script, `public/app.js`, runs in the browser and
is not measured; the stories play it.

## Running

    ./gradlew test                                 everything
    ./gradlew test -Dcucumber.filter.name=".*plural.*"   scenarios with that word in their name
                                                   (the regex must match the whole name: without
                                                   the .* nothing runs, and the run still passes)
    ./gradlew test --tests '*HomePageTest'         one JUnit class
    ./gradlew test -DtestUser="Kim Lee"            act as another user
    ./docker-test.sh                               everything, in Playwright's image

Every one of these but the two narrowed runs ends with the coverage, and fails below 100%.
