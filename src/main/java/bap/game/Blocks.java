package bap.game;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads BaP's own plain-text files, the tasks and the cheat sheets. A file is blocks parted
 * by blank lines; a block is "key: value" lines; and a key with nothing after its colon
 * takes the lines below it, as they are, up to the blank line (a task's goal, a card's
 * example).
 */
public final class Blocks {
    private Blocks() {}

    /** The blocks of the text, in order, each a map from its keys to their values. */
    public static List<Map<String, String>> parse(String text) {
        List<Map<String, String>> blocks = new ArrayList<>();
        Map<String, String> block = null;
        String open = null;
        for (String line : text.lines().toList()) {
            if (line.isBlank()) {
                block = null;
                open = null;
                continue;
            }
            if (block == null) {
                block = new LinkedHashMap<>();
                blocks.add(block);
            }
            if (open != null) {
                block.merge(open, line, (above, below) -> above + "\n" + below);
                continue;
            }
            int colon = line.indexOf(':');
            if (colon < 0) throw new IllegalArgumentException("Not a \"key: value\" line: " + line);
            String value = line.substring(colon + 1).strip();
            if (value.isEmpty()) open = line.substring(0, colon).strip();
            else block.put(line.substring(0, colon).strip(), value);
        }
        return blocks;
    }

    /** The value of a key that a block must have, or an error naming what is missing from where. */
    public static String need(Map<String, String> block, String key, String where) {
        String value = block.get(key);
        if (value == null) throw new IllegalArgumentException(where + " has no \"" + key + ":\"");
        return value;
    }
}
