package bap.game;

import java.util.List;

/** The languages a player can write in. */
public enum Language {
    BASIC("BASIC"),
    JAVA("Java"),
    PYTHON("Python"),
    LISP("Lisp");

    private final String label;

    Language(String label) {
        this.label = label;
    }

    /** The name a player reads, such as Python. */
    public String label() {
        return label;
    }

    /** The languages in the order the sign-up offers them. */
    public static List<Language> offered() {
        return List.of(values());
    }

    /** The language of a form's value, such as PYTHON; anything else is not a language. */
    public static Language of(String value) {
        for (Language l : values()) {
            if (l.name().equals(value)) return l;
        }
        throw new IllegalArgumentException("Pick one of the languages.");
    }
}
