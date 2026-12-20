package bap.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.App;
import bap.boss.FakeClaude;
import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The API over HTTP, on a server of its own with fresh data for each test. */
class ApiTest {
    private static final String KEY = "sk-ant-api03-test-key-0001";
    private static final String SAM = "firstName=Sam&company=Rocket+Robots&language=PYTHON&hints=on";
    private final HttpClient http = HttpClient.newHttpClient();
    private HttpServer server;

    @TempDir
    Path data;

    @BeforeEach
    void start() throws Exception {
        FakeClaude.get().reset();
        server = App.start(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), data, FakeClaude.get().url());
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private HttpResponse<String> send(String method, String path, String form, String cookie) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path))
                .method(method, HttpRequest.BodyPublishers.ofString(form))
                .header("Content-Type", "application/x-www-form-urlencoded");
        if (cookie != null) b.header("Cookie", cookie);
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String form) throws Exception {
        return send("POST", path, form, null);
    }

    private HttpResponse<String> state(String cookie) throws Exception {
        return send("GET", "/api/state", "", cookie);
    }

    @Test
    void aNewServerHasNoKeyAndNoPlayer() throws Exception {
        String body = state(null).body();
        assertTrue(body.startsWith("{\"hasKey\":false,\"languages\":[{\"value\":\"BASIC\",\"label\":\"BASIC\"},"), body);
        assertTrue(body.endsWith(",\"player\":null,\"office\":null}"), body);
    }

    @Test
    void aKeyClaudeRefusesOrCannotCheckIsNotKept() throws Exception {
        HttpResponse<String> refused = post("/api/key", "key=" + FakeClaude.REJECTED + "0000000000");
        assertEquals(400, refused.statusCode());
        assertEquals("{\"error\":\"Claude did not accept that key. Check it and try again.\"}", refused.body());
        FakeClaude.get().down();
        assertTrue(post("/api/key", "key=" + KEY).body().contains("could not reach Claude"));
        assertTrue(state(null).body().startsWith("{\"hasKey\":false"));
    }

    @Test
    void theKeyIsSavedOnceAndNeverSentBack() throws Exception {
        assertEquals(200, post("/api/key", "key=" + KEY).statusCode());
        String body = state(null).body();
        assertTrue(body.startsWith("{\"hasKey\":true"));
        assertFalse(body.contains(KEY));
        HttpResponse<String> again = post("/api/key", "key=" + KEY);
        assertEquals(409, again.statusCode());
        assertEquals("{\"error\":\"This BaP already has its Claude API key.\"}", again.body());
    }

    @Test
    void aKeyThatDoesNotLookLikeOneIsRefused() throws Exception {
        HttpResponse<String> refused = post("/api/key", "key=hello");
        assertEquals(400, refused.statusCode());
        assertTrue(refused.body().contains("does not look like a Claude API key"));
    }

    @Test
    void nobodySignsUpBeforeThereIsAKey() throws Exception {
        assertEquals(403, post("/api/player", SAM).statusCode());
    }

    @Test
    void aPlayerSignsUpAndIsKnownByTheirCookie() throws Exception {
        post("/api/key", "key=" + KEY);
        HttpResponse<String> signed = post("/api/player", SAM);
        assertEquals(200, signed.statusCode());
        String cookie = signed.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];
        assertTrue(signed.body().contains("\"player\":{\"firstName\":\"Sam\",\"company\":\"Rocket Robots\",\"language\":\"PYTHON\",\"languageLabel\":\"Python\",\"hints\":true}"), signed.body());
        String body = state(cookie).body();
        assertTrue(body.contains("\"task\":\"Make the robot say hello: print the words Hello, world!\""), body);
        assertTrue(body.contains("\"cheatSheet\":[{\"title\":\"Printing\""), body);
        assertTrue(body.contains("\"greeting\":\"Hi Sam!"), body);
    }

    @Test
    void aPlayerWithoutHintsIsSentNoHint() throws Exception {
        post("/api/key", "key=" + KEY);
        String body = post("/api/player", "firstName=Sam&company=Rocket+Robots&language=LISP").body();
        assertTrue(body.contains("\"hint\":null"), body);
        assertTrue(body.contains("\"hints\":false"), body);
    }

    @Test
    void aSignUpThatBreaksARuleIsRefusedWithTheReason() throws Exception {
        post("/api/key", "key=" + KEY);
        HttpResponse<String> refused = post("/api/player", "firstName=Sam+Lee&company=Rocket+Robots&language=PYTHON");
        assertEquals(400, refused.statusCode());
        assertEquals("{\"error\":\"Just your first name, please: one word, like Sam.\"}", refused.body());
    }

    @Test
    void anUnknownQuestionIsNotFound() throws Exception {
        assertEquals(404, send("GET", "/api/nothing", "", null).statusCode());
        assertEquals(404, send("POST", "/api/state", "", null).statusCode());
    }

    private String signedUp(String language) throws Exception {
        post("/api/key", "key=" + KEY);
        return post("/api/player", "firstName=Sam&company=Rocket+Robots&language=" + language)
                .headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];
    }

    private String run(String cookie, String code) throws Exception {
        return send("POST", "/api/run", "code=" + java.net.URLEncoder.encode(code, java.nio.charset.StandardCharsets.UTF_8), cookie).body();
    }

    @Test
    void nobodyRunsCodeBeforeSigningUp() throws Exception {
        assertEquals(403, send("POST", "/api/run", "code=print(1)", null).statusCode());
    }

    @Test
    void runningHelloWorldFinishesTheTaskAndIsSaved() throws Exception {
        String sam = signedUp("PYTHON");
        String body = run(sam, "print('Hello, world!')");
        assertEquals("{\"output\":\"Hello, world!\\n\",\"problem\":null,\"done\":true,\"boss\":\"Well done, Sam! The robot said hello. Task finished!\"}", body);
        assertTrue(state(sam).body().contains("\"done\":true}"), "the office remembers");
        assertTrue(run(sam, "print('Hi')").contains("\"done\":true"), "a finished task stays finished");
        assertTrue(run(sam, "print('Hello, world!')").contains("\"done\":true"), "finishing it again changes nothing");
    }

    @Test
    void aMistakeIsExplainedAndDoesNotFinishTheTask() throws Exception {
        String body = run(signedUp("PYTHON"), "print('Hello, world!'");
        assertTrue(body.contains("\"problem\":\"There is a bracket that is never closed."), body);
        assertTrue(body.contains("\"done\":false"), body);
    }

    @Test
    void emptyCodeIsNotRun() throws Exception {
        String body = run(signedUp("PYTHON"), "  \n");
        assertTrue(body.contains("\"boss\":\"Type some code in the code box first, Sam, then press Run.\""), body);
        assertTrue(send("POST", "/api/run", "", signedUp("PYTHON")).body().contains("Type some code"));
    }


    @Test
    void javaLinesAreWrappedAndTheirMistakesExplainedInJavasName() throws Exception {
        String sam = signedUp("JAVA");
        assertTrue(run(sam, "System.out.println(\"Hello, world!\");").contains("\"done\":true"));
        String body = run(sam, "System.out.prnt(\"Hi\");");
        assertTrue(body.contains("\"problem\":\"Java does not know the word prnt. Check its spelling.\""), body);
    }

    private String talk(String path, String cookie, String form) throws Exception {
        return send("POST", path, form, cookie).body();
    }

    @Test
    void nobodyTalksToTheBossBeforeSigningUpOrWithNothingToSay() throws Exception {
        assertEquals(403, send("POST", "/api/chat", "message=Hi", null).statusCode());
        assertEquals(400, send("POST", "/api/chat", "message=+", signedUp("PYTHON")).statusCode());
        assertEquals(400, send("POST", "/api/chat", "", signedUp("PYTHON")).statusCode());
    }

    @Test
    void theBossAnswersAndRemembers() throws Exception {
        String sam = signedUp("PYTHON");
        FakeClaude.get().reply("Zed is a great name!");
        assertEquals("{\"boss\":\"Zed is a great name!\"}", talk("/api/chat", sam, "message=My+robot+is+Zed"));
        talk("/api/chat", sam, "message=What+is+my+robot+called%3F");
        String second = FakeClaude.get().requests().get(1);
        assertTrue(second.contains("My robot is Zed") && second.contains("Zed is a great name!"), second);
    }

    @Test
    void helpSendsTheCodeAndWhatHappened() throws Exception {
        talk("/api/help", signedUp("PYTHON"), "code=print(Hello)&ran=SyntaxError");
        String sent = FakeClaude.get().requests().get(0);
        assertTrue(sent.contains("I pressed Help.") && sent.contains("print(Hello)") && sent.contains("SyntaxError"), sent);
    }

    @Test
    void theFinishedCodeIsNeverShown() throws Exception {
        FakeClaude.get().reply("Easy: print(\"Hello, world!\")");
        String body = talk("/api/chat", signedUp("PYTHON"), "message=Tell+me");
        assertTrue(body.contains("Nice try, Sam!") && !body.contains("print(\\\"Hello"), body);
    }

    @Test
    void anEmptyAnswerOrNoClaudeStillGetsAKindWord() throws Exception {
        String sam = signedUp("PYTHON");
        FakeClaude.get().reply("");
        assertTrue(talk("/api/chat", sam, "message=Hi").contains("Let's get back to your task, Sam."));
        FakeClaude.get().down();
        assertTrue(talk("/api/chat", sam, "message=Hi").contains("The boss is away from the desk"));
    }
}
