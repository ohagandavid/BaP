package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class ProjectTest {
    @Test
    void aProjectFileIsTheProjectsBlockThenABlockForEachTask() {
        Project project = Project.parse(TestTasks.HELLO_BOT);
        assertEquals("Hello Bot", project.name());
        assertEquals("your own company", project.customer());
        assertEquals("Teach Bolt to talk.", project.brief());
        assertEquals("printing words; sums", project.ideas());
        assertEquals(List.of("Say hello", "Two lines"), project.tasks().stream().map(Task::title).toList());
        assertEquals(List.of("Hello", "42"), project.tasks().get(1).goal());
    }

    @Test
    void aProjectWithoutATaskOrWithAPartMissingIsRefused() {
        assertEquals("A project file needs the project's block and at least one task",
                assertThrows(IllegalArgumentException.class, () -> Project.parse("project: Empty\ncustomer: nobody\n")).getMessage());
        assertEquals("The project \"Hello Bot\" has no \"customer:\"",
                assertThrows(IllegalArgumentException.class, () -> Project.parse(TestTasks.HELLO_BOT.replace("customer: your own company\n", ""))).getMessage());
        assertEquals("A project has no \"project:\"",
                assertThrows(IllegalArgumentException.class, () -> Project.parse(TestTasks.HELLO_BOT.replace("project: Hello Bot\n", ""))).getMessage());
    }
}
