package fr.byxis.fireland.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class FactionRulesTest
{
    @TempDir
    private Path m_folder;

    private final Faction m_faction = Faction.found(1, "Loups", UUID.randomUUID(), Instant.EPOCH);

    @Test
    void readsTheShippedFile()
    {
        FactionRules rules = FactionRules.load(m_folder, getClass().getClassLoader());

        assertEquals(1000, rules.creationPrice());
        assertEquals(10, rules.playerLevel());
        assertEquals(Duration.ofMinutes(20), rules.invitation());
        assertEquals(new FactionLevel(3, 2000), rules.levelOf(m_faction));
        assertEquals(1000, rules.levelOf(m_faction).renamePrice());
        assertEquals(new FactionLevel(4, 3000), rules.nextLevelOf(m_faction).orElseThrow());
        assertEquals(new FactionLevel(30, 100000), rules.levelOf(m_faction.withLevel(10)));
        assertEquals(new FactionLevel(35, 200000), rules.levelOf(m_faction.withLevel(11)));
        assertTrue(rules.nextLevelOf(m_faction.withLevel(11)).isEmpty());
        assertEquals(new PerkOffer(12000, 4), rules.offer(Perk.SKINS));
        assertEquals(new PerkOffer(3000, 3), rules.offer(Perk.FACTION_CHAT));
        assertEquals("csp.skin.Faction", rules.skinPermission());
    }

    @ParameterizedTest
    @EnumSource(Perk.class)
    void everyPerkCanBePaidAtItsLevel(Perk _perk)
    {
        FactionRules rules = FactionRules.load(m_folder, getClass().getClassLoader());
        PerkOffer offer = rules.offer(_perk);

        assertTrue(offer.price() <= rules.levelOf(m_faction.withLevel(offer.level())).money());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            creation-price: -1                                | factions.yml: creation-price must be at least 1
            invitation-minutes: 0                             | factions.yml: invitation-minutes must be at least 1
            price: 5                                          | factions.yml: price is unknown
            levels: { 1: { members: 3, money: 5000 } }        | factions.yml: levels.1.members must be at least 4
            levels: { 13: { members: 90, money: 200000 } }    | factions.yml: levels.13 must follow the previous level
            perks: { names: { price: 15001 } }                | factions.yml: perks.names.price must not exceed what the treasury holds at the level 5
            perks: { names: { level: 12 } }                   | factions.yml: perks.names.level must be at most 11
            perks: { fly: { price: 1, level: 1 } }            | factions.yml: perks.fly is unknown
            """)
    void aMistakeStopsTheStart(String _content, String _error) throws IOException
    {
        Files.writeString(m_folder.resolve("factions.yml"), _content);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> FactionRules.load(m_folder, getClass().getClassLoader()));

        assertEquals(_error, error.getMessage());
    }
}
