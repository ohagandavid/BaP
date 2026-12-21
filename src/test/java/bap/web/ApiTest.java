package bap.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.boss.FakeClaude;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The API over HTTP, on a server of its own with fresh data for each test: the key, signing up, and the state. */
class ApiTest {
    private static final String KEY = ApiServer.KEY;
    private ApiServer api;

    @TempDir
    Path data;

    @BeforeEach
    void start() throws Exception {
        api = new ApiServer(data);
    }

    @AfterEach
    void stop() {
        api.close();
    }

    @Test
    void aNewServerHasNoKeyAndNoPlayer() throws Exception {
        String body = api.state(null).body();
        assertTrue(body.startsWith("{\"hasKey\":false,\"languages\":[{\"value\":\"BASIC\",\"label\":\"BASIC\"},"), body);
        assertTrue(body.endsWith(",\"player\":null,\"office\":null}"), body);
    }

    @Test
    void aKeyClaudeRefusesOrCannotCheckIsNotKept() throws Exception {
        HttpResponse<String> refused = api.post("/api/key", "key=" + FakeClaude.REJECTED + "0000000000");
        assertEquals(400, refused.statusCode());
        assertEquals("{\"error\":\"Claude did not accept that key. Check it and try again.\"}", refused.body());
        FakeClaude.get().down();
        assertTrue(api.post("/api/key", "key=" + KEY).body().contains("could not reach Claude"));
        assertTrue(api.state(null).body().startsWith("{\"hasKey\":false"));
    }

    @Test
    void theKeyIsSavedOnceAndNeverSentBack() throws Exception {
        assertEquals(200, api.post("/api/key", "key=" + KEY).statusCode());
        String body = api.state(null).body();
        assertTrue(body.startsWith("{\"hasKey\":true"));
        assertFalse(body.contains(KEY));
        HttpResponse<String> again = api.post("/api/key", "key=" + KEY);
        assertEquals(409, again.statusCode());
        assertEquals("{\"error\":\"This BaP already has its Claude API key.\"}", again.body());
    }

    @Test
    void aKeyThatDoesNotLookLikeOneIsRefused() throws Exception {
        HttpResponse<String> refused = api.post("/api/key", "key=hello");
        assertEquals(400, refused.statusCode());
        assertTrue(refused.body().contains("does not look like a Claude API key"));
    }

    @Test
    void nobodySignsUpBeforeThereIsAKey() throws Exception {
        assertEquals(403, api.post("/api/player", ApiServer.SAM).statusCode());
    }

    @Test
    void aPlayerSignsUpAndIsKnownByTheirCookie() throws Exception {
        api.post("/api/key", "key=" + KEY);
        HttpResponse<String> signed = api.post("/api/player", ApiServer.SAM);
        assertEquals(200, signed.statusCode());
        String cookie = signed.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];
        assertTrue(signed.body().contains("\"player\":{\"firstName\":\"Sam\",\"company\":\"Rocket Robots\",\"language\":\"PYTHON\",\"languageLabel\":\"Python\",\"hints\":true,\"code\":\"\"}"), signed.body());
        assertEquals(signed.body(), api.state(cookie).body());
    }

    @Test
    void theOfficeSaysWhereThePlayerIsWhatIsAskedTheGoalAndTheCards() throws Exception {
        api.post("/api/key", "key=" + KEY);
        String body = api.post("/api/player", ApiServer.SAM).body();
        assertTrue(body.contains("\"office\":{\"where\":\"Project 1 of 10 · Hello Bot\",\"title\":\"Task 1 of 20 · Say hello\",\"index\":0,"
                + "\"ask\":\"Make the robot say hello: print the words Hello, world!\",\"hint\":\"Hint: Words you want to show go inside quote marks.\","
                + "\"goal\":[\"Hello, world!\"],\"cheatSheet\":[{\"title\":\"Printing\",\"how\":\"In Python, print shows words on the screen."), body);
        assertTrue(body.contains("\"example\":\"print(\\\"Hi there\\\")\"}],\"greeting\":\"Hi Sam! Welcome to Rocket Robots."), body);
        assertTrue(body.contains("\"news\":\"A new project, Sam! Hello Bot is for your own company."), body);
        assertTrue(body.endsWith("\"helpLine\":\"What part of the task is tricky, Sam? Tell me and we'll work it out together.\",\"finished\":false}}"), body);
    }

    @Test
    void aPlayerWithoutHintsIsSentNoHint() throws Exception {
        api.post("/api/key", "key=" + KEY);
        String body = api.post("/api/player", "firstName=Sam&company=Rocket+Robots&language=LISP").body();
        assertTrue(body.contains("\"hint\":null"), body);
        assertTrue(body.contains("\"hints\":false"), body);
    }

    @Test
    void aSignUpThatBreaksARuleIsRefusedWithTheReason() throws Exception {
        api.post("/api/key", "key=" + KEY);
        HttpResponse<String> refused = api.post("/api/player", "firstName=Sam+Lee&company=Rocket+Robots&language=PYTHON");
        assertEquals(400, refused.statusCode());
        assertEquals("{\"error\":\"Just your first name, please: one word, like Sam.\"}", refused.body());
    }

    @Test
    void anUnknownQuestionIsNotFound() throws Exception {
        assertEquals(404, api.send("GET", "/api/nothing", "", null).statusCode());
        assertEquals(404, api.send("POST", "/api/state", "", null).statusCode());
    }

    @Test
    void aPlayerWhoHasFinishedEveryTaskIsSentTheClosingWordsAndNoGoal() throws Exception {
        String sam = api.signedUp("PYTHON");
        api.finished(sam, 200);
        String body = api.state(sam).body();
        assertTrue(body.contains("\"where\":\"Beginner level\",\"title\":\"All 10 beginner projects finished!\",\"index\":200,"
                + "\"ask\":\"You have finished all 10 beginner projects, Sam: 200 tasks!"), body);
        assertTrue(body.contains("\"hint\":null,\"goal\":[],\"cheatSheet\":[],"), body);
        assertTrue(body.endsWith("\"finished\":true}}"), body);
    }
}
