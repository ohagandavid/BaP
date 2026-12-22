package bap.web;

import bap.App;
import bap.boss.FakeClaude;
import bap.game.Player;
import bap.store.PlayerStore;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/** The app on a port of its own with its data in a folder of the test's, and the requests a page would send it. */
final class ApiServer implements AutoCloseable {
    static final String KEY = "sk-ant-api03-test-key-0001";
    static final String SAM = "firstName=Sam&company=Rocket+Robots&language=PYTHON&hints=on";
    private final HttpClient http = HttpClient.newHttpClient();
    private final HttpServer server;
    private final Path data;

    ApiServer(Path data) throws IOException {
        FakeClaude.get().reset();
        this.data = data;
        this.server = App.start(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), data, FakeClaude.get().url());
    }

    @Override
    public void close() {
        server.stop(0);
    }

    HttpResponse<String> send(String method, String path, String form, String cookie) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path))
                .method(method, HttpRequest.BodyPublishers.ofString(form))
                .header("Content-Type", "application/x-www-form-urlencoded");
        if (cookie != null) b.header("Cookie", cookie);
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> post(String path, String form) throws Exception {
        return send("POST", path, form, null);
    }

    HttpResponse<String> state(String cookie) throws Exception {
        return send("GET", "/api/state", "", cookie);
    }

    /** Gives the app its key and signs Sam of Rocket Robots up in the language, without hints; gives back their cookie. */
    String signedUp(String language) throws Exception {
        post("/api/key", "key=" + KEY);
        return post("/api/player", "firstName=Sam&company=Rocket+Robots&language=" + language)
                .headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];
    }

    /** Rewrites the player's save so that they have finished this many tasks, as if they had done them. */
    void finished(String cookie, int tasks) throws IOException {
        PlayerStore players = new PlayerStore(data);
        String id = cookie.substring(cookie.indexOf('=') + 1);
        Player p = players.find(id).orElseThrow();
        players.save(id, new Player(p.firstName(), p.company(), p.language(), p.hints(), tasks, p.code()));
    }

    /** Runs the code as the task the player is on. */
    String run(String cookie, String code) throws Exception {
        return send("POST", "/api/run", "code=" + encoded(code), cookie).body();
    }

    /** Runs the code as the page showing this task would. */
    String run(String cookie, String code, String task) throws Exception {
        return send("POST", "/api/run", "code=" + encoded(code) + "&task=" + task, cookie).body();
    }

    String talk(String path, String cookie, String form) throws Exception {
        return send("POST", path, form, cookie).body();
    }

    static String encoded(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    /** What the stand-in Claude was last sent. */
    static String lastSent() {
        return FakeClaude.get().requests().get(FakeClaude.get().requests().size() - 1);
    }
}
