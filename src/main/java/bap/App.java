package bap;

import bap.boss.Claude;
import bap.sandbox.Sandbox;
import bap.store.KeyStore;
import bap.store.PlayerStore;
import bap.store.TaskFiles;
import bap.web.Api;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Build a Programmer: serves the pages in src/main/resources/public, and the page's questions
 * under /api/, with the JDK's own HTTP server, so the app needs nothing beyond Java 21. The
 * Claude API key and the players' saves live in the data folder.
 */
public final class App {
    private static final Map<String, String> TYPES = Map.of(
            "html", "text/html; charset=utf-8",
            "css", "text/css; charset=utf-8",
            "js", "text/javascript; charset=utf-8",
            "svg", "image/svg+xml",
            "png", "image/png",
            "ico", "image/x-icon");

    private App() {}

    /** Starts the app on the port given as the first argument, or $PORT, or 8080, keeping its data in $BAP_DATA or ~/.bap. */
    public static void main(String[] args) throws IOException {
        run(args, System.getenv(), System.out);
    }

    /** What main does, with the environment and the output handed in, so a test can call it and stop the server. */
    static HttpServer run(String[] args, Map<String, String> env, PrintStream out) throws IOException {
        Path data = dataDir(env, System.getProperty("user.home"));
        HttpServer server = start(new InetSocketAddress(Integer.parseInt(port(args, env))), data, CLAUDE);
        out.println("BaP on http://localhost:" + server.getAddress().getPort() + "/ (data in " + data + ")");
        return server;
    }

    /** The port to serve on: the first argument, or $PORT, or 8080. */
    static String port(String[] args, Map<String, String> env) {
        return args.length > 0 ? args[0] : env.getOrDefault("PORT", "8080");
    }

    /** The data folder: $BAP_DATA, or .bap in the home folder. */
    static Path dataDir(Map<String, String> env, String home) {
        String given = env.get("BAP_DATA");
        return given != null ? Path.of(given) : Path.of(home, ".bap");
    }

    /** Where Claude is. */
    static final String CLAUDE = "https://api.anthropic.com";

    /**
     * Starts serving at the address with its data in the folder, talking to Claude at the
     * address given (the tests give a stand-in); port 0 takes a free port (the tests do), read
     * back from getAddress().
     */
    public static HttpServer start(InetSocketAddress address, Path data, String claude) throws IOException {
        KeyStore keys = new KeyStore(data);
        HttpServer server = HttpServer.create(address, 0);
        server.createContext("/", App::serve);
        server.createContext("/api/", new Api(keys, new PlayerStore(data), new Sandbox(), new Claude(claude, () -> readKey(keys)), TaskFiles.beginner())::handle);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        return server;
    }

    /** The key, read when the boss is asked something (a player can only be asking once there is one). */
    static String readKey(KeyStore keys) {
        try {
            return keys.read();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException("The Claude API key could not be read", e);
        }
    }

    private static void serve(HttpExchange exchange) throws IOException {
        // The exchange is closed whatever the answer was, and however answering ended.
        try (exchange) {
            answer(exchange);
        }
    }

    private static void answer(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        if (!method.equals("GET") && !method.equals("HEAD")) {
            send(exchange, 405, "text/plain; charset=utf-8", "Method not allowed".getBytes(StandardCharsets.UTF_8));
            return;
        }
        String path = exchange.getRequestURI().getPath();
        if (path.endsWith("/")) path += "index.html";
        // Only files under public/ are served; a path climbing out of it is simply not found.
        InputStream in = path.contains("..") ? null : App.class.getResourceAsStream("/public" + path);
        if (in == null) {
            send(exchange, 404, "text/plain; charset=utf-8", "Not found".getBytes(StandardCharsets.UTF_8));
            return;
        }
        byte[] body;
        try (in) { body = in.readAllBytes(); }
        String ext = path.substring(path.lastIndexOf('.') + 1);
        send(exchange, 200, TYPES.getOrDefault(ext, "application/octet-stream"), body);
    }

    private static void send(HttpExchange exchange, int status, String type, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", type);
        boolean head = exchange.getRequestMethod().equals("HEAD");
        exchange.sendResponseHeaders(status, head ? -1 : body.length);
        if (!head) exchange.getResponseBody().write(body);
    }
}
