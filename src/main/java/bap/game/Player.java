package bap.game;

/**
 * A player: their character's first name, their company, their language, whether they want
 * hints, and whether they have finished their first task.
 */
public record Player(String firstName, String company, Language language, boolean hints, boolean firstTaskDone) {
    /** A new player from what the sign-up sent, every part checked, with no task finished yet. */
    public static Player signUp(String firstName, String company, String language, boolean hints) {
        return new Player(Names.firstName(firstName), Names.company(company), Language.of(language), hints, false);
    }

    /** The same player with their first task finished. */
    public Player finishedFirstTask() {
        return new Player(firstName, company, language, hints, true);
    }
}
