package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BlocksTest {
    @Test
    void blankLinesPartTheBlocksAndEachLineIsAKeyAndItsValue() {
        assertEquals(List.of(Map.of("project", "Hello Bot", "ideas", "printing: words"), Map.of("task", "Say hello")),
                Blocks.parse("project: Hello Bot\nideas:   printing: words  \n\n\ntask: Say hello\n"));
        assertEquals(List.of(), Blocks.parse("\n  \n"));
    }

    @Test
    void aKeyWithNothingAfterItsColonTakesTheLinesBelowItAsTheyAre() {
        List<Map<String, String>> blocks = Blocks.parse("task: Face\ngoal:\n| o o |\n  two: spaces first\n\nnext: one\n");
        assertEquals("| o o |\n  two: spaces first", blocks.get(0).get("goal"));
        assertEquals(Map.of("next", "one"), blocks.get(1));
    }

    @Test
    void aKeyWithNoLinesBelowItIsNotThere() {
        assertEquals(List.of(Map.of("task", "Empty")), Blocks.parse("task: Empty\ngoal:\n\n"));
    }

    @Test
    void windowsLineEndingsReadTheSame() {
        assertEquals(List.of(Map.of("a", "1"), Map.of("b", "2")), Blocks.parse("a: 1\r\n\r\nb: 2\r\n"));
    }

    @Test
    void aLineThatIsNotAKeyAndAValueIsRefused() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> Blocks.parse("task: One\njust words\n"));
        assertTrue(e.getMessage().contains("just words"), e.getMessage());
    }

    @Test
    void aNeededKeyGivesItsValueOrSaysWhatIsMissingFromWhere() {
        assertEquals("Say hello", Blocks.need(Map.of("task", "Say hello"), "task", "A task"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> Blocks.need(Map.of(), "hint", "The task \"Say hello\""));
        assertEquals("The task \"Say hello\" has no \"hint:\"", e.getMessage());
    }
}
