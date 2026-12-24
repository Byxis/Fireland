package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.byxis.fireland.faction.FactionRules;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class BunkerRulesTest
{
    @TempDir
    private Path m_folder;

    @BeforeEach
    void start()
    {
        MockBukkit.mock();
    }

    @AfterEach
    void stop()
    {
        MockBukkit.unmock();
    }

    private BunkerRules load()
    {
        return BunkerRules.load(m_folder, getClass().getClassLoader(),
                FactionRules.load(m_folder, getClass().getClassLoader()), item -> !item.equals("gold"));
    }

    private static Bunker bunker(int _level)
    {
        return new Bunker(1, 1, _level, BunkerSkin.DEFAULT, null, Map.of());
    }

    @Test
    void readsTheShippedLevels()
    {
        BunkerRules rules = load();

        assertEquals("bunker", rules.world());
        assertEquals(5, rules.factionLevel());
        assertEquals(Duration.ofDays(1), rules.skinDelay());
        assertEquals(new BunkerLevel(2, 5, 15000, 0, 1), rules.nextLevelOf(bunker(1)).orElseThrow());
        assertEquals(List.of(15000, 15000, 20000, 28000, 28000, 38000, 38000, 38000, 38000, 38000, 38000, 38000),
                IntStream.rangeClosed(1, 12).mapToObj(level -> rules.nextLevelOf(bunker(level)).orElseThrow().money())
                        .toList());
        assertEquals(List.of(250, 275, 300, 325, 350, 375), IntStream.rangeClosed(7, 12)
                .mapToObj(level -> rules.nextLevelOf(bunker(level)).orElseThrow().tokens()).toList());
        assertEquals(Optional.empty(), rules.nextLevelOf(bunker(13)));
        assertEquals(10, rules.lastLevel().chests());
        assertEquals(8, rules.levelOfChest(5));
        assertEquals(11, rules.skins().size());
        assertEquals(7, rules.products().size());
    }

    @Test
    void aFileWithFewerLevelsKeepsTheHigherBunkers()
    {
        assertEquals(13, load().levelOf(bunker(20)).number());
        assertEquals(Optional.empty(), load().nextLevelOf(bunker(20)));
    }

    @ParameterizedTest
    @CsvSource({"1, 0", "2, 32", "3, 64", "13, 64"})
    void aProductStartsAtItsLevel(int _level, int _quantity)
    {
        Product steak = load().productsOf(Machine.KITCHEN).getFirst();

        assertEquals("steak", steak.item());
        assertEquals(_quantity, steak.quantityAt(_level));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            1: { faction-level: 5   | 1: { faction-level: 99     | bunkers.yml: levels.1.faction-level is not a level of factions.yml
            chests: 2 }             | chests: 0 }                | bunkers.yml: levels.3.chests must be at least 1
            steak: {                | gold: {                    | bunkers.yml: production.gold is not an item
            machine: kitchen        | machine: oven              | bunkers.yml: production.steak.machine is not a machine
            2: 32, 3: 64            | 2: 32, 3: 32               | bunkers.yml: production.steak.quantities.3 must be at least 33
            icon: stone             | icon: nothing              | bunkers.yml: skins.default.icon is not an item of the game
            en: Default             | de: Standard               | bunkers.yml: skins.default.de is unknown
            default: { icon         | plain: { icon              | bunkers.yml: skins must have the skin default
            skin-days: 1            | skin-days: -1              | bunkers.yml: skin-days must be at least 0
            """)
    void aMistakeStopsTheStart(String _before, String _after, String _error) throws IOException
    {
        load();
        Path file = m_folder.resolve("bunkers.yml");
        String content = Files.readString(file);
        int position = content.indexOf(_before);
        Files.writeString(file,
                content.substring(0, position) + _after + content.substring(position + _before.length()));

        assertEquals(_error, assertThrows(IllegalStateException.class, this::load).getMessage());
    }

    @Test
    void thePlacesNeverOverlap()
    {
        assertEquals(new BunkerPlace(0, 0), BunkerPlace.of(1));
        assertEquals(new BunkerPlace(500, 500), BunkerPlace.of(3));
        assertEquals(400, IntStream.rangeClosed(1, 400).mapToObj(BunkerPlace::of).distinct().count());
    }

    @Test
    void aStockStartsWithTheLevelThatMakesIt()
    {
        Product scrap = load().productsOf(Machine.WORKSHOP).getFirst();
        Stock stock = Stock.empty(Instant.EPOCH).settle(scrap, 4, Instant.EPOCH.plus(Duration.ofDays(30)));

        assertEquals(0, stock.count(scrap, 5, Instant.EPOCH.plus(Duration.ofDays(30))));
        assertEquals(16, stock.count(scrap, 5, Instant.EPOCH.plus(Duration.ofDays(30)).plus(Duration.ofHours(12))));
    }
}
