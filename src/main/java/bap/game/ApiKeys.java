package bap.game;

import java.util.regex.Pattern;

/** Whether a Claude API key looks like one. Whether Claude accepts it is checked when the boss first uses it. */
public final class ApiKeys {
    /** Every Claude API key starts with this. */
    public static final String PREFIX = "sk-ant-";
    /** A key is at least 20 characters, the prefix included. */
    public static final int MIN_LENGTH = 20;
    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_-]+");

    private ApiKeys() {}

    /** The key, trimmed, or an error the person setting up can act on. */
    public static String check(String given) {
        String key = given == null ? "" : given.strip();
        if (!key.startsWith(PREFIX) || key.length() < MIN_LENGTH || !KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("That does not look like a Claude API key. A Claude API key starts with " + PREFIX + ".");
        }
        return key;
    }
}
