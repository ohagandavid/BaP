package bap.web;

import bap.boss.Claude;
import bap.game.ApiKeys;
import bap.game.BossTalk;
import bap.game.Conversation;
import bap.game.Curriculum;
import bap.game.Explain;
import bap.game.Language;
import bap.game.Marking;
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
 * code (POST run), and talk with the boss (POST chat, POST help). A run and a talk say which
 * task the page is showing, since a finished task stays on the page until Next task is
 * pressed. Rules live in bap.game; running code in bap.sandbox; Claude in bap.boss.
 */
public final class Api {
    private final KeyStore keys;
    private final PlayerStore players;
    private final Sandbox sandbox;
    private final Claude claude;
    private final Curriculum tasks;
    /** Held while a player's save is read, marked and written, so two runs at once cannot lose a finished task. */
    private final Object saving = new Object();
    /** Each player's chat with the boss, by player id, kept while the server runs. */
    private final Map<String, Conversation> chats = new ConcurrentHashMap<>();

    public Api(KeyStore keys, PlayerStore players, Sandbox sandbox, Claude claude, Curriculum tasks) {
        this.keys = keys;
        this.players = players;
        this.sandbox = sandbox;
        this.claude = claude;
        this.tasks = tasks;
    }

    /** Answers one request to /api/... and closes it. */
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String route = exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath();
            String id = Requests.playerId(exchange.getRequestHeaders().getFirst("Cookie"));
            switch (route) {
                case "GET /api/state" -> sendState(exchange, players.find(id));
                case "POST /api/run" -> run(exchange, id, Requests.form(body(exchange)));
                case "POST /api/chat" -> talk(exchange, id, Requests.form(body(exchange)), false);
                case "POST /api/help" -> talk(exchange, id, Requests.form(body(exchange)), true);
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

    /**
     * The task the page is showing, counted from 0: the one the player is on, or the one
     * before it, which they have just finished and not yet left. Anything else the page
     * says is taken as the one they are on.
     */
    private static int shown(Player player, Map<String, String> form) {
        try {
            int task = Integer.parseInt(form.getOrDefault("task", ""));
            return task >= 0 && task == player.done() - 1 ? task : player.done();
        } catch (NumberFormatException e) {
            return player.done();
        }
    }

    private void run(HttpExchange exchange, String id, Map<String, String> form) throws IOException {
        Optional<Player> found = players.find(id);
        if (found.isEmpty()) {
            send(exchange, 403, error("Sign up first."));
            return;
        }
        Player asking = found.get();
        String code = form.getOrDefault("code", "");
        if (code.isBlank()) {
            send(exchange, 200, ran("", null, shown(asking, form) < asking.done(), Office.typeFirst(asking)));
            return;
        }
        Run run = sandbox.run(asking.language(), code);
        String problem = Explain.run(asking.language(), run.errors(), run.exitCode(), Sandbox.SECONDS);
        boolean done;
        String boss;
        // The save is read again, marked and written in one step: while this code ran, a run in
        // another tab may have finished a task, and its progress must not be written over.
        synchronized (saving) {
            Player player = players.find(id).orElseThrow().withCode(code);
            int index = shown(player, form);
            done = index < player.done();
            Optional<Curriculum.Place> place = tasks.at(index);
            if (place.isEmpty()) {
                boss = Office.freePlay(player, problem != null);
            } else {
                Marking marking = Marking.of(place.get().task(), player.language(), code, run.output());
                if (problem == null && marking.done()) {
                    // A task finished again, before Next task is pressed, is not counted twice.
                    if (!done) player = player.finishedTask();
                    done = true;
                }
                boss = Office.afterRun(player, place.get(), marking, problem != null);
            }
            players.save(id, player);
        }
        send(exchange, 200, ran(run.output(), problem, done, boss));
    }

    /**
     * Sends the boss the player's message (Help's says more than the chat shows) and answers
     * with what the boss says. An answer that would give
     * away the finished code is never shown: a hint takes its place.
     */
    private void talk(HttpExchange exchange, String id, Map<String, String> form, boolean help) throws IOException {
        Optional<Player> found = players.find(id);
        if (found.isEmpty()) {
            send(exchange, 403, error("Sign up first."));
            return;
        }
        Player player = found.get();
        Curriculum.Place place = tasks.at(shown(player, form)).orElse(null);
        String message = help ? BossTalk.help(place, form.get("code"), form.get("ran")) : form.getOrDefault("message", "");
        if (message.isBlank()) {
            send(exchange, 400, error("Type something to the boss first."));
            return;
        }
        Conversation chat = chats.computeIfAbsent(id, k -> new Conversation());
        String said;
        try {
            Optional<String> answer = claude.answer(BossTalk.instructions(player, place), chat.with(message));
            said = answer.map(a -> place != null && BossTalk.givesAway(a, place.task().goal(), player.language()) ? BossTalk.hintInstead(player) : a)
                    .orElse(BossTalk.backToWork(player));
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
                + ",\"office\":" + player.map(p -> office(Office.of(p, tasks))).orElse("null") + "}");
    }

    private static String player(Player p) {
        return "{\"firstName\":" + Json.string(p.firstName()) + ",\"company\":" + Json.string(p.company())
                + ",\"language\":" + Json.string(p.language().name()) + ",\"languageLabel\":" + Json.string(p.language().label())
                + ",\"hints\":" + p.hints() + ",\"code\":" + Json.string(p.code()) + "}";
    }

    private static String office(Office o) {
        String sheet = o.cheatSheet().stream()
                .map(e -> "{\"title\":" + Json.string(e.title()) + ",\"how\":" + Json.string(e.how()) + ",\"example\":" + Json.string(e.example()) + "}")
                .collect(Collectors.joining(",", "[", "]"));
        return "{\"where\":" + Json.string(o.where()) + ",\"title\":" + Json.string(o.title()) + ",\"index\":" + o.index()
                + ",\"ask\":" + Json.string(o.ask()) + ",\"hint\":" + Json.string(o.hint()) + ",\"goal\":" + Json.strings(o.goal())
                + ",\"cheatSheet\":" + sheet + ",\"greeting\":" + Json.string(o.greeting()) + ",\"news\":" + Json.string(o.news())
                + ",\"helpLine\":" + Json.string(o.helpLine()) + ",\"finished\":" + o.finished() + "}";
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
