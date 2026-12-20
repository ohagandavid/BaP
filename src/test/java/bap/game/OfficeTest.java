package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OfficeTest {
    private static final Player SAM = new Player("Sam", "Rocket Robots", Language.PYTHON, true);

    @Test
    void theFirstTaskIsHelloWorldInPlainEnglish() {
        assertEquals("Make the robot say hello: print the words Hello, world!", Office.of(SAM).task());
    }

    @Test
    void aPlayerWithHintsGetsTheHintAndOneWithoutDoesNot() {
        assertEquals(Office.FIRST_HINT, Office.of(SAM).hint());
        assertNull(Office.of(new Player("Sam", "Rocket Robots", Language.PYTHON, false)).hint());
    }

    @Test
    void theCheatSheetHasOnlyPrintingInThePlayersLanguage() {
        Office basic = Office.of(new Player("Sam", "Rocket Robots", Language.BASIC, true));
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
}
