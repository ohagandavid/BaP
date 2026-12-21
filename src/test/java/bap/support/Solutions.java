package bap.support;

import bap.game.Language;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The reference solutions of the beginner tasks (src/test/resources/solutions/beginner/): a
 * folder for each project, named as its project file, with a file for each language, in
 * which "=== 7" starts the solution of task 7.
 */
public final class Solutions {
    private static final Pattern START = Pattern.compile("(?m)^=== (\\d+)\\n");

    private Solutions() {}

    /** The solution, in the language, of a task of a project, both counted from 1. */
    public static String of(Language language, int project, int task) {
        String folder = projectFiles().get(project - 1).replace(".txt", "");
        String all = read("/solutions/beginner/" + folder + "/" + language.name().toLowerCase(Locale.ROOT) + ".txt");
        Matcher start = START.matcher(all);
        while (start.find()) {
            if (Integer.parseInt(start.group(1)) != task) continue;
            int from = start.end();
            return all.substring(from, start.find() ? start.start() : all.length());
        }
        throw new IllegalArgumentException("No " + language.label() + " solution for task " + task + " of " + folder);
    }

    /** The beginner level's project files, in order. */
    public static List<String> projectFiles() {
        return read("/tasks/beginner/projects.txt").lines().map(String::strip).toList();
    }

    private static String read(String resource) {
        try (InputStream in = Solutions.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalArgumentException("No test resource " + resource);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
