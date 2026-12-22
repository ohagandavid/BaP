package bap.sandbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bap.game.Language;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The sandbox with real Docker (the machine running the tests needs it), and with stand-ins for Docker. */
class SandboxTest {
    private final Sandbox sandbox = new Sandbox();

    @TempDir
    Path dir;

    private String command(Language language) {
        return String.join(" ", sandbox.command(language, "bap-run-x"));
    }

    @Test
    void aRunHasNoNetworkAReadOnlyDiskNoPrivilegesAndItsCodeOnStdin() {
        for (Language l : Language.values()) {
            String all = command(l);
            assertTrue(all.startsWith("docker run --rm -i --init --name bap-run-x --network none"), all);
            assertTrue(all.contains("--read-only --tmpfs /tmp:rw,size=16m"), all);
            assertTrue(all.contains("--cap-drop ALL --security-opt no-new-privileges --user 65534:65534"), all);
            assertFalse(all.contains(" -v ") || all.contains("--volume") || all.contains("--mount"), "nothing is mounted: " + all);
        }
    }

    @Test
    void eachLanguageRunsInItsOwnImage() {
        assertTrue(command(Language.PYTHON).endsWith("python:3-alpine sh -c timeout -s KILL 5 python -"));
        assertTrue(command(Language.JAVA).contains("eclipse-temurin:21-jdk-alpine sh -c cat > /tmp/Main.java && exec timeout -s KILL 5 java"));
        assertTrue(command(Language.BASIC).contains("bap-sandbox-basic:1 sh -c cat > /tmp/main.bas && exec timeout -s KILL 5 yabasic"));
        assertTrue(command(Language.LISP).endsWith("bap-sandbox-lisp:1 sh -c timeout -s KILL 5 sbcl --script"));
    }

    @Test
    void aRunIsStoppedAfter5Seconds() throws Exception {
        assertEquals(5, Sandbox.SECONDS);
        assertEquals(137, sandbox.run(Language.PYTHON, "while True: pass\n").exitCode());
    }

    @Test
    void aRunMayUse128MegabytesAnd64ProcessesAndJava256() {
        assertEquals(128, Sandbox.MEMORY_MB);
        assertEquals(256, Sandbox.JAVA_MEMORY_MB);
        assertEquals(64, Sandbox.PROCESSES);
        assertTrue(command(Language.PYTHON).contains("--memory 128m --memory-swap 128m --pids-limit 64"));
        assertTrue(command(Language.JAVA).contains("--memory 256m --memory-swap 256m --pids-limit 64"));
    }

    @Test
    void javaLinesWithoutAClassAreWrappedOnTheirFirstLine() {
        assertEquals("public class Main { public static void main(String[] args) { System.out.println(1);\n}}\n",
                Sandbox.source(Language.JAVA, "System.out.println(1);"));
        String program = "public class Hello { public static void main(String[] a) { } }";
        assertEquals(program, Sandbox.source(Language.JAVA, program));
        assertEquals("print(1)", Sandbox.source(Language.PYTHON, "print(1)"));
    }

    @Test
    void javaCodeWithItsOwnMainGetsJustTheClassAndAWayToStartIt() {
        String withFunctions = "void cheer() {\n    System.out.println(1);\n}\nvoid main() {\n    cheer();\n}";
        assertEquals("public class Main { " + withFunctions + "\npublic static void main(String[] args) { new Main().main(); }}\n",
                Sandbox.source(Language.JAVA, withFunctions));
        String staticMain = "static int twice(int n) { return n * 2; }\npublic static void main(String[] args) { System.out.println(twice(4)); }";
        assertEquals("public class Main { " + staticMain + "\n}\n", Sandbox.source(Language.JAVA, staticMain));
    }

    @Test
    void basicCodeAlwaysEndsItsLastLine() {
        assertEquals("PRINT 1\n", Sandbox.source(Language.BASIC, "PRINT 1"));
        assertEquals("PRINT 1\n", Sandbox.source(Language.BASIC, "PRINT 1\n"));
    }

    @Test
    void aRunGivesBackWhatTheCodePrintedAndItsErrors() throws Exception {
        Run run = sandbox.run(Language.PYTHON, "print('Hello, world!')\nprint(1/0)\n");
        assertEquals("Hello, world!\n", run.output());
        assertTrue(run.errors().contains("ZeroDivisionError"), run.errors());
        assertEquals(1, run.exitCode());
    }

    @Test
    void basicJavaAndLispRunToo() throws Exception {
        assertEquals("Hello, world!\n", sandbox.run(Language.BASIC, "PRINT \"Hello, world!\"\n").output());
        assertEquals("Hello, world!\n", sandbox.run(Language.JAVA, "System.out.println(\"Hello, world!\");").output());
        assertEquals("Hello, world!", sandbox.run(Language.LISP, "(princ \"Hello, world!\")").output());
    }

    @Test
    void atMost10000CharactersOfOutputAreKept() throws Exception {
        assertEquals(10_000, Sandbox.MAX_OUTPUT);
        assertEquals(10_000, sandbox.run(Language.PYTHON, "print('x' * 20000)").output().length());
    }

    /** A stand-in for docker: a shell script with the body given. */
    private Sandbox fake(String body, Duration patience) throws Exception {
        Path fake = dir.resolve("docker");
        Files.writeString(fake, "#!/bin/sh\n" + body + "\n");
        Files.setPosixFilePermissions(fake, PosixFilePermissions.fromString("rwx------"));
        return new Sandbox(fake.toString(), patience);
    }

    private Sandbox neverEnding() throws Exception {
        return fake("[ \"$1\" = kill ] && exit 0\n[ \"$1\" = image ] && exit 0\nexec sleep 30", Duration.ofMillis(300));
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

    @Test
    void bapsOwnImageIsBuiltFromItsRecipeWhenDockerHasNone() throws Exception {
        Path built = dir.resolve("built");
        fake("[ \"$1\" = image ] && exit 1\n[ \"$1\" = build ] && cat > " + built + " && exit 0\nexit 9", Duration.ofSeconds(5))
                .ensureImage(Language.LISP);
        assertTrue(Files.readString(built).contains("sbcl"), "the Lisp recipe was sent to docker build");
    }

    @Test
    void anImageThatWillNotBuildIsAnError() throws Exception {
        Sandbox broken = fake("[ \"$1\" = image ] && exit 1\nexit 1", Duration.ofSeconds(5));
        assertThrows(IOException.class, () -> broken.ensureImage(Language.BASIC));
        broken.ensureImage(Language.PYTHON); // a public image needs no building, so docker is not asked
    }

    @Test
    void buildingStopsWhenTheServerIsStopping() throws Exception {
        Sandbox slow = fake("exec sleep 30", Duration.ofSeconds(5));
        Thread.currentThread().interrupt();
        try {
            assertThrows(IOException.class, () -> slow.ensureImage(Language.BASIC));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}
