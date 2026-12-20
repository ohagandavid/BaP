package bap.web;

import bap.game.Check;
import bap.game.Explain;
import bap.game.Language;
import bap.game.Office;
import bap.game.Player;
import bap.store.KeyStore;
import bap.sandbox.Run;
import bap.sandbox.Sandbox;
import bap.store.PlayerStore;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * What the page asks the server, under /api/: the state it should show (GET state), the
 * Claude API key (POST key, once), a new player (POST player) and a run of the player's
 * code (POST run). Rules live in bap.game; running code in bap.sandbox.
 */
public final class Api {
    private final KeyStore keys;
    private final PlayerStore players;
    private final Sandbox sandbox;

    public Api(KeyStore keys, PlayerStore players, Sandbox sandbox) {
        this.keys = keys;
        this.players = players;
        this.sandbox = sandbox;
    }

    /** Answers one request to /api/... and closes it. */
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String route = exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath();
            String id = Requests.playerId(exchange.getRequestHeaders().getFirst("Cookie"));
            switch (route) {
                case "GET /api/state" -> sendState(exchange, players.find(id));
                case "POST /api/run" -> run(exchange, id, Requests.form(body(exchange)));
                case "POST /api/key" -> saveKey(exchange, Requests.form(body(exchange)));
                case "POST /api/player" -> signUp(exchange, Requests.form(body(exchange)));
                default -> send(exchange, 404, error("Not found"));
            }
        }
    }

    private void saveKey(HttpExchange exchange, Map<String, String> form) throws IOException {
        // Once a key is set, changing it is for whoever runs the server, not any player.
        if (keys.has()) {
            send(exchange, 409, error("This BaP already has its Claude API key."));
            return;
        }
        try {
            keys.save(form.get("key"));
        } catch (IllegalArgumentException e) {
            send(exchange, 400, error(e.getMessage()));
            return;
        }
        send(exchange, 200, "{\"hasKey\":true}");
    }

    private void signUp(HttpExchange exchange, Map<String, String> form) throws IOException {
        if (!keys.has()) {
            send(exchange, 403, error("BaP needs its Claude API key first."));
            return;
        }
        Player player;
        try {
            player = Player.signUp(form.get("firstName"), form.get("company"), form.get("language"), "on".equals(form.get("hints")));
        } catch (IllegalArgumentException e) {
            send(exchange, 400, error(e.getMessage()));
            return;
        }
        exchange.getResponseHeaders().add("Set-Cookie", Requests.playerCookie(players.add(player)));
        sendState(exchange, Optional.of(player));
    }

    private void run(HttpExchange exchange, String id, Map<String, String> form) throws IOException {
        Optional<Player> found = players.find(id);
        if (found.isEmpty()) {
            send(exchange, 403, error("Sign up first."));
            return;
        }
        Player player = found.get();
        String code = form.getOrDefault("code", "");
        if (code.isBlank()) {
            send(exchange, 200, ran("", null, player.firstTaskDone(), Office.typeFirst(player)));
            return;
        }
        if (!sandbox.runs(player.language())) {
            send(exchange, 200, ran("", null, player.firstTaskDone(), Office.comingSoon(player)));
            return;
        }
        Run run = sandbox.run(player.language(), code);
        String problem = Explain.run(run.errors(), run.exitCode(), Sandbox.SECONDS);
        Check check = Check.firstTask(run.output());
        if (problem == null && check == Check.DONE && !player.firstTaskDone()) {
            player = player.finishedFirstTask();
            players.save(id, player);
        }
        send(exchange, 200, ran(run.output(), problem, player.firstTaskDone(), Office.afterRun(player, check, problem != null)));
    }

    private static String ran(String output, String problem, boolean done, String boss) {
        return "{\"output\":" + Json.string(output) + ",\"problem\":" + Json.string(problem)
                + ",\"done\":" + done + ",\"boss\":" + Json.string(boss) + "}";
    }

    private void sendState(HttpExchange exchange, Optional<Player> player) throws IOException {
        String languages = Language.offered().stream()
                .map(l -> "{\"value\":" + Json.string(l.name()) + ",\"label\":" + Json.string(l.label()) + "}")
                .collect(Collectors.joining(",", "[", "]"));
        send(exchange, 200, "{\"hasKey\":" + keys.has() + ",\"languages\":" + languages
                + ",\"player\":" + player.map(Api::player).orElse("null")
                + ",\"office\":" + player.map(p -> office(Office.of(p))).orElse("null") + "}");
    }

    private static String player(Player p) {
        return "{\"firstName\":" + Json.string(p.firstName()) + ",\"company\":" + Json.string(p.company())
                + ",\"language\":" + Json.string(p.language().name()) + ",\"languageLabel\":" + Json.string(p.language().label())
                + ",\"hints\":" + p.hints() + "}";
    }

    private static String office(Office o) {
        String sheet = o.cheatSheet().stream()
                .map(e -> "{\"title\":" + Json.string(e.title()) + ",\"how\":" + Json.string(e.how()) + ",\"example\":" + Json.string(e.example()) + "}")
                .collect(Collectors.joining(",", "[", "]"));
        return "{\"task\":" + Json.string(o.task()) + ",\"hint\":" + Json.string(o.hint()) + ",\"cheatSheet\":" + sheet
                + ",\"greeting\":" + Json.string(o.greeting()) + ",\"helpLine\":" + Json.string(o.helpLine()) + ",\"done\":" + o.done() + "}";
    }

    private static String error(String message) {
        return "{\"error\":" + Json.string(message) + "}";
    }

    private static String body(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void send(HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
    }
}
