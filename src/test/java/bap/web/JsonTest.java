package bap.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class JsonTest {
    @Test
    void nothingIsNull() {
        assertEquals("null", Json.string(null));
    }

    @Test
    void quotesBackslashesAndNewlinesAreEscaped() {
        assertEquals("\"say \\\"hi\\\"\\\\n\\n\"", Json.string("say \"hi\"\\n\n"));
    }

    @Test
    void controlCharactersAndMarkupAreWrittenAsCodes() {
        assertEquals("\"\\u0009\\u003cb\\u003e \\u0026 Zoë\"", Json.string("\t<b> & Zoë"));
    }
}
