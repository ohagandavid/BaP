package bap.game;

/**
 * A player: their character's first name, their company, their language, whether they want
 * hints, how many tasks they have finished, and the code they last ran.
 */
public record Player(String firstName, String company, Language language, boolean hints, int done, String code) {
    /** At most 10,000 characters of the code a player last ran are kept. */
    public static final int MAX_CODE = 10_000;

    /** A new player from what the sign-up sent, every part checked, with no task finished and no code yet. */
    public static Player signUp(String firstName, String company, String language, boolean hints) {
        return new Player(Names.firstName(firstName), Names.company(company), Language.of(language), hints, 0, "");
    }

    /** The same player with one more task finished. */
    public Player finishedTask() {
        return new Player(firstName, company, language, hints, done + 1, code);
    }

    /** The same player having last run this code. */
    public Player withCode(String ran) {
        return new Player(firstName, company, language, hints, done, ran.length() > MAX_CODE ? ran.substring(0, MAX_CODE) : ran);
    }
}
