package bap.store;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.game.CheatSheet;
import bap.game.Curriculum;
import bap.game.Language;
import bap.game.Project;
import bap.game.Task;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The task files that come with BaP, held to the rules every task and card keeps. */
class TaskFilesTest {
    private static final Path FOLDER = Path.of("src/main/resources/tasks/beginner");
    private static Curriculum beginner;

    @BeforeAll
    static void load() throws IOException {
        beginner = TaskFiles.beginner();
    }

    private static List<Task> tasks() {
        return beginner.projects().stream().flatMap(p -> p.tasks().stream()).toList();
    }

    @Test
    void theBeginnerLevelHas10ProjectsOf20TasksEach200InAll() {
        assertEquals(10, beginner.projects().size());
        for (Project project : beginner.projects()) assertEquals(20, project.tasks().size(), project.name());
        assertEquals(200, beginner.total());
    }

    @Test
    void theProjectsComeInTheOrderOfTheirList() {
        assertEquals(List.of("Hello Bot", "Pet Shop Labels", "Lemonade Stand", "Theme Park Gate", "Weather Wardrobe", "Rocket Launch",
                "Piggy Bank", "Pattern Painter", "Pizza Robot", "High Score Board"), beginner.projects().stream().map(Project::name).toList());
        assertEquals("Make the robot say hello: print the words Hello, world!", beginner.at(0).orElseThrow().task().ask());
    }

    @Test
    void theListOfProjectsNamesEveryProjectFileInTheFolder() throws IOException {
        List<String> listed = Files.readAllLines(FOLDER.resolve("projects.txt"));
        try (Stream<Path> files = Files.list(FOLDER)) {
            List<String> there = files.map(f -> f.getFileName().toString())
                    .filter(name -> name.endsWith(".txt") && !name.equals("projects.txt")).sorted().toList();
            assertEquals(there, listed);
        }
    }

    @Test
    void everyTaskAndEveryProjectHasItsOwnNameAndItsOwnWords() {
        List<String> titles = tasks().stream().map(Task::title).toList();
        assertEquals(titles.size(), new HashSet<>(titles).size(), "two tasks share a title");
        List<String> asks = tasks().stream().map(Task::ask).toList();
        assertEquals(asks.size(), new HashSet<>(asks).size(), "two tasks ask the same thing in the same words");
    }

    @Test
    void aGoalHasNoCharacterThatIsAwkwardToPrintInOneOfTheLanguages() {
        for (Task task : tasks()) {
            for (String line : task.goal()) {
                assertTrue(line.matches("[^\"\\\\~%{}$;']+"), "the goal of \"" + task.title() + "\" has an awkward character: " + line);
            }
        }
    }

    @Test
    void everyLanguageHasTheSameCardsUnderTheSameTitles() {
        List<String> python = titles(Language.PYTHON);
        assertEquals(29, python.size());
        for (Language language : Language.values()) assertEquals(python, titles(language), language.label());
    }

    private static List<String> titles(Language language) {
        return beginner.sheets().get(language).cards().entrySet().stream().map(e -> e.getKey() + ": " + e.getValue().title()).toList();
    }

    @Test
    void everyCardIsShownByAtLeastOneTask() {
        Set<String> used = new HashSet<>();
        for (Task task : tasks()) used.addAll(task.uses());
        assertEquals(beginner.sheets().get(Language.PYTHON).cards().keySet(), used);
    }

    @Test
    void noLineOfACardsExampleIsLongerThan42CharactersSoItNeverWraps() {
        List<String> tooLong = new ArrayList<>();
        for (Language language : Language.values()) {
            for (CheatSheet.Card card : beginner.sheets().get(language).cards().values()) {
                card.example().lines().filter(line -> line.length() > 42).forEach(line -> tooLong.add(language.label() + ", " + card.title() + ": " + line));
            }
        }
        assertEquals(List.of(), tooLong);
    }

    @Test
    void theFirstCardStillTeachesPrintingInEachLanguagesOwnWay() {
        assertEquals("PRINT \"Hi there\"", beginner.sheets().get(Language.BASIC).cards().get("say").example());
        assertEquals("System.out.println(\"Hi there\");", beginner.sheets().get(Language.JAVA).cards().get("say").example());
        assertEquals("print(\"Hi there\")", beginner.sheets().get(Language.PYTHON).cards().get("say").example());
        assertEquals("(princ \"Hi there\")", beginner.sheets().get(Language.LISP).cards().get("say").example());
        for (Language language : Language.values()) {
            assertTrue(beginner.sheets().get(language).cards().get("say").how().startsWith("In " + language.label() + ","), language.label());
        }
    }

    @Test
    void aLevelThatDoesNotComeWithBapIsAnError() {
        IOException e = assertThrows(IOException.class, () -> TaskFiles.level("expert"));
        assertEquals("BaP is missing its file /tasks/expert/projects.txt", e.getMessage());
    }
}
