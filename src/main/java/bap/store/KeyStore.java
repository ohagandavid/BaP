package bap.store;

import bap.game.ApiKeys;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

/**
 * The Claude API key of this BaP server, one for every player and every saved game. It is
 * kept in a file only the server's own user can read, beside the saves but never in one.
 */
public final class KeyStore {
    /** The key file's name in the data folder. */
    public static final String FILE = "claude-api-key";
    private final Path file;

    public KeyStore(Path dataDir) {
        this.file = dataDir.resolve(FILE);
    }

    /** Whether a key has been given. */
    public boolean has() {
        return Files.exists(file);
    }

    /** The key, for the server's own calls to Claude; it is never sent to the page. */
    public String read() throws IOException {
        return Files.readString(file).strip();
    }

    /** Checks and keeps the key, readable and writable by the server's user alone. */
    public void save(String given) throws IOException {
        String key = ApiKeys.check(given);
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), FILE, ".new", PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        Files.writeString(temp, key);
        Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
    }
}
