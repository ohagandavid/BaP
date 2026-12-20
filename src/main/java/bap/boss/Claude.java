package bap.boss;

import bap.game.Conversation.Turn;
import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.PermissionDeniedException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaTextBlock;
import com.anthropic.models.beta.messages.MessageCreateParams;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Claude, through Anthropic's Java SDK: the boss's answers, and whether Claude accepts a key.
 * Requests go to the Messages API with the server-side refusal fallback switched on, so an
 * answer Claude's safety filters decline is tried again on a suitable model.
 */
public final class Claude {
    /** The model the boss runs on. */
    public static final String MODEL = "claude-opus-5-5";
    /** An answer may be at most 1,024 tokens; the instructions ask for 2 to 4 sentences. */
    public static final long MAX_TOKENS = 1024;
    /** A request to Claude gives up after 60 seconds. */
    public static final Duration TIMEOUT = Duration.ofSeconds(60);

    private final String baseUrl;
    private final Supplier<String> key;

    /** Claude at this address (https://api.anthropic.com, or a stand-in in the tests), with the server's key. */
    public Claude(String baseUrl, Supplier<String> key) {
        this.baseUrl = baseUrl;
        this.key = key;
    }

    private AnthropicClient client(String apiKey) {
        return AnthropicOkHttpClient.builder().baseUrl(baseUrl).apiKey(apiKey).timeout(TIMEOUT).build();
    }

    /** Claude's answer to the conversation, or empty when Claude says nothing; an error when Claude cannot be reached. */
    public Optional<String> answer(String instructions, List<Turn> conversation) throws IOException {
        MessageCreateParams.Builder params = MessageCreateParams.builder()
                .model(MODEL)
                .maxTokens(MAX_TOKENS)
                .system(instructions)
                .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.MEDIUM).build())
                .fallbacksDefault()
                .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01);
        for (Turn t : conversation) {
            if (t.fromPlayer()) params.addUserMessage(t.text());
            else params.addAssistantMessage(t.text());
        }
        AnthropicClient client = client(key.get());
        try {
            String text = client.beta().messages().create(params.build()).content().stream()
                    .flatMap(b -> b.text().stream()).map(BetaTextBlock::text)
                    .collect(Collectors.joining("\n")).strip();
            return text.isEmpty() ? Optional.empty() : Optional.of(text);
        } catch (AnthropicException e) {
            throw new IOException("Claude could not be reached", e);
        } finally {
            client.close();
        }
    }

    /** Whether Claude accepts the key: yes, no, or empty when Claude could not be asked. */
    public Optional<Boolean> accepts(String apiKey) {
        AnthropicClient client = client(apiKey);
        try {
            client.models().retrieve(MODEL);
            return Optional.of(true);
        } catch (UnauthorizedException | PermissionDeniedException e) {
            return Optional.of(false);
        } catch (AnthropicException e) {
            return Optional.empty();
        } finally {
            client.close();
        }
    }
}
