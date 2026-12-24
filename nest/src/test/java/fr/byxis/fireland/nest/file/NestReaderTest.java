package fr.byxis.fireland.nest.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.nest.definition.Entrance;
import fr.byxis.fireland.nest.definition.EntryCondition;
import fr.byxis.fireland.nest.definition.EntryCondition.Audience;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.NestKey;
import fr.byxis.fireland.nest.definition.NestName;
import fr.byxis.fireland.nest.definition.NestReward;
import fr.byxis.fireland.nest.definition.Opening;
import fr.byxis.fireland.nest.definition.Signals;
import fr.byxis.fireland.nest.definition.Wave;
import fr.byxis.fireland.nest.definition.WaveAction;
import io.papermc.paper.math.Position;
import java.time.DayOfWeek;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class NestReaderTest
{
    private static final String COMPLETE = """
            name: { fr: Crypte, en: Crypt }
            icon: SKELETON_SKULL
            rating: 6
            open: true
            opening: { days: [SUNDAY], wait: 180d }
            conditions:
              - { type: level, minimum: 10, who: leader }
              - { type: item, item: COMPASS, who: all }
            rewards: { tokens: 18, experience: 500, item: trophy, pet: fireland.pet.martyr }
            key: { item: crypt_key, door: 152 171 -228 }
            places:
              hall: 64.5 171 -433
              entrance: { world: world, at: 311 65 -207 }
            signals:
              reset: 62 176 -419
              start: 64 180 -413
              solo: 67 180 -413
              difficulty: [63 176 -387, 65 176 -387, 67 176 -387]
            waves:
              crypt1:
                monster: Infecte
                amount: 10
                follows-group-size: true
                at: 1 2.5 3
                first-delay: 3
                delay: 0.5
                delay-factor: 0.9
                actions: [essaim setblock 1 2 3 redstone_block, wait 2s, say Next room]
            """;

    private final NestReader m_reader = new NestReader(Set.of("trophy", "crypt_key")::contains, "Infecte"::equals);

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private NestReading read(String _content) throws InvalidConfigurationException
    {
        YamlConfiguration values = new YamlConfiguration();
        values.loadFromString(_content);
        return m_reader.read("crypte", values);
    }

    @Test
    void readsEveryValue() throws InvalidConfigurationException
    {
        Wave wave = new Wave("Infecte", 10, true, Position.fine(1, 2.5, 3), 3, 0.5, 0.9,
                List.of(new WaveAction.Command("essaim setblock 1 2 3 redstone_block"),
                        new WaveAction.Pause(Duration.ofSeconds(2)), new WaveAction.Command("say Next room")));
        Nest expected = new Nest("crypte", new NestName("Crypte", "Crypt"), Material.SKELETON_SKULL, 6, true,
                new Opening(Set.of(DayOfWeek.SUNDAY), Duration.ofDays(180)),
                List.of(new EntryCondition.Level(10, Audience.LEADER), new EntryCondition.Item("COMPASS", Audience.ALL)),
                new NestReward(18, 500, "trophy", "fireland.pet.martyr"),
                new NestKey("crypt_key", Position.block(152, 171, -228)), Position.fine(64.5, 171, -433),
                new Entrance("world", Position.fine(311, 65, -207)),
                new Signals(Position.block(62, 176, -419), Position.block(64, 180, -413), Position.block(67, 180, -413),
                        List.of(Position.block(63, 176, -387), Position.block(65, 176, -387),
                                Position.block(67, 176, -387))),
                Map.of("crypt1", wave));

        NestReading reading = read(COMPLETE);

        assertEquals(List.of(), reading.mistakes());
        assertEquals(List.of(), reading.warnings());
        assertEquals(expected, reading.nest().orElseThrow());
    }

    @Test
    void opensWithoutWhatIsOptional() throws InvalidConfigurationException
    {
        NestReading reading = read("""
                name: { fr: Crypte, en: Crypt }
                icon: SKELETON_SKULL
                rating: 6
                rewards: { tokens: 4 }
                places: { hall: 1 2 3, entrance: { world: world, at: 4 5 6 } }
                signals: { reset: 1 1 1, start: 2 2 2 }
                waves: { crypt1: { monster: Infecte, amount: 1, at: 1 2 3 } }
                """);

        Nest nest = reading.nest().orElseThrow();
        assertEquals(new Opening(Set.of(), null), nest.opening());
        assertEquals(new NestReward(4, 0, null, null), nest.reward());
        assertEquals(1, nest.waves().get("crypt1").delayFactor());
        assertNull(nest.key());
        assertNull(nest.signals().solo());
        assertEquals(List.of(), nest.signals().difficulties());
        assertEquals(3, reading.warnings().size());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            fr: Crypte                 | fr: ''                | name.fr is missing or empty
            SKELETON_SKULL             | Skull                 | icon must be an item of Minecraft, in capital letters
            rating: 6                  | rating: 13            | rating must be a whole number between 1 and 12
            open: true                 | open: maybe           | open must be true or false
            open: true                 | opened: true          | opened is unknown
            days: [SUNDAY]             | days: [HOLIDAY]       | opening.days has an unknown day, HOLIDAY
            wait: 180d                 | wait: long            | opening.wait must be a duration such as 30s, 15m, 1h or 7d
            minimum: 10                | minimum: 0            | conditions[1].minimum must be a whole number of 1 or more
            who: leader                | who: friend           | conditions[1].who must be leader or all
            type: level, minimum: 10   | type: age             | conditions[1].type must be level or item
            item: COMPASS              | item: WATCH           | conditions[2].item is neither in the catalog nor in Minecraft, WATCH
            tokens: 18                 | tokens: many          | rewards.tokens must be a whole number of 0 or more
            item: trophy               | item: medal           | rewards.item is not in the catalog, medal
            item: crypt_key            | item: pass            | key.item is not in the catalog, pass
            152 171 -228               | 152.5 171 -228        | key.door must be the position of a block such as 12 -6 40
            hall: 64.5 171 -433        | hall: 64.5 171        | places.hall must be a position such as 12 -6 40.5
            world: world,              |                       | places.entrance.world is missing or empty
            start: 64 180 -413         |                       | signals.start is missing
            ', 67 176 -387]'           | ]                     | signals.difficulty must be a list of 3 positions of blocks
            monster: Infecte           | monster: Zombie       | waves.crypt1.monster is unknown to MythicMobs, Zombie
            amount: 10                 | amount: 0             | waves.crypt1.amount must be a whole number of 1 or more
            delay: 0.5                 | delay: -1             | waves.crypt1.delay must be a number of 0 or more
            wait 2s                    | wait 2                | waves.crypt1.actions has a pause that is not a duration such as 30s, 15m, 1h or 7d: wait 2
            """)
    void closesTheNestAtTheFirstMistake(String _right, String _wrong, String _mistake)
            throws InvalidConfigurationException
    {
        assertTrue(COMPLETE.contains(_right), _right);

        NestReading reading = read(COMPLETE.replace(_right, _wrong == null ? "" : _wrong));

        assertEquals(List.of(_mistake), reading.mistakes());
        assertTrue(reading.nest().isEmpty());
    }

    @Test
    void findsEveryMistakeOfAnUnfinishedNest() throws InvalidConfigurationException
    {
        NestReading reading = read("name: { fr: Crypte, en: Crypt }");

        assertEquals(List.of("places is missing", "icon is missing", "rating must be a whole number between 1 and 12",
                "rewards is missing", "places.hall is missing", "places.entrance is missing",
                "places.entrance.world is missing or empty", "places.entrance.at is missing", "signals is missing",
                "signals.reset is missing", "signals.start is missing", "waves is missing", "waves has no wave"),
                reading.mistakes());
    }
}
