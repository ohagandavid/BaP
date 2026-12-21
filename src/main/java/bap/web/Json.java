package bap.web;

import java.util.List;
import java.util.stream.Collectors;

/** Just enough JSON writing for what the page is sent: strings, with null for nothing, and lists of them. */
final class Json {
    private Json() {}

    /** A JSON array of the texts as strings. */
    static String strings(List<String> texts) {
        return texts.stream().map(Json::string).collect(Collectors.joining(",", "[", "]"));
    }

    /** A JSON string of the text, or null. */
    static String string(String text) {
        if (text == null) return "null";
        StringBuilder out = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                default -> {
                    if (c < 0x20 || c == '<' || c == '>' || c == '&') out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
                }
            }
        }
        return out.append('"').toString();
    }
}
