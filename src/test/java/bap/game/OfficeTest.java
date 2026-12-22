package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class OfficeTest {
    private static final Curriculum TASKS = TestTasks.small();

    private static Office office(int done) {
        return Office.of(TestTasks.sam(done), TASKS);
    }

    private static Curriculum.Place place(int done) {
        return TASKS.at(done).orElseThrow();
    }

    @Test
    void aNewPlayerIsOnTheFirstTaskOfTheFirstProject() {
        Office office = office(0);
        assertEquals("Project 1 of 2 · Hello Bot", office.where());
        assertEquals("Task 1 of 2 · Say hello", office.title());
        assertEquals(0, office.index());
        assertEquals("Make the robot say `Hello`", office.ask());
        assertEquals(List.of("Hello"), office.goal());
        assertFalse(office.finished());
    }

    @Test
    void aPlayerWithHintsGetsTheHintAndOneWithoutDoesNot() {
        assertEquals("Hint: Words go inside quote marks.", office(0).hint());
        assertNull(Office.of(new Player("Sam", "Rocket Robots", Language.PYTHON, false, 0, ""), TASKS).hint());
    }

    @Test
    void theCheatSheetHasOnlyTheTasksCardsInThePlayersLanguage() {
        Office basic = Office.of(new Player("Sam", "Rocket Robots", Language.BASIC, true, 1, ""), TASKS);
        assertEquals(List.of("Printing", "Sums"), basic.cheatSheet().stream().map(CheatSheet.Card::title).toList());
        assertEquals("In BASIC, print shows words.", basic.cheatSheet().get(0).how());
        assertEquals(1, office(0).cheatSheet().size());
    }

    @Test
    void theBossGreetsANewPlayerByNameTellsThemTheProjectAndOffersHelp() {
        Office office = office(0);
        assertEquals("Hi Sam! Welcome to Rocket Robots. I'm the boss. Our first project: Hello Bot is for your own company. "
                + "Teach Bolt to talk. Your first job is on the board. Press Help any time you're stuck.", office.greeting());
        assertTrue(office.helpLine().startsWith("What part of the task is tricky, Sam?"));
    }

    @Test
    void aPlayerWhoComesBackIsToldWhereTheyAre() {
        Office office = office(1);
        assertEquals("Task 2 of 2 · Two lines", office.title());
        assertEquals(1, office.index());
        assertEquals("Welcome back, Sam! You are on task 2 of Hello Bot.", office.greeting());
        assertNull(office.news(), "nothing new to announce in the middle of a project");
    }

    @Test
    void theFirstTaskOfAProjectComesWithTheNewsOfTheProject() {
        Office office = office(2);
        assertEquals("Project 2 of 2 · Pet Shop Labels", office.where());
        assertEquals("A new project, Sam! Pet Shop Labels is for Paws and Claws, the pet shop. The shop wants labels.", office.news());
        assertEquals("Welcome back, Sam! A new project: Pet Shop Labels is for Paws and Claws, the pet shop. The shop wants labels.", office.greeting());
    }

    @Test
    void aPlayerWhoHasFinishedEveryTaskFindsTheLevelsClosingWords() {
        Office office = office(3);
        assertTrue(office.finished());
        assertEquals("Beginner level", office.where());
        assertEquals("All 2 beginner projects finished!", office.title());
        assertEquals("You have finished all 2 beginner projects, Sam: 3 tasks! The boss is getting the intermediate projects ready. "
                + "Until then, the code box is yours to play with.", office.ask());
        assertEquals("Welcome back, Sam! You have finished all 2 beginner projects, Sam: 3 tasks!", office.greeting());
        assertNull(office.hint());
        assertNull(office.news());
        assertEquals(List.of(), office.goal());
        assertEquals(List.of(), office.cheatSheet());
        assertEquals(3, office.index());
    }

    @Test
    void afterARunTheBossSaysHowItWent() {
        Player sam = TestTasks.sam(0);
        Marking done = new Marking(Check.DONE, 0, null);
        assertEquals("Well done, Sam! Task finished! Press Next task when you're ready.", Office.afterRun(sam, place(0), done, false));
        assertEquals("Well done, Sam! That finishes Hello Bot: project finished! Press Next task to see what comes next.", Office.afterRun(sam, place(1), done, false));
        assertEquals("Well done, Sam! That was the last task of the last project. You have finished every beginner project!", Office.afterRun(sam, place(2), done, false));
        assertTrue(Office.afterRun(sam, place(0), done, true).startsWith("Something went wrong, Sam."));
    }

    @Test
    void theRightAnswerWithoutTheIdeaIsPraisedAndSentBack() {
        assertEquals("That is the right answer, Sam! But this task asks you to let the computer do the sum. Have another go.",
                Office.afterRun(TestTasks.sam(1), place(1), new Marking(Check.DONE, 0, Technique.SUM), false));
    }

    @Test
    void whenAGoalHasSeveralLinesTheBossSaysWhichLineToStartWith() {
        Player sam = TestTasks.sam(1);
        assertEquals("Your code ran, Sam! Now compare what it printed with the goal. Start with line 2.",
                Office.afterRun(sam, place(1), new Marking(Check.NOT_YET, 2, null), false));
        assertEquals("So close, Sam! Check your output against the task's goal, letter by letter and comma by comma. Start with line 1.",
                Office.afterRun(sam, place(1), new Marking(Check.CLOSE, 1, null), false));
        assertEquals("Your code ran, Sam! Now compare what it printed with the goal.",
                Office.afterRun(sam, place(0), new Marking(Check.NOT_YET, 1, null), false), "a goal of one line needs no line number");
        assertEquals("So close, Sam! Check your output against the task's goal, letter by letter and comma by comma.",
                Office.afterRun(sam, place(0), new Marking(Check.CLOSE, 1, null), false));
    }

    @Test
    void withNoTaskLeftARunIsJustARun() {
        assertEquals("Your code ran, Sam! There are no more beginner tasks, so try anything you like.", Office.freePlay(TestTasks.sam(3), false));
        assertEquals("Something went wrong, Sam. Read the message under your code.", Office.freePlay(TestTasks.sam(3), true));
    }

    @Test
    void theBossAsksForCodeBeforeARun() {
        assertEquals("Type some code in the code box first, Sam, then press Run.", Office.typeFirst(TestTasks.sam(0)));
    }
}
