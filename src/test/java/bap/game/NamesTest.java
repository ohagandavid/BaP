package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class NamesTest {
    private static String error(Runnable r) {
        return assertThrows(IllegalArgumentException.class, r::run).getMessage();
    }

    @Test
    void aFirstNameIsOneWordTrimmed() {
        assertEquals("Sam", Names.firstName("  Sam "));
        assertEquals("Mary-Jane", Names.firstName("Mary-Jane"));
        assertEquals("Zoë", Names.firstName("Zoë"));
    }

    @Test
    void aFullNameIsRefusedAskingForJustTheFirstName() {
        assertEquals("Just your first name, please: one word, like Sam.", error(() -> Names.firstName("Sam Lee")));
        assertEquals("Just your first name, please: one word, like Sam.", error(() -> Names.firstName("R2D2")));
    }

    @Test
    void aMissingFirstNameIsAskedFor() {
        assertEquals("What is your first name?", error(() -> Names.firstName("  ")));
        assertEquals("What is your first name?", error(() -> Names.firstName(null)));
    }

    @Test
    void aFirstNameIsAtMost20Letters() {
        assertEquals(20, Names.FIRST_NAME_MAX);
        assertEquals("a".repeat(20), Names.firstName("a".repeat(20)));
        error(() -> Names.firstName("a".repeat(21)));
    }

    @Test
    void aCompanyNameIsTrimmedAndNeeded() {
        assertEquals("Rocket Robots", Names.company(" Rocket Robots "));
        assertEquals("Every company needs a name. What is yours called?", error(() -> Names.company("")));
        error(() -> Names.company(null));
    }

    @Test
    void aCompanyNameIsAtMost40Characters() {
        assertEquals(40, Names.COMPANY_MAX);
        assertEquals("b".repeat(40), Names.company("b".repeat(40)));
        error(() -> Names.company("b".repeat(41)));
    }
}
