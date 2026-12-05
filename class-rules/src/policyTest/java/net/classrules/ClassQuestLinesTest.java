package net.classrules;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

class ClassQuestLinesTest {
    private static final Path ADVANCEMENTS = Path.of("src/main/resources/data/classrules/advancement");
    private static final Path CHAPTERS = Path.of("../config/ftbquests/quests/chapters");

    @Test void eachLineBelongsToOneClass() {
        var classes = new HashSet<Integer>();
        for (var line : ClassQuestLines.LINES) {
            assertTrue(ClassChoice.single(line.classBit()), line.folder());
            assertTrue(classes.add(line.classBit()), line.folder());
            assertSame(line, ClassQuestLines.byChapter(line.chapterId()));
        }
    }

    @Test void prerequisitesComeEarlierInTheSameLine() {
        for (var line : ClassQuestLines.LINES) {
            var seen = new HashSet<String>();
            for (var goal : line.goals()) {
                for (String prerequisite : goal.prerequisites()) {
                    assertTrue(seen.contains(prerequisite), goal.key() + " needs " + prerequisite);
                }
                assertTrue(seen.add(goal.key()), "duplicate " + goal.key());
                assertTrue(goal.count() > 0, goal.key());
            }
        }
    }

    @Test void everyGoalHasAnAdvancementAndAQuest() throws IOException {
        var chapters = new StringBuilder();
        try (var files = Files.list(CHAPTERS)) {
            for (var file : (Iterable<Path>) files::iterator) chapters.append(Files.readString(file));
        }
        for (var line : ClassQuestLines.LINES) {
            assertTrue(chapters.indexOf(hex(line.chapterId())) >= 0, line.folder());
            for (var goal : line.goals()) {
                assertTrue(Files.exists(ADVANCEMENTS.resolve(line.folder()).resolve(goal.key() + ".json")), goal.key());
                assertTrue(chapters.indexOf("classrules:" + line.folder() + "/" + goal.key() + "\"") >= 0, goal.key());
                assertTrue(chapters.indexOf("id: \"" + hex(goal.questId()) + "\"") >= 0, goal.key());
            }
        }
    }

    private static String hex(long id) {
        return String.format("%016X", id);
    }
}
