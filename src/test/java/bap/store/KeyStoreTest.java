package bap.store;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KeyStoreTest {
    private static final String KEY = "sk-ant-api03-test-key-0001";

    @TempDir
    Path data;

    @Test
    void noKeyUntilOneIsSaved() throws Exception {
        KeyStore keys = new KeyStore(data.resolve("new"));
        assertFalse(keys.has());
        keys.save(KEY);
        assertTrue(keys.has());
        assertTrue(new KeyStore(data.resolve("new")).has(), "the key outlives the store that saved it");
    }

    @Test
    void theKeyFileIsReadableByTheServersUserAlone() throws Exception {
        new KeyStore(data).save(" " + KEY + " ");
        Path file = data.resolve(KeyStore.FILE);
        assertEquals(KEY, Files.readString(file));
        assertEquals(KEY, new KeyStore(data).read());
        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(file)));
    }

    @Test
    void aKeyThatDoesNotLookLikeOneIsNotSaved() {
        KeyStore keys = new KeyStore(data);
        assertThrows(IllegalArgumentException.class, () -> keys.save("hello"));
        assertFalse(keys.has());
    }
}
