package bap.web;

import bap.boss.Claude;
import bap.game.ApiKeys;
import bap.game.BossTalk;
import bap.game.Check;
import bap.game.Conversation;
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
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * What the page asks the server, under /api/: the state it should show (GET state), the
 * Claude API key (POST key, once), a new player (POST player) and a run of the player's
 * code (POST run), and talk with the boss (POST chat, POST help). Rules live in bap.game;
 * running code in bap.sandbox; Claude in bap.boss.
 */
public final class Api {
    private final KeyStore keys;
    private final PlayerStore players;
    private final Sandbox sandbox;
    private final Claude claude;
    /** Each player's chat with the boss, by player id, kept while the server runs. */
    private final Map<String, Conversation> chats = new ConcurrentHashMap<>();

    public Api(KeyStore keys, PlayerStore players, Sandbox sandbox, Claude claude) {
        this.keys = keys;
        this.players = players;
        this.sandbox = sandbox;
        this.claude = claude;
    }

    /** Answers one request to /api/... and closes it. */
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String route = exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath();
            String id = Requests.playerId(exchange.getRequestHeaders().getFirst("Cookie"));
            switch (route) {
                case "GET /api/state" -> sendState(exchange, players.find(id));
                case "POST /api/run" -> run(exchange, id, Requests.form(body(exchange)));
                case "POST /api/chat" -> {
                    Map<String, String> form = Requests.form(body(exchange));
                    talk(exchange, id, form.getOrDefault("message", ""));
                }
                case "POST /api/help" -> {
                    Map<String, String> form = Requests.form(body(exchange));
                    talk(exchange, id, BossTalk.help(form.get("code"), form.get("ran")));
                }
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
        String key;
        try {
            key = ApiKeys.check(form.get("key"));
        } catch (IllegalArgumentException e) {
            send(exchange, 400, error(e.getMessage()));
            return;
        }
        Optional<Boolean> accepted = claude.accepts(key);
        if (accepted.isEmpty()) {
            send(exchange, 400, error("BaP could not reach Claude to check the key. Check the internet connection and try again."));
            return;
        }
        if (!accepted.get()) {
            send(exchange, 400, error("Claude did not accept that key. Check it and try again."));
            return;
        }
        keys.save(key);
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
        Run run = sandbox.run(player.language(), code);
        String problem = Explain.run(player.language(), run.errors(), run.exitCode(), Sandbox.SECONDS);
        Check check = Check.firstTask(run.output());
        if (problem == null && check == Check.DONE && !player.firstTaskDone()) {
            player = player.finishedFirstTask();
            players.save(id, player);
        }
        send(exchange, 200, ran(run.output(), problem, player.firstTaskDone(), Office.afterRun(player, check, problem != null)));
    }

    /**
     * Sends the boss the player's message (Help's says more than the chat shows) and answers
     * with what the boss says. An answer that would give
     * away the finished code is never shown: a hint takes its place.
     */
    private void talk(HttpExchange exchange, String id, String message) throws IOException {
        Optional<Player> found = players.find(id);
        if (found.isEmpty()) {
            send(exchange, 403, error("Sign up first."));
            return;
        }
        Player player = found.get();
        if (message.isBlank()) {
            send(exchange, 400, error("Type something to the boss first."));
            return;
        }
        Conversation chat = chats.computeIfAbsent(id, k -> new Conversation());
        String said;
        try {
            Optional<String> answer = claude.answer(BossTalk.instructions(player), chat.with(message));
            said = answer.map(a -> BossTalk.givesAway(a) ? BossTalk.hintInstead(player) : a).orElse(BossTalk.backToWork(player));
            chat.remember(message, said);
        } catch (IOException e) {
            said = BossTalk.away(player);
        }
        send(exchange, 200, "{\"boss\":" + Json.string(said) + "}");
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
