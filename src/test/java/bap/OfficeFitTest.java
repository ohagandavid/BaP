package bap;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.game.CheatSheet;
import bap.game.Curriculum;
import bap.game.Language;
import bap.game.Player;
import bap.pages.OfficePage;
import bap.pages.SignupPage;
import bap.pages.Window;
import bap.store.KeyStore;
import bap.store.PlayerStore;
import bap.store.TaskFiles;
import bap.support.BasePlaywrightTest;
import bap.support.Solutions;
import bap.support.TestApp;
import bap.support.TestUser;
import java.io.IOException;
import java.util.Comparator;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The office fits the window on every task. A sweep of all 200 tasks in all 4 languages found
 * the page built so; this keeps it so by trying, in each language, the tasks that ask the
 * most of the page: the most cheat-sheet text, the longest words in the task card, and the
 * tallest and the widest goal. Each is finished first, so the output is full and the Next
 * task button shows.
 */
class OfficeFitTest extends BasePlaywrightTest {
    /** Under the biggest task card the chat still shows 56 pixels: two lines of the boss's words. */
    private static final int LEAST_CHAT = 56;
    private static final int MOST_CARDS = 3;
    private static final int LONGEST_WORDS = 2;

    @ParameterizedTest
    @EnumSource(Language.class)
    void theTasksThatAskTheMostOfThePageStillFitTheWindow(Language language) throws IOException {
        KeyStore keys = new KeyStore(TestApp.data());
        if (!keys.has()) keys.save("sk-ant-api03-not-a-real-key-for-tests");
        Curriculum beginner = TaskFiles.beginner();
        new Window(page).open(baseUrl());
        SignupPage signup = new SignupPage(page);
        signup.firstName().fill(TestUser.name().split(" ")[0]);
        signup.company().fill("Rocket Robots");
        signup.language(language.label());
        signup.start();
        OfficePage office = new OfficePage(page);
        assertThat(office.companyName()).hasText("Rocket Robots");
        String id = context.cookies().stream().filter(c -> c.name.equals("bap-player")).findFirst().orElseThrow().value;
        PlayerStore players = new PlayerStore(TestApp.data());

        Set<Integer> heaviest = new TreeSet<>();
        heaviest.addAll(top(beginner, MOST_CARDS, place -> cardText(beginner, language, place)));
        heaviest.addAll(top(beginner, LONGEST_WORDS, place -> place.task().ask().length() + place.task().hint().length()));
        heaviest.addAll(top(beginner, 1, place -> place.task().goal().size()));
        heaviest.addAll(top(beginner, 1, place -> place.task().goal().stream().mapToInt(String::length).max().orElse(0)));
        for (int index : heaviest) {
            Curriculum.Place place = beginner.at(index).orElseThrow();
            String where = language.label() + ", " + place.project().name() + ", task " + place.taskNumber();
            Player saved = players.find(id).orElseThrow();
            players.save(id, new Player(saved.firstName(), saved.company(), saved.language(), true, index, ""));
            new Window(page).open(baseUrl());
            assertThat(office.taskTitle()).containsText(place.task().title());
            office.writeCode(Solutions.of(language, place.projectNumber(), place.taskNumber()));
            office.pressRun();
            assertThat(office.nextButton()).isVisible();
            assertFalse(new Window(page).scrolls(), where + ": the page scrolls");
            assertEquals(0, office.cheatSheetHidden(), where + ": pixels of the cheat sheet out of sight");
            assertFalse(office.cardCodeCutOff(), where + ": a line of a card's example is cut off");
            assertFalse(office.goalCutOff(), where + ": some of the goal is out of sight");
            assertTrue(office.chatHeight() >= LEAST_CHAT, where + ": the chat is only " + office.chatHeight() + " pixels tall");
        }
    }

    /** The tasks, counted from 0, that score highest on a measure of how much room they need. */
    private static Set<Integer> top(Curriculum beginner, int howMany, ToIntFunction<Curriculum.Place> size) {
        Set<Integer> top = new TreeSet<>();
        IntStream.range(0, beginner.total()).boxed()
                .sorted(Comparator.comparingInt((Integer i) -> size.applyAsInt(beginner.at(i).orElseThrow())).reversed())
                .limit(howMany).forEach(top::add);
        return top;
    }

    /** Roughly how tall a task's cards are, in pixels: lines of example, lines of words, and the card around them. */
    private static int cardText(Curriculum beginner, Language language, Curriculum.Place place) {
        int height = 0;
        for (CheatSheet.Card card : beginner.cards(language, place.task())) {
            height += 18 * (int) card.example().lines().count() + 20 * (card.how().length() / 45 + 1) + 50;
        }
        return height;
    }
}
