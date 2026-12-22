package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TaskTest {
    private static Map<String, String> block() {
        return new HashMap<>(Map.of("task", "Two lines", "ask", "Say two things.", "hint", "Two prints.",
                "uses", "say  sums", "needs", "sum variable", "goal", "Hello\n42"));
    }

    private static String refused(Map<String, String> block) {
        return assertThrows(IllegalArgumentException.class, () -> Task.of(block)).getMessage();
    }

    @Test
    void aBlockOfAProjectFileIsATask() {
        assertEquals(new Task("Two lines", "Say two things.", "Two prints.", List.of("say", "sums"),
                List.of(Technique.SUM, Technique.VARIABLE), List.of("Hello", "42")), Task.of(block()));
    }

    @Test
    void aTaskNeedNotAskForAnIdea() {
        Map<String, String> block = block();
        block.remove("needs");
        assertEquals(List.of(), Task.of(block).needs());
    }

    @Test
    void aTaskWithAPartMissingIsRefusedByName() {
        for (String key : List.of("ask", "hint", "uses", "goal")) {
            Map<String, String> block = block();
            block.remove(key);
            assertEquals("The task \"Two lines\" has no \"" + key + ":\"", refused(block));
        }
        Map<String, String> nameless = block();
        nameless.remove("task");
        assertEquals("A task has no \"task:\"", refused(nameless));
    }

    @Test
    void aTaskShowsAtMost3Cards() {
        Map<String, String> block = block();
        block.put("uses", "say sums join");
        assertEquals(3, Task.of(block).uses().size());
        block.put("uses", "say sums join notes");
        assertTrue(refused(block).contains("more than 3 cards"));
    }

    @Test
    void aGoalIsAtMost12Lines() {
        Map<String, String> block = block();
        block.put("goal", "x\n".repeat(12).strip());
        assertEquals(12, Task.of(block).goal().size());
        block.put("goal", "x\n".repeat(13).strip());
        assertTrue(refused(block).contains("more than 12 lines"));
    }

    @Test
    void aLineOfAGoalIsAtMost34Characters() {
        Map<String, String> block = block();
        block.put("goal", "x".repeat(34));
        assertEquals(34, Task.of(block).goal().get(0).length());
        block.put("goal", "x".repeat(35));
        assertTrue(refused(block).contains("more than 34 characters"));
    }

    @Test
    void aLineOfAGoalHasNoSpaceAtEitherEnd() {
        Map<String, String> block = block();
        block.put("goal", "Hello \n42");
        assertTrue(refused(block).contains("space at an end"));
    }

    @Test
    void anIdeaNoTaskCanAskForIsRefused() {
        Map<String, String> block = block();
        block.put("needs", "magic");
        assertEquals("\"magic\" is not an idea a task can ask for", refused(block));
    }
}
