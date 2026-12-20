package bap.game;

/** A player: their character's first name, their company, their language and whether they want hints. */
public record Player(String firstName, String company, Language language, boolean hints) {
    /** A player from what the sign-up sent, every part checked. */
    public static Player signUp(String firstName, String company, String language, boolean hints) {
        return new Player(Names.firstName(firstName), Names.company(company), Language.of(language), hints);
    }
}
