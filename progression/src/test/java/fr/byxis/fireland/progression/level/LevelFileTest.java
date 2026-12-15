package fr.byxis.fireland.progression.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.progression.config.ShippedFiles;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LevelFileTest
{
    private static final int MAXIMUM = 100;
    private static final String VALID = """
            money-per-level: 10
            rewards:
              5: { item: colt }
              20: { tokens: 10, pet: fireland.pet.dog }
            shops: { rifles: 50 }
            """;

    @TempDir
    private Path m_folder;

    private LevelFile load(String _content) throws IOException
    {
        return ShippedFiles.read(m_folder, "levels.yml", _content,
                (folder, resources) -> LevelFile.load(folder, resources, MAXIMUM, Set.of("colt")::contains));
    }

    @Test
    void readsTheRewards() throws IOException
    {
        LevelFile file = load(VALID);

        assertEquals(new LevelReward(50, 0, "colt", null), file.rewardOf(5));
        assertEquals(new LevelReward(200, 10, null, "fireland.pet.dog"), file.rewardOf(20));
        assertEquals(new LevelReward(210, 0, null, null), file.rewardOf(21));
    }

    @Test
    void readsTheLevelOfTheShops() throws IOException
    {
        LevelFile file = load(VALID);

        assertEquals(50, file.levelOfShop("rifles"));
        assertEquals(0, file.levelOfShop("tools"));
    }

    @Test
    void theShippedFileFollowsTheFeaturesDocument()
    {
        LevelFile file = LevelFile.load(m_folder, getClass().getClassLoader(), MAXIMUM, item -> true);

        assertEquals(new LevelReward(1000, 50, "aa12", null), file.rewardOf(100));
        assertEquals(75, file.levelOfShop("anticaire"));
        assertEquals(100, file.levelOfShop("lourd"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            item: colt          | item: ak           | rewards.5.item
            5: {                | 0: {               | rewards.0
            5: {                | 101: {             | rewards.101
            tokens: 10          | tokens: -1         | rewards.20.tokens
            tokens: 10          | token: 10          | rewards.20.token
            rifles: 50          | rifles: 101        | shops.rifles
            money-per-level: 10 | money-per-level: a | money-per-level
            """)
    void refusesAMistakeAndNamesIt(String _right, String _wrong, String _expected)
    {
        Exception error = assertThrows(IllegalStateException.class, () -> load(VALID.replace(_right, _wrong)));

        assertTrue(error.getMessage().startsWith("levels.yml: " + _expected), error.getMessage());
    }
}
