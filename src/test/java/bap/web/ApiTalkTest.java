package bap.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.boss.FakeClaude;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Talking with the boss through the API: what Claude is told, and what of its answer the player sees. */
class ApiTalkTest {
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
    void nobodyTalksToTheBossBeforeSigningUpOrWithNothingToSay() throws Exception {
        assertEquals(403, api.send("POST", "/api/chat", "message=Hi", null).statusCode());
        assertEquals(403, api.send("POST", "/api/help", "code=print(1)", null).statusCode());
        assertEquals(400, api.send("POST", "/api/chat", "message=+", api.signedUp("PYTHON")).statusCode());
        assertEquals(400, api.send("POST", "/api/chat", "", api.signedUp("PYTHON")).statusCode());
    }

    @Test
    void theBossAnswersAndRemembers() throws Exception {
        String sam = api.signedUp("PYTHON");
        FakeClaude.get().reply("Zed is a great name!");
        assertEquals("{\"boss\":\"Zed is a great name!\"}", api.talk("/api/chat", sam, "message=My+robot+is+Zed"));
        api.talk("/api/chat", sam, "message=What+is+my+robot+called%3F");
        String second = FakeClaude.get().requests().get(1);
        assertTrue(second.contains("My robot is Zed") && second.contains("Zed is a great name!"), second);
    }

    @Test
    void helpSendsTheTaskTheCodeAndWhatHappened() throws Exception {
        api.talk("/api/help", api.signedUp("PYTHON"), "code=print(Hello)&ran=SyntaxError");
        String sent = ApiServer.lastSent();
        assertTrue(sent.contains("I pressed Help. My task: Say hello: Make the robot say hello") && sent.contains("print(Hello)") && sent.contains("SyntaxError"), sent);
    }

    @Test
    void theBossIsToldTheProjectAndTheTaskThePageShows() throws Exception {
        String sam = api.signedUp("PYTHON");
        api.finished(sam, 26);
        api.talk("/api/chat", sam, "message=Hi");
        String sent = ApiServer.lastSent();
        assertTrue(sent.contains("Their project: Pet Shop Labels, for Paws and Claws, the pet shop. Their current task (7 of 20), \\\"A box for the answer\\\""), sent);
        assertTrue(sent.contains("Total: 8") && sent.contains("To finish it their code must use a variable and let the computer do the sum."), sent);
        api.talk("/api/help", sam, "code=cats+%3D+3&task=25");
        assertTrue(ApiServer.lastSent().contains("My task: Adding boxes: With"), "the task just finished, still on the page");
    }

    @Test
    void theFinishedCodeOfTheTaskInHandIsNeverShown() throws Exception {
        String sam = api.signedUp("PYTHON");
        FakeClaude.get().reply("Easy: print(\"Hello, world!\")");
        String body = api.talk("/api/chat", sam, "message=Tell+me");
        assertTrue(body.contains("I won't write it for you, Sam") && !body.contains("print(\\\"Hello"), body);
        api.finished(sam, 1);
        FakeClaude.get().reply("Sure! Type print(\"I am Bolt\") and press Run.");
        body = api.talk("/api/chat", sam, "message=Tell+me");
        assertTrue(body.contains("I won't write it for you, Sam") && !body.contains("I am Bolt"), body);
        FakeClaude.get().reply("Sure! Type print(\"Hello, world!\") and press Run.");
        assertTrue(api.talk("/api/chat", sam, "message=And+the+last+one%3F").contains("print(\\\"Hello, world!\\\")"), "the words of a task already finished give nothing away");
    }

    @Test
    void aPlayerWithNoTaskLeftHasNothingThatCanBeGivenAway() throws Exception {
        String sam = api.signedUp("PYTHON");
        api.finished(sam, 200);
        FakeClaude.get().reply("Try this:\nx = 1\nprint(x + 1)");
        assertEquals("{\"boss\":\"Try this:\\nx = 1\\nprint(x + 1)\"}", api.talk("/api/chat", sam, "message=Show+me+something"));
        assertTrue(ApiServer.lastSent().contains("has finished every beginner project"));
        api.talk("/api/help", sam, "code=print(1)");
        assertTrue(ApiServer.lastSent().contains("My task: (I have finished every task.)"));
    }

    @Test
    void anEmptyAnswerOrNoClaudeStillGetsAKindWord() throws Exception {
        String sam = api.signedUp("PYTHON");
        FakeClaude.get().reply("");
        assertTrue(api.talk("/api/chat", sam, "message=Hi").contains("Let's get back to your task, Sam."));
        FakeClaude.get().down();
        assertTrue(api.talk("/api/chat", sam, "message=Hi").contains("The boss is away from the desk"));
    }
}
