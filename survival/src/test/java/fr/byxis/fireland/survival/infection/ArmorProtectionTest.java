package fr.byxis.fireland.survival.infection;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.survival.SurvivalServer;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ArmorProtectionTest
{
    private static final double PRECISION = 1e-9;

    private final ArmorProtection m_armor = ArmorProtection.from(SurvivalServer.shippedFile("armor.yml"));

    @ParameterizedTest
    @CsvSource({"LEATHER, 0.10", "GOLDEN, 0.15", "CHAINMAIL, 0.25", "COPPER, 0.30", "IRON, 0.40", "DIAMOND, 0.60",
        "NETHERITE, 0.80"})
    void aFullSetGivesTheWholeProtection(String _material, double _protection)
    {
        assertEquals(_protection, m_armor.of(List.of(_material + "_HELMET", _material + "_CHESTPLATE",
                _material + "_LEGGINGS", _material + "_BOOTS")), PRECISION);
    }

    @ParameterizedTest
    @CsvSource({"IRON_HELMET, 0.08", "IRON_CHESTPLATE, 0.16", "IRON_LEGGINGS, 0.10", "IRON_BOOTS, 0.06"})
    void eachPieceHasItsShare(String _piece, double _protection)
    {
        assertEquals(_protection, m_armor.of(List.of(_piece)), PRECISION);
    }

    @Test
    void anythingElseProtectsFromNothing()
    {
        assertEquals(0, m_armor.of(List.of("ELYTRA", "BROWN_DYE", "TURTLE_HELMET")));
        assertEquals(0, m_armor.of(List.of()));
    }
}
