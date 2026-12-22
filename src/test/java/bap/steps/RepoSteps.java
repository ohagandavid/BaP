package bap.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The steps of tests/stories/relative-paths.feature. They read the repo's own files, not the
 * page: every file that git would keep (what .gitignore names is left out, and so is
 * anything that is not text), from the repo's top folder, where the tests run.
 */
public class RepoSteps {
    /**
     * Where something sits on one machine: an absolute path into a mounted drive or into a
     * home folder, on Linux, a Mac or Windows. A home folder written with a tilde is fine.
     */
    private static final Pattern MACHINE_PATH = Pattern.compile("(?<![\\w.~-])/(?:mnt|media|home|Users)/\\w|[A-Za-z]:\\\\Users\\\\\\w");
    private static final Pattern READS = Pattern.compile("\"reads\"\\s*:\\s*\\[(.*?)]", Pattern.DOTALL);
    private static final Pattern QUOTED = Pattern.compile("\"([^\"]*)\"");
    private static final Path TOP = Path.of("").toAbsolutePath();

    private final List<Path> files = new ArrayList<>();
    private String plan;

    /** What .gitignore leaves out, as rules of three kinds: a folder, a path from the top, a name anywhere. */
    private static List<PathMatcher> ignored() throws IOException {
        List<PathMatcher> rules = new ArrayList<>();
        for (String line : Files.readAllLines(TOP.resolve(".gitignore"))) {
            String rule = line.strip();
            if (rule.isEmpty() || rule.startsWith("#")) continue;
            boolean folder = rule.endsWith("/");
            String glob = folder ? rule.substring(0, rule.length() - 1) : rule;
            // A rule with a slash inside it starts at the top folder; one without matches at any depth.
            rules.add(FileSystems.getDefault().getPathMatcher("glob:" + (glob.contains("/") ? glob : "{" + glob + ",**/" + glob + "}")));
        }
        return rules;
    }

    private static boolean isText(Path file) throws IOException {
        byte[] start;
        try (var in = Files.newInputStream(file)) {
            start = in.readNBytes(8000);
        }
        for (byte b : start) {
            if (b == 0) return false;
        }
        return true;
    }

    @Given("the text files of the repo")
    public void textFiles() throws IOException {
        List<PathMatcher> ignored = ignored();
        Files.walkFileTree(TOP, new SimpleFileVisitor<>() {
            private boolean kept(Path path) {
                Path fromTop = TOP.relativize(path);
                return !fromTop.startsWith(".git") && ignored.stream().noneMatch(rule -> rule.matches(fromTop));
            }

            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                return dir.equals(TOP) || kept(dir) ? FileVisitResult.CONTINUE : FileVisitResult.SKIP_SUBTREE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (attrs.isRegularFile() && kept(file) && isText(file)) files.add(file);
                return FileVisitResult.CONTINUE;
            }
        });
        assertTrue(files.contains(TOP.resolve("CLAUDE.md")) && files.contains(TOP.resolve("docs/plans/kit-sync.json")),
                "the walk found the repo's files");
        assertFalse(files.stream().anyMatch(f -> TOP.relativize(f).startsWith("build")), "and left out what git ignores");
    }

    @Then("none of them holds an absolute path to a mounted drive or a home folder")
    public void noMachinePaths() throws IOException {
        List<String> found = new ArrayList<>();
        for (Path file : files) {
            List<String> lines = Files.readString(file, StandardCharsets.ISO_8859_1).lines().toList();
            for (int i = 0; i < lines.size(); i++) {
                if (MACHINE_PATH.matcher(lines.get(i)).find()) found.add(TOP.relativize(file) + ":" + (i + 1) + ": " + lines.get(i).strip());
            }
        }
        assertEquals(List.of(), found, "files that say where something sits on one machine (name it from the repo's top folder, ../<folder> or ~)");
    }

    @Given("the plan {string}")
    public void thePlan(String path) throws IOException {
        plan = Files.readString(TOP.resolve(path));
    }

    @Then("the files it reads beside the repo are named from {string}")
    public void readsAreRelative(String prefix) {
        List<String> reads = new ArrayList<>();
        Matcher lists = READS.matcher(plan);
        while (lists.find()) {
            Matcher path = QUOTED.matcher(lists.group(1));
            while (path.find()) reads.add(path.group(1));
        }
        assertFalse(reads.isEmpty(), "the plan's tasks say what they read");
        assertEquals(List.of(), reads.stream().filter(r -> r.startsWith("/") || r.startsWith("~") || r.matches("[A-Za-z]:.*")).toList(),
                "files named by where they sit on one machine");
        assertTrue(reads.stream().anyMatch(r -> r.startsWith(prefix)), "the copies beside the repo are named from " + prefix + ": " + reads);
    }
}
