package bap.store;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import bap.game.Language;
import bap.game.Player;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlayerStoreTest {
    private static final Player SAM = new Player("Zoë", "Rocket Robots = Fun", Language.LISP, false, 0, "");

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
    void savingAPlayerAgainKeepsHowManyTasksTheyHaveFinishedAndTheCodeTheyLastRan() throws Exception {
        PlayerStore players = new PlayerStore(data);
        String id = players.add(SAM);
        Player later = SAM.finishedTask().finishedTask().withCode("(princ \"Hello\")\n(terpri)\n; a note = not a key\n");
        players.save(id, later);
        assertEquals(Optional.of(later), new PlayerStore(data).find(id));
        assertEquals(2, new PlayerStore(data).find(id).orElseThrow().done());
    }

    @Test
    void aSaveFromBeforeThereWereProjectsOnlySaysWhetherTheFirstTaskIsDone() throws Exception {
        PlayerStore players = new PlayerStore(data);
        String id = players.add(SAM);
        Path file = data.resolve("players").resolve(id + ".properties");
        String old = "firstName=Sam\ncompany=Rocket Robots\nlanguage=PYTHON\nhints=true\n";
        Files.writeString(file, old + "firstTaskDone=true\n");
        assertEquals(Optional.of(new Player("Sam", "Rocket Robots", Language.PYTHON, true, 1, "")), players.find(id));
        Files.writeString(file, old + "firstTaskDone=false\n");
        assertEquals(0, players.find(id).orElseThrow().done());
        Files.writeString(file, old);
        assertEquals(0, players.find(id).orElseThrow().done());
    }
}
