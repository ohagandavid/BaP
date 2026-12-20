package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OfficeTest {
    private static final Player SAM = new Player("Sam", "Rocket Robots", Language.PYTHON, true, false);

    @Test
    void theFirstTaskIsHelloWorldInPlainEnglish() {
        assertEquals("Make the robot say hello: print the words Hello, world!", Office.of(SAM).task());
    }

    @Test
    void aPlayerWithHintsGetsTheHintAndOneWithoutDoesNot() {
        assertEquals(Office.FIRST_HINT, Office.of(SAM).hint());
        assertNull(Office.of(new Player("Sam", "Rocket Robots", Language.PYTHON, false, false)).hint());
    }

    @Test
    void theCheatSheetHasOnlyPrintingInThePlayersLanguage() {
        Office basic = Office.of(new Player("Sam", "Rocket Robots", Language.BASIC, true, false));
        assertEquals(1, basic.cheatSheet().size());
        assertEquals("Printing", basic.cheatSheet().get(0).title());
        assertEquals(Language.BASIC.printExample(), basic.cheatSheet().get(0).example());
        assertEquals(Language.BASIC.printHow(), basic.cheatSheet().get(0).how());
    }

    @Test
    void theBossGreetsThePlayerByFirstNameAndOffersHelp() {
        Office office = Office.of(SAM);
        assertTrue(office.greeting().startsWith("Hi Sam! Welcome to Rocket Robots."));
        assertTrue(office.helpLine().startsWith("What part of the task is tricky, Sam?"));
    }

    @Test
    void theOfficeSaysWhetherTheFirstTaskIsDone() {
        org.junit.jupiter.api.Assertions.assertFalse(Office.of(SAM).done());
        assertTrue(Office.of(SAM.finishedFirstTask()).done());
    }

    @Test
    void afterARunTheBossSaysHowItWent() {
        assertEquals("Well done, Sam! The robot said hello. Task finished!", Office.afterRun(SAM, Check.DONE, false));
        assertTrue(Office.afterRun(SAM, Check.CLOSE, false).startsWith("So close, Sam! Check your output against the task"));
        assertTrue(Office.afterRun(SAM, Check.NOT_YET, false).startsWith("Your code ran, Sam!"));
        assertTrue(Office.afterRun(SAM, Check.DONE, true).startsWith("Something went wrong, Sam."));
    }

    @Test
    void theBossAsksForCodeAndSaysWhichLanguagesAreComing() {
        assertEquals("Type some code in the code box first, Sam, then press Run.", Office.typeFirst(SAM));
        assertTrue(Office.comingSoon(new Player("Sam", "Rocket Robots", Language.BASIC, true, false)).startsWith("BASIC is coming soon, Sam!"));
    }
}
