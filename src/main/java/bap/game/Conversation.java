package bap.game;

import java.util.ArrayList;
import java.util.List;

/**
 * The chat between a player and the boss, as the boss remembers it: the last 20 messages,
 * oldest first, always starting with one of the player's, so it can be sent to Claude as is.
 */
public final class Conversation {
    /** The boss remembers the last 20 messages (10 questions and their answers). */
    public static final int REMEMBERED = 20;

    /** One message: the player's, or the boss's. */
    public record Turn(boolean fromPlayer, String text) {}

    private final List<Turn> turns = new ArrayList<>();

    /** What the boss remembers, oldest first. */
    public synchronized List<Turn> turns() {
        return List.copyOf(turns);
    }

    /** What the boss remembers followed by the player's new message: what Claude is sent. */
    public synchronized List<Turn> with(String message) {
        List<Turn> all = new ArrayList<>(turns);
        all.add(new Turn(true, message));
        return all;
    }

    /** Keeps a question and its answer, forgetting the oldest pair past the limit. */
    public synchronized void remember(String question, String answer) {
        turns.add(new Turn(true, question));
        turns.add(new Turn(false, answer));
        while (turns.size() > REMEMBERED) {
            turns.remove(0);
            turns.remove(0);
        }
    }
}
