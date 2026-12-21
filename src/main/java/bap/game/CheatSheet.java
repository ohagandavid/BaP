package bap.game;

import java.util.LinkedHashMap;
import java.util.Map;

/** A language's cheat sheet: a card for each idea the tasks use, found by the idea's key. */
public record CheatSheet(Map<String, Card> cards) {
    /** One card: what it is about, how it works in a sentence or two, and an example in other words than any task's. */
    public record Card(String title, String how, String example) {}

    /** The cheat sheet a cheat-sheet file describes: a block for each card. */
    public static CheatSheet parse(String text) {
        Map<String, Card> cards = new LinkedHashMap<>();
        for (Map<String, String> block : Blocks.parse(text)) {
            String key = Blocks.need(block, "card", "A card");
            String where = "The card \"" + key + "\"";
            cards.put(key, new Card(Blocks.need(block, "title", where), Blocks.need(block, "how", where), Blocks.need(block, "show", where)));
        }
        return new CheatSheet(cards);
    }
}
