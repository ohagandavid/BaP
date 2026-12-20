package bap.sandbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.game.Language;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The sandbox with real Docker (the machine running the tests needs it), and with a stand-in that never ends. */
class SandboxTest {
    private final Sandbox sandbox = new Sandbox();

    @TempDir
    Path dir;

    @Test
    void onlyPythonRunsSoFar() {
        assertTrue(sandbox.runs(Language.PYTHON));
        assertFalse(sandbox.runs(Language.BASIC));
        assertFalse(sandbox.runs(Language.JAVA));
        assertFalse(sandbox.runs(Language.LISP));
    }

    @Test
    void aRunHasNoNetworkAReadOnlyDiskNoPrivilegesAndItsCodeOnStdin() {
        List<String> c = sandbox.command(Language.PYTHON, "bap-run-x");
        String all = String.join(" ", c);
        assertTrue(all.startsWith("docker run --rm -i --init --name bap-run-x --network none"), all);
        assertTrue(all.contains("--read-only") && all.contains("--cap-drop ALL") && all.contains("--security-opt no-new-privileges"), all);
        assertTrue(all.contains("--user 65534:65534"), all);
        assertFalse(all.contains(" -v ") || all.contains("--volume") || all.contains("--mount"), "nothing is mounted: " + all);
        assertTrue(all.endsWith("python:3-alpine timeout -s KILL 5 python -"), all);
    }

    @Test
    void aRunIsStoppedAfter5Seconds() throws Exception {
        assertEquals(5, Sandbox.SECONDS);
        Run run = sandbox.run(Language.PYTHON, "while True: pass\n");
        assertEquals(137, run.exitCode());
    }

    @Test
    void aRunMayUse128MegabytesAnd64Processes() {
        assertEquals(128, Sandbox.MEMORY_MB);
        assertEquals(64, Sandbox.PROCESSES);
        String all = String.join(" ", sandbox.command(Language.PYTHON, "n"));
        assertTrue(all.contains("--memory 128m --memory-swap 128m --pids-limit 64"), all);
    }

    @Test
    void aRunGivesBackWhatTheCodePrintedAndItsErrors() throws Exception {
        Run run = sandbox.run(Language.PYTHON, "print('Hello, world!')\nprint(1/0)\n");
        assertEquals("Hello, world!\n", run.output());
        assertTrue(run.errors().contains("ZeroDivisionError"), run.errors());
        assertEquals(1, run.exitCode());
    }

    @Test
    void atMost10000CharactersOfOutputAreKept() throws Exception {
        assertEquals(10_000, Sandbox.MAX_OUTPUT);
        assertEquals(10_000, sandbox.run(Language.PYTHON, "print('x' * 20000)").output().length());
    }

    private Sandbox neverEnding() throws Exception {
        Path fake = dir.resolve("docker");
        Files.writeString(fake, "#!/bin/sh\n[ \"$1\" = kill ] && exit 0\nexec sleep 30\n");
        Files.setPosixFilePermissions(fake, PosixFilePermissions.fromString("rwx------"));
        return new Sandbox(fake.toString(), Duration.ofMillis(300));
    }

    @Test
    void aContainerThatOutlivesItsLimitIsStoppedByTheServer() throws Exception {
        assertEquals(137, neverEnding().run(Language.PYTHON, "x").exitCode());
    }

    @Test
    void aRunInterruptedByTheServerStoppingIsStoppedAndKeepsTheInterrupt() throws Exception {
        Sandbox fake = neverEnding();
        Thread.currentThread().interrupt();
        try {
            assertEquals(137, fake.run(Language.PYTHON, "x").exitCode());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}
