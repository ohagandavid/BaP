# BaP's code, and where things go

The app's Java code lives under `src/main/java/bap/`, a package for each part of the
app. This table is the plan: **a class may import only from its own package and from the
packages its row may build on**, which are always rows above it.

| Package       | Holds                                                              | May build on | Serves the web |
|---------------|--------------------------------------------------------------------|--------------|----------------|
| `bap.game`    | the rules: names, languages, the API key's form, the projects and their tasks, the cheat sheets, marking a run, the office, the boss's set lines | nothing | no |
| `bap.store`   | what is kept between runs: the Claude API key and the players' saves, in the data folder; and the task files that come with BaP | `bap.game` | no |
| `bap.sandbox` | running a player's code in a throwaway Docker container          | `bap.game` | no |
| `bap.boss`    | talking to Claude, through Anthropic's Java SDK                   | `bap.game` | no |
| `bap.web`     | the page's questions under `/api/`, answered in JSON              | `bap.game`, `bap.store`, `bap.sandbox`, `bap.boss` | yes |
| `bap`         | the server: `App` serves the pages in `src/main/resources/public/` and hands `/api/` to `bap.web` | `bap.store`, `bap.sandbox`, `bap.boss`, `bap.web` | yes |

**This table is the plan, and a test reads it.** To add a part of the app, add its row and
its package (`bap.<part>`); to let a package use another, name it under "May build
on"; say "no" under "Serves the web" for a package of rules, whose tests then use no browser. The placeholder's one row is a start: a real app usually grows a package for each
subject of its rules, with the web layer (handlers, what the pages are sent) last, building
on the rules and never the other way round.

## The rules

1. **One direction.** A class imports from its own package and from the packages its row may
   build on. So each part can be tested without the parts below it.
2. **The rules know nothing of the web.** Only the web layer touches HTTP and the pages; what
   changes, and by how much, belongs in a package that a plain JUnit test can call.
3. **In the tests, only page objects touch the page** (`src/test/java/bap/pages/`,
   which only the designer changes; CLAUDE.md, "Java rules").
4. **No source file is longer than 300 lines**, under `src/main` or `src/test`. When one grows
   past that, split it by subject.

5. **Every class has its test class**, `<Class>Test` in the same package under
   `src/test/java`, written with it. The tests of a package that does not serve the web are
   plain JUnit: no Playwright, no page objects, no running app. A full run fails unless the
   tests ran every line and every branch (CLAUDE.md, "Unit tests").

`LayoutTest` (`src/test/java/bap/LayoutTest.java`) checks rules 1, 4 and 5, and that
every package has a row here, on every test run.
