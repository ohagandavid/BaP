package bap.boss;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * A stand-in for the Claude API on the test machine, so no test calls Claude, costs money or
 * needs a key. It answers the Messages API with a set reply and keeps every request it was
 * sent, and the Models API with yes for the model it is asked about (keeping which key asked
 * about which model), or no for a key that starts sk-ant-rejected. Set
 * {@link #down} and it answers everything with a server error, as Claude being unreachable.
 */
public final class FakeClaude {
    /** The key prefix Claude refuses. */
    public static final String REJECTED = "sk-ant-rejected-";
    private static FakeClaude instance;

    private final HttpServer server;
    private final List<String> requests = new ArrayList<>();
    private final List<String> modelChecks = new ArrayList<>();
    private volatile String reply = "Great question! What do you think the word print does with the words in the brackets?";
    private volatile boolean down;

    private FakeClaude() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", this::answer);
        server.start();
    }

    /** The one stand-in of the test run (it starts on first use). */
    public static synchronized FakeClaude get() {
        if (instance == null) {
            try {
                instance = new FakeClaude();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            Runtime.getRuntime().addShutdownHook(new Thread(() -> instance.server.stop(0)));
        }
        return instance;
    }

    public String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** Back to answering, with the usual reply, and nothing remembered. */
    public synchronized void reset() {
        requests.clear();
        modelChecks.clear();
        reply = "Great question! What do you think the word print does with the words in the brackets?";
        down = false;
    }

    public void reply(String text) {
        reply = text;
    }

    public void down() {
        down = true;
    }

    /** The bodies of the Messages API requests it was sent, oldest first. */
    public synchronized List<String> requests() {
        return List.copyOf(requests);
    }

    /** The Models API lookups it was sent, oldest first, each as "key model". */
    public synchronized List<String> modelChecks() {
        return List.copyOf(modelChecks);
    }

    private void answer(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath();
            String key = String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")).replaceFirst("^Bearer ", "");
            byte[] body = exchange.getRequestBody().readAllBytes();
            if (down) {
                send(exchange, 500, "{\"type\":\"error\",\"error\":{\"type\":\"api_error\",\"message\":\"down\"}}");
            } else if (path.startsWith("/v1/models/")) {
                String model = path.substring("/v1/models/".length());
                synchronized (this) {
                    modelChecks.add(key + " " + model);
                }
                if (key.startsWith(REJECTED)) {
                    send(exchange, 401, "{\"type\":\"error\",\"error\":{\"type\":\"authentication_error\",\"message\":\"invalid x-api-key\"}}");
                } else {
                    send(exchange, 200, "{\"type\":\"model\",\"id\":" + quote(model) + ",\"display_name\":" + quote(model) + ",\"created_at\":\"2026-01-01T00:00:00Z\"}");
                }
            } else {
                synchronized (this) {
                    requests.add(new String(body, StandardCharsets.UTF_8));
                }
                String content = reply.isEmpty() ? "[]" : "[{\"type\":\"text\",\"text\":" + quote(reply) + "}]";
                send(exchange, 200, "{\"id\":\"msg_test\",\"type\":\"message\",\"role\":\"assistant\",\"model\":\"claude-opus-5-6\","
                        + "\"content\":" + content + ",\"stop_reason\":\"end_turn\",\"stop_sequence\":null,"
                        + "\"usage\":{\"input_tokens\":10,\"output_tokens\":10}}");
            }
        }
    }

    private static String quote(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }

    private static void send(HttpExchange exchange, int status, String json) throws IOException {
        byte[] b = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, b.length);
        exchange.getResponseBody().write(b);
    }
}
