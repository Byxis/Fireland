package fr.byxis.fireland.progression.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.progression.config.ShippedFiles;
import fr.byxis.fireland.progression.nation.Nation;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ExperienceFileTest
{
    private static final String NATIONS = "nations: { favored: 150, other: 50 }\n";
    private static final String LEVELS = "levels: { maximum: 2, curve: { 0: { first: 20, step: 5 } } }\n";
    private static final String CREATURES = "creatures: { Infecte: { points: 3, nation: state } }\n";
    private static final String ACTIONS = """
            actions:
              quest: { points: 50 }
              player-kill: { points: 180, nation: outcasts }
              zone-capture: { points: 300, nation: outcasts }
            """;

    @TempDir
    private Path m_folder;

    private ExperienceFile load(String _content) throws IOException
    {
        return ShippedFiles.read(m_folder, "experience.yml", _content, ExperienceFile::load);
    }

    private ExperienceFile loadShipped()
    {
        return ExperienceFile.load(m_folder, getClass().getClassLoader());
    }

    @Test
    void theShippedCurveNeedsThePointsOfTheFeaturesDocument()
    {
        ExperienceCurve curve = loadShipped().curve();

        int total = 0;
        for (int level = 0; level < curve.maximum(); level++)
        {
            total += curve.pointsToLeave(level);
        }

        assertEquals(125_375, total);
    }

    @ParameterizedTest
    @CsvSource({"0, 20", "24, 500", "25, 530", "49, 1130", "50, 1160", "74, 1880", "75, 1925", "99, 2885"})
    void theShippedCurveChangesItsSlope(int _level, int _points)
    {
        assertEquals(_points, loadShipped().curve().pointsToLeave(_level));
    }

    @Test
    void readsTheCreaturesAndTheActions() throws IOException
    {
        ExperienceFile file = load(NATIONS + LEVELS + CREATURES + ACTIONS);

        assertEquals(Optional.of(new ExperienceGain(3, Nation.STATE)), file.creature("Infecte"));
        assertEquals(Optional.empty(), file.creature("Cow"));
        assertEquals(new ExperienceGain(50, null), file.action(ExperienceAction.QUEST));
        assertEquals(new ExperienceGain(300, Nation.OUTCASTS), file.action(ExperienceAction.ZONE_CAPTURE));
        assertEquals(new NationShare(150, 50), file.share());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            points: 3     | points: -3    | creatures.Infecte.points
            points: 3     | points: three | creatures.Infecte.points
            points: 3,    | ''            | creatures.Infecte.points
            nation: state | nation: mars  | creatures.Infecte.nation
            nation: state | nation: neutral | creatures.Infecte.nation
            nation: state | naton: state  | creatures.Infecte.naton
            maximum: 2    | maximum: 0    | levels.maximum
            0: { first    | 1: { first    | levels.curve
            0: { first    | a: { first    | levels.curve.a
            first: 20     | first: 0      | levels.curve.0.first
            favored: 150  | favored: -1   | nations.favored
            quest:        | quests:       | actions.quest
            creatures:    | creature:     | creature
            """)
    void refusesAMistakeAndNamesIt(String _right, String _wrong, String _expected)
    {
        String content = (NATIONS + LEVELS + CREATURES + ACTIONS).replace(_right, _wrong);

        Exception error = assertThrows(IllegalStateException.class, () -> load(content));

        assertTrue(error.getMessage().startsWith("experience.yml: " + _expected), error.getMessage());
    }
}
