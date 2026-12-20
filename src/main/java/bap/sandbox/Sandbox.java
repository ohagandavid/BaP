package bap.sandbox;

import bap.game.Explain;
import bap.game.Language;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Runs a player's code in a throwaway Docker container: no network, a read-only disk, a
 * nobody user with no privileges, a cap on memory and processes, and a time limit, removed
 * when it ends. The code goes in on stdin, so nothing of the server's is ever mounted.
 */
public final class Sandbox {
    /** A run is stopped after 5 seconds. */
    public static final int SECONDS = 5;
    /** A run may use 128 MB of memory. */
    public static final int MEMORY_MB = 128;
    /** A run may have at most 64 processes. */
    public static final int PROCESSES = 64;
    /** At most 10,000 characters of what a run printed are kept. */
    public static final int MAX_OUTPUT = 10_000;
    private static final Map<Language, List<String>> IMAGES = Map.of(
            Language.PYTHON, List.of("python:3-alpine", "python", "-"));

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

    /** Whether code in this language can run yet. */
    public boolean runs(Language language) {
        return IMAGES.containsKey(language);
    }

    /** The docker command that runs code in the language, in a container of this name. */
    List<String> command(Language language, String name) {
        List<String> c = new ArrayList<>(List.of(docker, "run", "--rm", "-i", "--init", "--name", name,
                "--network", "none", "--dns", "127.0.0.1", "--dns-option", "timeout:1", "--dns-option", "attempts:1",
                "--read-only", "--memory", MEMORY_MB + "m", "--memory-swap", MEMORY_MB + "m",
                "--pids-limit", Integer.toString(PROCESSES), "--cap-drop", "ALL",
                "--security-opt", "no-new-privileges", "--user", "65534:65534"));
        List<String> image = IMAGES.get(language);
        c.add(image.get(0));
        c.addAll(List.of("timeout", "-s", "KILL", Integer.toString(SECONDS)));
        c.addAll(image.subList(1, image.size()));
        return c;
    }

    /** Runs the code and gives back what it printed and how it ended. */
    public Run run(Language language, String code) throws IOException {
        String name = "bap-run-" + UUID.randomUUID();
        Path out = Files.createTempFile("bap-run", ".out");
        Path err = Files.createTempFile("bap-run", ".err");
        try {
            Process p = new ProcessBuilder(command(language, name)).redirectOutput(out.toFile()).redirectError(err.toFile()).start();
            try (OutputStream in = p.getOutputStream()) {
                in.write(code.getBytes(StandardCharsets.UTF_8));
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
