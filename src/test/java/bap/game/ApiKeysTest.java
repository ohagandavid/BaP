package bap.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ApiKeysTest {
    private static final String REFUSED = "That does not look like a Claude API key. A Claude API key starts with sk-ant-.";

    @Test
    void aKeyStartingSkAntIsKeptTrimmed() {
        assertEquals("sk-ant-api03-abcDEF_123-xyz", ApiKeys.check(" sk-ant-api03-abcDEF_123-xyz\n"));
    }

    @Test
    void anythingElseIsRefused() {
        assertEquals(REFUSED, assertThrows(IllegalArgumentException.class, () -> ApiKeys.check("hello")).getMessage());
        assertThrows(IllegalArgumentException.class, () -> ApiKeys.check(null));
        assertThrows(IllegalArgumentException.class, () -> ApiKeys.check("sk-ant-api03 with spaces"));
    }

    @Test
    void aKeyIsAtLeast20CharactersLong() {
        assertEquals(20, ApiKeys.MIN_LENGTH);
        assertEquals("sk-ant-" + "a".repeat(13), ApiKeys.check("sk-ant-" + "a".repeat(13)));
        assertThrows(IllegalArgumentException.class, () -> ApiKeys.check("sk-ant-" + "a".repeat(12)));
    }
}
