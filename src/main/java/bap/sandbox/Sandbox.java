package bap.sandbox;

import bap.game.Explain;
import bap.game.Language;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Runs a player's code in a throwaway Docker container: no network, a read-only disk with a
 * small scratch /tmp in memory, a nobody user with no privileges, a cap on memory and
 * processes, and a time limit, removed when it ends. The code goes in on stdin, so nothing
 * of the server's is ever mounted. BASIC's and Lisp's images are built here on first use.
 */
public final class Sandbox {
    /** A run is stopped after 5 seconds. */
    public static final int SECONDS = 5;
    /** A run may use 128 MB of memory. */
    public static final int MEMORY_MB = 128;
    /** Java may use 256 MB, which compiling the code needs. */
    public static final int JAVA_MEMORY_MB = 256;
    /** A run may have at most 64 processes. */
    public static final int PROCESSES = 64;
    /** At most 10,000 characters of what a run printed are kept. */
    public static final int MAX_OUTPUT = 10_000;
    private static final String LIMIT = "timeout -s KILL " + SECONDS;
    private static final Pattern HAS_CLASS = Pattern.compile("\\bclass\\b");
    private static final Pattern STATIC_MAIN = Pattern.compile("\\bstatic\\s+void\\s+main\\s*\\(");
    private static final Pattern OWN_MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(");

    private final String docker;
    private final Duration patience;

    /** A sandbox using the docker command on the PATH. */
    public Sandbox() {
        this("docker", Duration.ofSeconds(30));
    }

    /**
     * A sandbox using this docker command, which gives up on a container that has not ended
     * after the patience (the limit inside it should end it long before; this is the backstop).
     */
    Sandbox(String docker, Duration patience) {
        this.docker = docker;
        this.patience = patience;
    }

    /** The image a language runs in. BASIC's and Lisp's are BaP's own, built from src/main/resources/sandbox/. */
    static String image(Language language) {
        return switch (language) {
            case PYTHON -> "python:3-alpine";
            case JAVA -> "eclipse-temurin:21-jdk-alpine";
            case BASIC -> "bap-sandbox-basic:1";
            case LISP -> "bap-sandbox-lisp:1";
        };
    }

    /** What runs inside the container, reading the code from stdin. */
    static List<String> inside(Language language) {
        return switch (language) {
            case PYTHON -> List.of("sh", "-c", LIMIT + " python -");
            case JAVA -> List.of("sh", "-c", "cat > /tmp/Main.java && exec " + LIMIT + " java -Xmx96m -XX:TieredStopAtLevel=1 /tmp/Main.java </dev/null");
            case BASIC -> List.of("sh", "-c", "cat > /tmp/main.bas && exec " + LIMIT + " yabasic /tmp/main.bas </dev/null");
            case LISP -> List.of("sh", "-c", LIMIT + " sbcl --script");
        };
    }

    /**
     * The code as it is sent. Java lines with no class of their own are wrapped in one, on the
     * same first line, so the line numbers of errors still match the code box: plain lines go
     * inside main; code with functions of its own and a void main() { } for its main lines
     * gets the class and a way to start that main; and code with its own static main gets
     * just the class. Yabasic needs the last line ended, or it reads a quote mark left open
     * as a plain syntax error.
     */
    static String source(Language language, String code) {
        if (language == Language.BASIC) return code.endsWith("\n") ? code : code + "\n";
        if (language != Language.JAVA || HAS_CLASS.matcher(code).find()) return code;
        if (STATIC_MAIN.matcher(code).find()) return "public class Main { " + code + "\n}\n";
        if (OWN_MAIN.matcher(code).find()) return "public class Main { " + code + "\npublic static void main(String[] args) { new Main().main(); }}\n";
        return "public class Main { public static void main(String[] args) { " + code + "\n}}\n";
    }

    /** The docker command that runs code in the language, in a container of this name. */
    List<String> command(Language language, String name) {
        int memory = language == Language.JAVA ? JAVA_MEMORY_MB : MEMORY_MB;
        List<String> c = new ArrayList<>(List.of(docker, "run", "--rm", "-i", "--init", "--name", name,
                "--network", "none", "--dns", "127.0.0.1", "--dns-option", "timeout:1", "--dns-option", "attempts:1",
                "--read-only", "--tmpfs", "/tmp:rw,size=16m", "--memory", memory + "m", "--memory-swap", memory + "m",
                "--pids-limit", Integer.toString(PROCESSES), "--cap-drop", "ALL",
                "--security-opt", "no-new-privileges", "--user", "65534:65534", image(language)));
        c.addAll(inside(language));
        return c;
    }

    /** Builds BaP's own image for the language if Docker does not have it yet. */
    synchronized void ensureImage(Language language) throws IOException {
        String image = image(language);
        if (!image.startsWith("bap-sandbox-") || exec(List.of(docker, "image", "inspect", image), null) == 0) return;
        String recipe = "/sandbox/" + language.name().toLowerCase(java.util.Locale.ROOT) + ".Dockerfile";
        byte[] dockerfile;
        try (InputStream in = Sandbox.class.getResourceAsStream(recipe)) {
            dockerfile = in.readAllBytes();
        }
        if (exec(List.of(docker, "build", "-q", "-t", image, "-"), dockerfile) != 0) {
            throw new IOException("Docker could not build " + image);
        }
    }

    private static int exec(List<String> command, byte[] stdin) throws IOException {
        Process p = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        try (OutputStream in = p.getOutputStream()) {
            if (stdin != null) in.write(stdin);
        }
        try {
            return p.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            p.destroyForcibly();
            return -1;
        }
    }

    /** Runs the code and gives back what it printed and how it ended. */
    public Run run(Language language, String code) throws IOException {
        ensureImage(language);
        String name = "bap-run-" + UUID.randomUUID();
        Path out = Files.createTempFile("bap-run", ".out");
        Path err = Files.createTempFile("bap-run", ".err");
        try {
            Process p = new ProcessBuilder(command(language, name)).redirectOutput(out.toFile()).redirectError(err.toFile()).start();
            try (OutputStream in = p.getOutputStream()) {
                in.write(source(language, code).getBytes(StandardCharsets.UTF_8));
            }
            boolean ended;
            try {
                ended = p.waitFor(patience.toMillis(), TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                // The server is stopping: stop the run too, and leave the interrupt for the caller.
                Thread.currentThread().interrupt();
                ended = false;
            }
            if (!ended) {
                p.destroyForcibly();
                new ProcessBuilder(docker, "kill", name).start();
                return new Run(read(out), read(err), Explain.STOPPED);
            }
            return new Run(read(out), read(err), p.exitValue());
        } finally {
            Files.deleteIfExists(out);
            Files.deleteIfExists(err);
        }
    }

    private static String read(Path file) throws IOException {
        String text = Files.readString(file, StandardCharsets.UTF_8);
        return text.length() > MAX_OUTPUT ? text.substring(0, MAX_OUTPUT) : text;
    }
}
