package fr.byxis.fireland.nest.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.nest.definition.EntryCondition;
import fr.byxis.fireland.nest.definition.EntryCondition.Audience;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.NestReward;
import fr.byxis.fireland.nest.definition.Wave;
import fr.byxis.fireland.nest.definition.WaveAction;
import io.papermc.paper.math.Position;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class NestInstallerTest
{
    private static final String UNFINISHED = "soute-du-porte-avion";
    private static final String OLD_NEST = """
            crypte:
              closed: false
              conditions:
                - { type: level, level: 10, scope: leader }
                - { type: has_item, material: COMPASS, display-name: Map, scope: all }
              rewards:
                jetons: { amount: 7 }
                xp: 300
                commands:
                  - { command: wm give Player oeilarrache, cooldown: none }
                  - luckperms user Player permission set fireland.pet.martyr true
              hub: { position: { world: essaim, x: 1.5, y: 2.0, z: 3 } }
              entry: { position: { world: newmap, x: 4, y: 5, z: 6 } }
              reset: { position: { world: essaim, x: 7, y: 7, z: 7 } }
              start: { position: { world: essaim, x: 8, y: 8.0, z: 8 } }
              solo: { position: { world: essaim, x: 9, y: 9, z: 9 } }
              key: { position: { world: essaim, x: 0, y: 1, z: 0 } }
              difficulty:
                '1': { position: { x: 1, y: 1, z: 1.0 } }
                '2': { position: { x: 2, y: 2, z: 2.0 } }
                '3': { position: { x: 3, y: 3, z: 3.0 } }
              spawners:
                crypt1:
                  type: Infecte
                  amount: 3
                  command: 'essaim setblock 1  2 3 redstone_block'
                  activation-delay: 2
                  spawn-delay: 0.5
                  position: { x: -10, y: 20, z: 30 }
                  affected-by-difficulty: true
            """;

    @TempDir
    private Path m_data;
    private Path m_legacy;
    private NestInstaller m_installer;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        m_legacy = m_data.resolve("essaim.yml");
        m_installer = new NestInstaller(m_data, m_legacy);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private NestReading read(String _id)
    {
        return new NestFiles(m_installer.folder(), new NestReader(item -> true, monster -> true)).read(_id);
    }

    private static String shipped(String _id) throws IOException
    {
        try (InputStream stream = NestInstaller.class.getClassLoader().getResourceAsStream("nests/" + _id + ".yml"))
        {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void writesTheShippedFilesWithoutChangingALine() throws IOException
    {
        assertEquals(List.of(), m_installer.install());

        for (String id : NestInstaller.SHIPPED)
        {
            assertEquals(shipped(id), Files.readString(m_installer.folder().resolve(id + ".yml")), id);
        }
    }

    @Test
    void everyFinishedNestIsValid()
    {
        m_installer.install();

        for (String id : NestInstaller.SHIPPED)
        {
            NestReading reading = read(id);
            assertEquals(id.equals(UNFINISHED), reading.nest().isEmpty(), id + reading.mistakes());
        }
    }

    @ParameterizedTest
    @CsvSource({"immeuble-infeste, 10", "station-de-traitement-des-eaux, 10", "usine-portuaire, 15", "crypte, 20",
        "entrepot-militaire, 20", "hangar-silencieux, 40", "centrale-nucleaire, 50", "station-petroliere, 60",
        "bunker-de-latus, 80", "laboratoire, 80", "antre-de-la-pondeuse, 90", "abysses, 100"})
    void asksEveryoneForTheLevelOfTheNest(String _id, int _level)
    {
        m_installer.install();

        assertTrue(read(_id).nest().orElseThrow().conditions().contains(new EntryCondition.Level(_level, Audience.ALL)));
    }

    @Test
    void asksForALevelInTheShipHoldToo() throws IOException
    {
        assertTrue(shipped(UNFINISHED).contains("- type: level\n  minimum: 60\n  who: all\n"));
    }

    @Test
    void keepsTheShippedLevelWhenTheOldFileHasNone() throws IOException
    {
        Files.writeString(m_legacy, OLD_NEST.replace("    - { type: level, level: 10, scope: leader }\n", ""));

        m_installer.install();

        assertEquals(List.of(new EntryCondition.Level(20, Audience.ALL), new EntryCondition.Item("COMPASS", Audience.ALL)),
                read("crypte").nest().orElseThrow().conditions());
    }

    @Test
    void neverReplacesTheFilesOfTheServer() throws IOException
    {
        m_installer.install();
        Path file = m_installer.folder().resolve("crypte.yml");
        Files.writeString(file, "name: changed");

        m_installer.install();

        assertEquals("name: changed", Files.readString(file));
    }

    @Test
    void copiesTheOldFileOverTheShippedOne() throws IOException
    {
        Files.writeString(m_legacy, OLD_NEST);

        List<String> doubts = m_installer.install();

        assertEquals(List.of("crypte: the condition asks for any COMPASS, without the name Map"), doubts);
        Nest nest = read("crypte").nest().orElseThrow();
        assertTrue(nest.isOpen());
        assertEquals("Crypt", nest.name().english());
        assertEquals(List.of(new EntryCondition.Level(10, Audience.LEADER),
                new EntryCondition.Item("COMPASS", Audience.ALL)), nest.conditions());
        assertEquals(new NestReward(7, 300, "torn_eye", "fireland.pet.martyr"), nest.reward());
        assertEquals(Position.fine(1.5, 2, 3), nest.hall());
        assertEquals("newmap", nest.entrance().world());
        assertEquals(Position.fine(4, 5, 6), nest.entrance().at());
        assertEquals(List.of(Position.block(7, 7, 7), Position.block(8, 8, 8), Position.block(9, 9, 9)),
                List.of(nest.signals().reset(), nest.signals().start(), nest.signals().solo()));
        assertEquals(List.of(Position.block(1, 1, 1), Position.block(2, 2, 2), Position.block(3, 3, 3)),
                nest.signals().difficulties());
        assertNull(nest.key());
        assertEquals(Map.of("crypt1", new Wave("Infecte", 3, true, Position.fine(-10, 20, 30), 2, 0.5, 1,
                List.of(new WaveAction.Command("essaim setblock 1 2 3 redstone_block")))), nest.waves());
    }

    @Test
    void keepsTheShippedPositionWhenTheOldOneIsWrong() throws IOException
    {
        Files.writeString(m_legacy, OLD_NEST.replace("x: 9,", "x: 9 9 9,"));

        List<String> doubts = m_installer.install();

        assertEquals("crypte: solo.position.x is not a number, so the position is not copied: 9 9 9", doubts.getLast());
        assertEquals(Position.block(67, 180, -413), read("crypte").nest().orElseThrow().signals().solo());
    }

    @Test
    void closesTheNestsUnderConstruction() throws IOException
    {
        Files.writeString(m_legacy, OLD_NEST.replace("crypte:", "abysses:"));

        m_installer.install();

        assertFalse(read("abysses").nest().orElseThrow().isOpen());
    }

    @Test
    void theAbyssesAskTheLeaderForAnAmethystShard() throws IOException
    {
        Files.writeString(m_legacy, OLD_NEST.replace("crypte:", "abysses:").replaceAll("(?s)  conditions:.*?(?=  rewards:)", ""));

        m_installer.install();

        assertEquals(List.of(new EntryCondition.Level(100, Audience.ALL),
                        new EntryCondition.Item("AMETHYST_SHARD", Audience.LEADER)),
                read("abysses").nest().orElseThrow().conditions());
    }

    @Test
    void tellsWhatItCannotCopy() throws IOException
    {
        Files.writeString(m_legacy, OLD_NEST.replace("crypte:", "Crypte Étrange:")
                + OLD_NEST.replace("wm give Player oeilarrache", "give Player diamond"));

        List<String> doubts = m_installer.install();

        assertTrue(doubts.getFirst().startsWith("Crypte Étrange: not copied"));
        assertEquals("crypte: the reward is not copied: give Player diamond", doubts.getLast());
    }

    @Test
    void readsTheOldFileInSpiteOfAWrongEncoding() throws IOException
    {
        Files.writeString(m_legacy, "territoire-du-y\u00C5\u008Dkai: { day: 1 }\n" + OLD_NEST);

        List<String> doubts = m_installer.install();

        assertTrue(doubts.getFirst().startsWith("territoire-du-y\u00C5kai: not copied"));
        assertTrue(read("crypte").nest().orElseThrow().isOpen());
    }

    @Test
    void closesANestThatThePluginDoesNotKnowUntilItHasAName() throws IOException
    {
        Files.writeString(m_legacy, OLD_NEST.replace("crypte:", "phare:"));

        m_installer.install();

        assertEquals(List.of("name is missing", "name.fr is missing or empty", "name.en is missing or empty",
                "icon is missing", "rating must be a whole number between 1 and 12"),
                read("phare").mistakes());
    }
}
