package fr.byxis.fireland.survival.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.config.ConfigurationFile;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DamageReductionTest
{
    private static final double PRECISION = 1e-9;

    @TempDir
    private Path m_folder;
    private YamlConfiguration m_file;

    @BeforeEach
    void setUp()
    {
        m_file = ConfigurationFile.load(m_folder, "armor.yml", getClass().getClassLoader());
    }

    private static List<String> setOf(String _material)
    {
        return List.of(_material + "_HELMET", _material + "_CHESTPLATE", _material + "_LEGGINGS", _material + "_BOOTS");
    }

    @ParameterizedTest
    @CsvSource({"IRON, 88", "DIAMOND, 82", "COPPER, 75", "NETHERITE, 70", "LEATHER, 100", "CHAINMAIL, 100"})
    void aFullSetReducesTheWither(String _material, double _damage)
    {
        assertEquals(_damage, DamageReduction.from(m_file, "wither").apply(100, setOf(_material)), PRECISION);
    }

    @ParameterizedTest
    @CsvSource({"CHAINMAIL_HELMET", "CHAINMAIL_CHESTPLATE", "CHAINMAIL_LEGGINGS", "CHAINMAIL_BOOTS"})
    void eachPieceOfChainmailReducesTheFire(String _piece)
    {
        assertEquals(90, DamageReduction.from(m_file, "fire").apply(100, List.of(_piece)), PRECISION);
    }

    @Test
    void aFullChainmailReducesTheFire()
    {
        assertEquals(60, DamageReduction.from(m_file, "fire").apply(100, setOf("CHAINMAIL")), PRECISION);
    }

    @Test
    void ignoresWhatIsNotAnArmor()
    {
        assertEquals(100, DamageReduction.from(m_file, "fire").apply(100, List.of("PLAYER_HEAD", "ELYTRA", "AIR")), PRECISION);
    }

    @Test
    void neverHeals()
    {
        assertEquals(0, new DamageReduction(Map.of("iron_boots", 150.0)).apply(100, List.of("IRON_BOOTS")), PRECISION);
    }
}
