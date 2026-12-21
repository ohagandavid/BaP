package bap;

import static org.junit.jupiter.api.Assertions.assertEquals;

import bap.game.CheatSheet;
import bap.game.Curriculum;
import bap.game.Explain;
import bap.game.Language;
import bap.game.Marking;
import bap.game.Task;
import bap.sandbox.Run;
import bap.sandbox.Sandbox;
import bap.store.TaskFiles;
import bap.support.Solutions;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Every beginner task can be done in every language: a reference solution for each of the
 * 200 tasks in each of the 4 languages, 800 in all, is run in the real sandbox and marked
 * as a player's run would be. The cheat sheets' examples are run too, so no card teaches
 * code that does not work. Four runs go side by side, which keeps this to about a minute.
 */
class SolutionsTest {
    private static final int SIDE_BY_SIDE = 4;
    private static final Sandbox SANDBOX = new Sandbox();
    private static Curriculum beginner;

    @BeforeAll
    static void load() throws Exception {
        beginner = TaskFiles.beginner();
    }

    /** Runs every job, a few at a time, and gives back what each one found wrong (nothing, when all is well). */
    private static List<String> problems(List<Callable<String>> jobs) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(SIDE_BY_SIDE);
        try {
            List<String> problems = new ArrayList<>();
            for (Future<String> found : pool.invokeAll(jobs)) {
                if (found.get() != null) problems.add(found.get());
            }
            return problems;
        } finally {
            pool.shutdown();
        }
    }

    @ParameterizedTest
    @EnumSource(Language.class)
    void theSolutionsOfAll200TasksPrintTheirGoalsAndUseTheIdeasTheirTasksAskFor(Language language) throws Exception {
        List<Callable<String>> jobs = new ArrayList<>();
        for (int p = 1; p <= beginner.projects().size(); p++) {
            List<Task> tasks = beginner.projects().get(p - 1).tasks();
            for (int t = 1; t <= tasks.size(); t++) {
                Task task = tasks.get(t - 1);
                String code = Solutions.of(language, p, t);
                String where = language.label() + ", " + beginner.projects().get(p - 1).name() + ", task " + t + " (" + task.title() + "): ";
                jobs.add(() -> {
                    Run run = SANDBOX.run(language, code);
                    String problem = Explain.run(language, run.errors(), run.exitCode(), Sandbox.SECONDS);
                    if (problem != null || !run.errors().isBlank()) return where + "it went wrong: " + problem + " " + run.errors().strip();
                    Marking marking = Marking.of(task, language, code, run.output());
                    if (marking.missing() != null) return where + "the solution does not " + marking.missing().ask();
                    return marking.done() ? null : where + "it printed\n" + run.output() + "where the goal is\n" + String.join("\n", task.goal());
                });
            }
        }
        assertEquals(200, jobs.size(), "a solution for each of the 200 tasks");
        assertEquals(List.of(), problems(jobs));
    }

    @ParameterizedTest
    @EnumSource(Language.class)
    void theExampleOfEveryCardRunsAndPrintsSomething(Language language) throws Exception {
        List<Callable<String>> jobs = new ArrayList<>();
        beginner.sheets().get(language).cards().forEach((key, card) -> jobs.add(() -> ranCleanly(language, key, card)));
        assertEquals(List.of(), problems(jobs));
    }

    private static String ranCleanly(Language language, String key, CheatSheet.Card card) throws Exception {
        Run run = SANDBOX.run(language, card.example());
        boolean fine = run.exitCode() == 0 && run.errors().isBlank() && !run.output().isBlank();
        return fine ? null : language.label() + "'s card \"" + key + "\": exit " + run.exitCode() + ", printed \"" + run.output() + "\", errors: " + run.errors().strip();
    }
}
