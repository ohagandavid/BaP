package bap.game;

import java.util.regex.Pattern;

/** What a player may call their character and their company. */
public final class Names {
    /** A first name is one word of at most 20 letters (a hyphen or an apostrophe may join two parts). */
    public static final int FIRST_NAME_MAX = 20;
    /** A company name is at most 40 characters. */
    public static final int COMPANY_MAX = 40;
    private static final Pattern FIRST_NAME = Pattern.compile("\\p{L}+(?:['-]\\p{L}+)*");

    private Names() {}

    /** The first name, trimmed, or an error that says what to write instead. */
    public static String firstName(String given) {
        String name = given == null ? "" : given.strip();
        if (name.isEmpty()) throw new IllegalArgumentException("What is your first name?");
        if (!FIRST_NAME.matcher(name).matches()) throw new IllegalArgumentException("Just your first name, please: one word, like Sam.");
        if (name.length() > FIRST_NAME_MAX) throw new IllegalArgumentException("That name is too long for the name badge. Try a shorter one.");
        return name;
    }

    /** The company name, trimmed, or an error that says what to write instead. */
    public static String company(String given) {
        String name = given == null ? "" : given.strip();
        if (name.isEmpty()) throw new IllegalArgumentException("Every company needs a name. What is yours called?");
        if (name.length() > COMPANY_MAX) throw new IllegalArgumentException("That name is too long for the sign on the door. Try a shorter one.");
        return name;
    }
}
