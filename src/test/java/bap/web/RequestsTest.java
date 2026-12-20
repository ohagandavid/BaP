package bap.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import org.junit.jupiter.api.Test;

class RequestsTest {
    @Test
    void aFormsFieldsAreDecoded() {
        assertEquals(Map.of("company", "Rocket Robots & Co", "hints", "on", "empty", ""),
                Requests.form("company=Rocket+Robots+%26+Co&hints=on&&empty"));
        assertEquals(Map.of(), Requests.form(""));
    }

    @Test
    void thePlayersIdIsReadFromTheirCookie() {
        assertEquals("abc", Requests.playerId("theme=dark; bap-player=abc"));
        assertNull(Requests.playerId("theme=dark"));
        assertNull(Requests.playerId(null));
    }

    @Test
    void theBrowserKeepsThePlayersIdFor365Days() {
        assertEquals(365, Requests.COOKIE_DAYS);
        assertEquals("bap-player=abc; Path=/; Max-Age=31536000; HttpOnly; SameSite=Strict", Requests.playerCookie("abc"));
    }
}
