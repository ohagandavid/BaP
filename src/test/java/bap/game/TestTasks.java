package bap.game;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** A tiny curriculum for the tests of the rules: two projects, three tasks, two cards in every language. */
final class TestTasks {
    static final String HELLO_BOT = """
            project: Hello Bot
            customer: your own company
            brief: Teach Bolt to talk.
            ideas: printing words; sums

            task: Say hello
            ask: Make the robot say `Hello`
            hint: Words go inside quote marks.
            uses: say
            goal:
            Hello

            task: Two lines
            ask: Say hello, then print the answer to 12 + 30.
            hint: Two prints.
            uses: say sums
            needs: sum
            goal:
            Hello
            42
            """;
    static final String PET_SHOP = """
            project: Pet Shop Labels
            customer: Paws and Claws, the pet shop
            brief: The shop wants labels.
            ideas: variables

            task: A box for a number
            ask: Put 3 in `cats` and print it.
            hint: Fill the box first.
            uses: sums
            needs: variable
            goal:
            3
            """;

    private TestTasks() {}

    /** A cheat sheet with the two cards the test tasks use, in the language's name. */
    static CheatSheet sheet(Language language) {
        return CheatSheet.parse("card: say\ntitle: Printing\nhow: In " + language.label() + ", print shows words.\nshow:\nprint(\"Hi there\")\n\n"
                + "card: sums\ntitle: Sums\nhow: Leave out the quote marks.\nshow:\nprint(2 + 3)\n");
    }

    static Map<Language, CheatSheet> sheets() {
        Map<Language, CheatSheet> sheets = new EnumMap<>(Language.class);
        for (Language language : Language.values()) sheets.put(language, sheet(language));
        return sheets;
    }

    /** Hello Bot (2 tasks), then Pet Shop Labels (1 task). */
    static Curriculum small() {
        return new Curriculum(List.of(Project.parse(HELLO_BOT), Project.parse(PET_SHOP)), sheets());
    }

    static Player sam(int done) {
        return new Player("Sam", "Rocket Robots", Language.PYTHON, true, done, "");
    }
}
