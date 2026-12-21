package bap.store;

import bap.game.Language;
import bap.game.Player;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import java.util.regex.Pattern;

/** The players' saved games: one small file each in the data folder's players/, named by the player's id. */
public final class PlayerStore {
    private static final Pattern ID = Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private final Path dir;

    public PlayerStore(Path dataDir) {
        this.dir = dataDir.resolve("players");
    }

    /** Saves a new player and gives back their id, which their browser keeps. */
    public String add(Player player) throws IOException {
        String id = UUID.randomUUID().toString();
        save(id, player);
        return id;
    }

    /** Saves the player under their id, over what was saved before. */
    public void save(String id, Player player) throws IOException {
        Properties p = new Properties();
        p.setProperty("firstName", player.firstName());
        p.setProperty("company", player.company());
        p.setProperty("language", player.language().name());
        p.setProperty("hints", Boolean.toString(player.hints()));
        p.setProperty("done", Integer.toString(player.done()));
        p.setProperty("code", player.code());
        Files.createDirectories(dir);
        try (Writer out = Files.newBufferedWriter(dir.resolve(id + ".properties"), StandardCharsets.UTF_8)) {
            p.store(out, "A BaP player");
        }
    }

    /** How many tasks a save says are finished. A save from before there were projects only says whether the first one is. */
    private static int done(Properties p) {
        String done = p.getProperty("done");
        if (done != null) return Integer.parseInt(done);
        return Boolean.parseBoolean(p.getProperty("firstTaskDone")) ? 1 : 0;
    }

    /** The player with this id, if there is one. An id that is not one of ours finds nobody. */
    public Optional<Player> find(String id) throws IOException {
        if (id == null || !ID.matcher(id).matches()) return Optional.empty();
        Path file = dir.resolve(id + ".properties");
        if (!Files.exists(file)) return Optional.empty();
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(in);
        }
        return Optional.of(new Player(p.getProperty("firstName"), p.getProperty("company"),
                Language.of(p.getProperty("language")), Boolean.parseBoolean(p.getProperty("hints")),
                done(p), p.getProperty("code", "")));
    }
}
