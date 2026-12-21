package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CurriculumTest {
    private final Curriculum small = TestTasks.small();

    @Test
    void theTasksOfAllTheProjectsAreCounted() {
        assertEquals(3, small.total());
    }

    @Test
    void aPlayerIsOnTheTaskAfterTheOnesTheyHaveFinished() {
        Curriculum.Place first = small.at(0).orElseThrow();
        assertEquals("Hello Bot", first.project().name());
        assertEquals("Say hello", first.task().title());
        assertEquals(List.of(1, 1), List.of(first.projectNumber(), first.taskNumber()));
        assertFalse(first.endsProject() || first.endsLevel());

        Curriculum.Place second = small.at(1).orElseThrow();
        assertEquals(List.of(1, 2), List.of(second.projectNumber(), second.taskNumber()));
        assertTrue(second.endsProject(), "the last task of its project");
        assertFalse(second.endsLevel(), "but another project follows");

        Curriculum.Place last = small.at(2).orElseThrow();
        assertEquals("A box for a number", last.task().title());
        assertEquals(List.of(2, 1), List.of(last.projectNumber(), last.taskNumber()));
        assertTrue(last.endsProject() && last.endsLevel());
    }

    @Test
    void aPlayerWhoHasFinishedEveryTaskIsOnNone() {
        assertTrue(small.at(3).isEmpty());
        assertTrue(small.at(99).isEmpty());
    }

    @Test
    void aTasksCardsComeFromThePlayersLanguageInTheTasksOrder() {
        Task two = small.at(1).orElseThrow().task();
        List<CheatSheet.Card> cards = small.cards(Language.BASIC, two);
        assertEquals(List.of("Printing", "Sums"), cards.stream().map(CheatSheet.Card::title).toList());
        assertEquals("In BASIC, print shows words.", cards.get(0).how());
    }

    @Test
    void aCurriculumWithACardMissingInALanguageCannotBeMade() {
        Map<Language, CheatSheet> sheets = TestTasks.sheets();
        sheets.put(Language.JAVA, CheatSheet.parse("card: say\ntitle: Printing\nhow: In Java.\nshow:\nprint\n"));
        List<Project> projects = List.of(Project.parse(TestTasks.HELLO_BOT));
        assertEquals("The task \"Two lines\" uses the card \"sums\", which Java's cheat sheet does not have",
                assertThrows(IllegalArgumentException.class, () -> new Curriculum(projects, sheets)).getMessage());
        sheets.remove(Language.LISP);
        sheets.put(Language.JAVA, TestTasks.sheet(Language.JAVA));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> new Curriculum(projects, sheets)).getMessage().contains("which Lisp's cheat sheet does not have"));
    }
}
