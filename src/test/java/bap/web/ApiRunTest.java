package bap.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.game.Language;
import bap.support.Solutions;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Running a player's code through the API: the task it is marked against, progress, and what is saved. */
class ApiRunTest {
    private ApiServer api;

    @TempDir
    Path data;

    @BeforeEach
    void start() throws Exception {
        api = new ApiServer(data);
    }

    @AfterEach
    void stop() {
        api.close();
    }

    @Test
    void nobodyRunsCodeBeforeSigningUp() throws Exception {
        assertEquals(403, api.send("POST", "/api/run", "code=print(1)", null).statusCode());
    }

    @Test
    void printingTheGoalFinishesTheTaskAndTheNextOneIsWaiting() throws Exception {
        String sam = api.signedUp("PYTHON");
        assertEquals("{\"output\":\"Hello, world!\\n\",\"problem\":null,\"done\":true,\"boss\":\"Well done, Sam! Task finished! Press Next task when you're ready.\"}",
                api.run(sam, "print('Hello, world!')"));
        String state = api.state(sam).body();
        assertTrue(state.contains("\"title\":\"Task 2 of 20 · Say its name\",\"index\":1,"), state);
        assertTrue(state.contains("\"greeting\":\"Welcome back, Sam! You are on task 2 of Hello Bot.\",\"news\":null,"), state);
    }

    @Test
    void aFinishedTaskStillOnThePageIsNotCountedTwice() throws Exception {
        String sam = api.signedUp("PYTHON");
        api.run(sam, "print('Hello, world!')", "0");
        assertTrue(api.run(sam, "print('Hello, world!')", "0").contains("\"done\":true,\"boss\":\"Well done, Sam!"), "finishing it again changes nothing");
        assertTrue(api.run(sam, "print('Hi')", "0").contains("\"done\":true,\"boss\":\"Your code ran, Sam!"), "a finished task stays finished");
        assertTrue(api.send("POST", "/api/run", "code=&task=0", sam).body().contains("\"done\":true,\"boss\":\"Type some code"), "even with nothing to run");
        assertTrue(api.state(sam).body().contains("\"index\":1,"), "one task finished, not two");
    }

    @Test
    void aRunIsMarkedAgainstTheTaskThePageShowsOrElseTheOneThePlayerIsOn() throws Exception {
        String sam = api.signedUp("PYTHON");
        api.finished(sam, 2);
        // On task 3 (Hello, then I am Bolt): anything but the number of the task just finished means the task they are on.
        for (String task : new String[] {"2", "7", "0", "-1", "x", ""}) {
            assertTrue(api.run(sam, "print('I am Bolt')", task).contains("\"done\":false"), "task=" + task);
        }
        assertTrue(api.run(sam, "print('I am Bolt')").contains("\"done\":false"), "no task named");
        assertTrue(api.run(sam, "print('I am Bolt')", "1").contains("\"done\":true"), "task 2, just finished, is still on the page");
        assertTrue(api.state(sam).body().contains("\"index\":2,"), "and nothing new was finished");
        assertTrue(api.run(sam, "print('Hello')\nprint('I am Bolt')", "2").contains("\"done\":true"));
        assertTrue(api.state(sam).body().contains("\"index\":3,"));
    }

    @Test
    void theRightAnswerWithoutTheIdeaTheTaskAsksForDoesNotFinishIt() throws Exception {
        String sam = api.signedUp("PYTHON");
        api.finished(sam, 6);
        assertEquals("{\"output\":\"42\\n\",\"problem\":null,\"done\":false,\"boss\":\"That is the right answer, Sam! But this task asks you to let the computer do the sum. Have another go.\"}",
                api.run(sam, "print(42)"));
        assertTrue(api.run(sam, "print(12 + 30)").contains("\"done\":true"));
    }

    @Test
    void whenTheGoalHasSeveralLinesTheBossSaysWhichOneToStartWith() throws Exception {
        String sam = api.signedUp("PYTHON");
        api.finished(sam, 2);
        assertTrue(api.run(sam, "print('Hello')\nprint('I am a robot')").contains("\"boss\":\"Your code ran, Sam! Now compare what it printed with the goal. Start with line 2.\""));
    }

    @Test
    void aMistakeIsExplainedAndDoesNotFinishTheTaskEvenAfterTheGoalIsPrinted() throws Exception {
        String sam = api.signedUp("PYTHON");
        String body = api.run(sam, "print('Hello, world!'");
        assertTrue(body.contains("\"problem\":\"There is a bracket that is never closed."), body);
        assertTrue(body.contains("\"done\":false"), body);
        String late = api.run(sam, "print('Hello, world!')\nprnt('oops')");
        assertTrue(late.contains("\"output\":\"Hello, world!\\n\",\"problem\":\"Python does not know the word prnt."), late);
        assertTrue(late.contains("\"done\":false,\"boss\":\"Something went wrong, Sam."), late);
    }

    @Test
    void emptyCodeIsNotRun() throws Exception {
        String sam = api.signedUp("PYTHON");
        String body = api.run(sam, "  \n");
        assertTrue(body.contains("\"done\":false,\"boss\":\"Type some code in the code box first, Sam, then press Run.\""), body);
        assertTrue(api.send("POST", "/api/run", "", sam).body().contains("Type some code"));
    }

    @Test
    void theCodeLastRunIsSavedWithThePlayer() throws Exception {
        String sam = api.signedUp("PYTHON");
        api.run(sam, "print('Hi')\nprint(1 + 1)");
        assertTrue(api.state(sam).body().contains("\"hints\":false,\"code\":\"print('Hi')\\nprint(1 + 1)\"}"), api.state(sam).body());
    }

    @Test
    void javaLinesAreWrappedAndTheirMistakesExplainedInJavasName() throws Exception {
        String sam = api.signedUp("JAVA");
        assertTrue(api.run(sam, "System.out.println(\"Hello, world!\");").contains("\"done\":true"));
        String body = api.run(sam, "System.out.prnt(\"Hi\");");
        assertTrue(body.contains("\"problem\":\"Java does not know the word prnt. Check its spelling.\""), body);
    }

    @Test
    void finishingTheLastTaskOfAProjectStartsTheNextProject() throws Exception {
        String sam = api.signedUp("PYTHON");
        api.finished(sam, 19);
        String body = api.run(sam, Solutions.of(Language.PYTHON, 1, 20));
        assertTrue(body.contains("\"done\":true,\"boss\":\"Well done, Sam! That finishes Hello Bot: project finished! Press Next task to see what comes next.\""), body);
        String state = api.state(sam).body();
        assertTrue(state.contains("\"where\":\"Project 2 of 10 · Pet Shop Labels\",\"title\":\"Task 1 of 20 · A box for a number\",\"index\":20,"), state);
        assertTrue(state.contains("\"news\":\"A new project, Sam! Pet Shop Labels is for Paws and Claws, the pet shop. Paws and Claws wants a label"), state);
    }

    @Test
    void finishingTheLastTaskOfAllFinishesTheLevelAndAfterThatARunIsJustARun() throws Exception {
        String sam = api.signedUp("PYTHON");
        api.finished(sam, 199);
        String body = api.run(sam, Solutions.of(Language.PYTHON, 10, 20));
        assertTrue(body.contains("\"done\":true,\"boss\":\"Well done, Sam! That was the last task of the last project. You have finished every beginner project!\""), body);
        assertTrue(api.state(sam).body().endsWith("\"finished\":true}}"));
        assertEquals("{\"output\":\"Hi\\n\",\"problem\":null,\"done\":false,\"boss\":\"Your code ran, Sam! There are no more beginner tasks, so try anything you like.\"}",
                api.run(sam, "print('Hi')"));
        assertTrue(api.run(sam, "print('Hi'").contains("\"done\":false,\"boss\":\"Something went wrong, Sam. Read the message under your code.\""));
    }
}
