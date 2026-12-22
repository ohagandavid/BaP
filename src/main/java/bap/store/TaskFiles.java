package bap.store;

import bap.game.CheatSheet;
import bap.game.Curriculum;
import bap.game.Language;
import bap.game.Project;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The tasks and cheat sheets that come with BaP, read from its own resources (tasks/): a
 * folder for each level, holding projects.txt, which names the level's project files in
 * order, the project files, and cards/ with a cheat-sheet file for each language.
 */
public final class TaskFiles {
    private TaskFiles() {}

    /** The beginner level: the projects that teach what every language shares. */
    public static Curriculum beginner() throws IOException {
        return level("beginner");
    }

    /** The level in tasks/<name>/. A file that breaks a rule of the tasks stops it, naming what is wrong. */
    static Curriculum level(String name) throws IOException {
        String folder = "/tasks/" + name + "/";
        List<Project> projects = new ArrayList<>();
        for (String file : read(folder + "projects.txt").lines().map(String::strip).toList()) {
            projects.add(Project.parse(read(folder + file)));
        }
        Map<Language, CheatSheet> sheets = new EnumMap<>(Language.class);
        for (Language language : Language.values()) {
            sheets.put(language, CheatSheet.parse(read(folder + "cards/" + language.name().toLowerCase(Locale.ROOT) + ".txt")));
        }
        return new Curriculum(projects, sheets);
    }

    private static String read(String resource) throws IOException {
        try (InputStream in = TaskFiles.class.getResourceAsStream(resource)) {
            if (in == null) throw new IOException("BaP is missing its file " + resource);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
