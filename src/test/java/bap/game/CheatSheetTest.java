package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class CheatSheetTest {
    @Test
    void aCheatSheetFileIsABlockForEachCardFoundByItsKey() {
        CheatSheet sheet = TestTasks.sheet(Language.LISP);
        assertEquals(List.of("say", "sums"), List.copyOf(sheet.cards().keySet()));
        assertEquals(new CheatSheet.Card("Printing", "In Lisp, print shows words.", "print(\"Hi there\")"), sheet.cards().get("say"));
    }

    @Test
    void anExampleKeepsItsLinesAndTheSpacesThatStartThem() {
        CheatSheet sheet = CheatSheet.parse("card: if\ntitle: If\nhow: Push the lines in.\nshow:\nif apples > 3:\n    print(\"Lots\")\n");
        assertEquals("if apples > 3:\n    print(\"Lots\")", sheet.cards().get("if").example());
    }

    @Test
    void aCardWithAPartMissingIsRefusedByName() {
        assertEquals("The card \"say\" has no \"how:\"",
                assertThrows(IllegalArgumentException.class, () -> CheatSheet.parse("card: say\ntitle: Printing\nshow:\nprint(1)\n")).getMessage());
        assertEquals("A card has no \"card:\"",
                assertThrows(IllegalArgumentException.class, () -> CheatSheet.parse("title: Printing\n")).getMessage());
    }
}
