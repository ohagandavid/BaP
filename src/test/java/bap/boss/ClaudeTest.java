package bap.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.game.Conversation.Turn;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Claude through the SDK, against the stand-in: what is sent and what comes back. */
class ClaudeTest {
    private final FakeClaude fake = FakeClaude.get();
    private final Claude claude = new Claude(fake.url(), () -> "sk-ant-api03-test-key-0001");

    @BeforeEach
    void reset() {
        fake.reset();
    }

    @Test
    void theBossRunsOnClaudeOpus56WithShortAnswersAndAMinuteToAnswer() {
        assertEquals("claude-opus-5-6", Claude.MODEL);
        assertEquals(1024, Claude.MAX_TOKENS);
        assertEquals(Duration.ofSeconds(60), Claude.TIMEOUT);
    }

    @Test
    void theConversationAndInstructionsAreSentAndTheAnswerComesBack() throws Exception {
        fake.reply("What do you think print does?");
        Optional<String> answer = claude.answer("Be the boss.", List.of(new Turn(true, "Hi"), new Turn(false, "Hello!"), new Turn(true, "Help")));
        assertEquals(Optional.of("What do you think print does?"), answer);
        String sent = fake.requests().get(0);
        assertTrue(sent.contains("\"model\":\"claude-opus-5-6\""), sent);
        assertTrue(sent.contains("\"max_tokens\":" + Claude.MAX_TOKENS), sent);
        assertTrue(sent.contains("\"system\":\"Be the boss.\""), sent);
        assertTrue(sent.contains("\"fallbacks\":\"default\""), sent);
        assertTrue(sent.contains("\"effort\":\"medium\""), sent);
        assertTrue(sent.indexOf("\"Hi\"") < sent.indexOf("\"Hello!\"") && sent.indexOf("\"Hello!\"") < sent.indexOf("\"Help\""), sent);
        assertTrue(sent.contains("\"role\":\"assistant\""), sent);
    }

    @Test
    void anAnswerWithNothingInItIsEmpty() throws Exception {
        fake.reply("");
        assertEquals(Optional.empty(), claude.answer("x", List.of(new Turn(true, "Hi"))));
    }

    @Test
    void claudeOutOfReachIsAnError() {
        fake.down();
        assertThrows(IOException.class, () -> claude.answer("x", List.of(new Turn(true, "Hi"))));
    }

    @Test
    void aKeyIsCheckedAgainstTheBosssModel() {
        claude.accepts("sk-ant-api03-good");
        assertEquals(List.of("sk-ant-api03-good claude-opus-5-6"), fake.modelChecks());
    }

    @Test
    void claudeSaysWhetherItAcceptsAKey() {
        assertEquals(Optional.of(true), claude.accepts("sk-ant-api03-good"));
        assertEquals(Optional.of(false), claude.accepts(FakeClaude.REJECTED + "x"));
        fake.down();
        assertEquals(Optional.empty(), claude.accepts("sk-ant-api03-good"));
    }
}
