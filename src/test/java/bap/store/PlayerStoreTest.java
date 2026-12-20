package bap.store;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import bap.game.Language;
import bap.game.Player;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlayerStoreTest {
    private static final Player SAM = new Player("Zoë", "Rocket Robots = Fun", Language.LISP, false, false);

    @TempDir
    Path data;

    @Test
    void aSavedPlayerIsFoundByTheirIdAgain() throws Exception {
        String id = new PlayerStore(data).add(SAM);
        assertEquals(Optional.of(SAM), new PlayerStore(data).find(id));
    }

    @Test
    void everyPlayerGetsTheirOwnId() throws Exception {
        PlayerStore players = new PlayerStore(data);
        assertNotEquals(players.add(SAM), players.add(SAM));
    }

    @Test
    void anIdThatIsNotOursFindsNobody() throws Exception {
        PlayerStore players = new PlayerStore(data);
        assertEquals(Optional.empty(), players.find(null));
        assertEquals(Optional.empty(), players.find("../claude-api-key"));
        assertEquals(Optional.empty(), players.find("00000000-0000-0000-0000-000000000000"));
    }

    @Test
    void savingAPlayerAgainKeepsTheirProgress() throws Exception {
        PlayerStore players = new PlayerStore(data);
        String id = players.add(SAM);
        players.save(id, SAM.finishedFirstTask());
        assertEquals(Optional.of(SAM.finishedFirstTask()), new PlayerStore(data).find(id));
    }
}
