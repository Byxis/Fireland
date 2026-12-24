package fr.byxis.fireland.nest.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.nest.NestPermission;
import fr.byxis.fireland.nest.NestServer;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.entry.EntryMessages;
import fr.byxis.fireland.nest.entry.NestFrames;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.NestWorld;
import fr.byxis.fireland.nest.file.NestEditor;
import fr.byxis.fireland.nest.file.NestFiles;
import fr.byxis.fireland.nest.file.NestReader;
import fr.byxis.fireland.nest.file.Nests;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.ItemFrame;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class NestCommandTest
{
    private static final String CONTENT = """
            name: { fr: Crypte, en: Crypt }
            icon: SKELETON_SKULL
            rating: 6
            open: true
            rewards: { tokens: 4 }
            places: { hall: 1 20 3, entrance: { world: world, at: 4 65 6 } }
            signals: { reset: 1 11 1, start: 2 12 2 }
            waves:
              crypt1: { monster: Infecte, amount: 10, at: 1 2 3, follows-group-size: true }
            """;

    @TempDir
    private Path m_folder;
    private NestServer m_server;
    private Nests m_nests;
    private NestFrames m_frames;
    private CommandSender m_console;
    private PlayerMock m_anna;

    @BeforeEach
    void setUp() throws SQLException, IOException
    {
        m_server = new NestServer();
        Files.writeString(m_folder.resolve("crypte.yml"), CONTENT);
        NestFiles files = new NestFiles(m_folder, new NestReader(item -> true, monster -> true));
        m_nests = new Nests(files, EconomyServer.logger());
        m_frames = new NestFrames(m_server.economy().plugin());
        m_server.economy().register(new NestCommand(m_server.economy().commandSupport(), m_nests,
                new NestEditor(files, m_nests), m_server.expeditions(), m_server.waves(), new NestWorld("essaim"),
                m_server.doorway(), new EntryMessages(m_server.economy().messages(), m_server.items()), m_frames,
                EconomyServer.logger()));
        m_console = m_server.economy().get().getConsoleSender();
        m_anna = m_server.joinInside("Anna");
        m_server.allow(m_anna, NestPermission.MANAGE.path());
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private String type(CommandSender _sender, String _command) throws CommandSyntaxException
    {
        return String.join(" ", m_server.economy().run(_sender, "essaim " + _command)).replace("nest.command.", "");
    }

    private Expedition group()
    {
        Expedition group = m_server.open(m_nests.find("crypte").orElseThrow(), m_anna);
        EconomyServer.read(m_anna);
        return group;
    }

    private Expedition startedGroup()
    {
        Expedition group = group();
        m_server.expeditions().start(group, Difficulty.ESCAPE);
        EconomyServer.read(m_anna);
        return group;
    }

    @Test
    void isForTheStaffAndTheMapOnly()
    {
        PlayerMock ben = m_server.join("Ben");

        assertThrows(CommandSyntaxException.class, () -> type(ben, "finish crypte"));
    }

    @Test
    void theMapPlacesABlock() throws CommandSyntaxException
    {
        assertEquals("block-placed", type(m_console, "setblock 5 -6 -7 redstone_block"));
        assertEquals(Material.REDSTONE_BLOCK, m_server.world().getBlockAt(5, -6, -7).getType());
        assertEquals("unknown-block", type(m_console, "setblock 5 -6 -7 diamond_sword"));
    }

    @Test
    void theMapStartsAWaveForTheSizeOfTheGroup() throws CommandSyntaxException
    {
        startedGroup();

        assertEquals("wave.started", type(m_console, "spawner activate crypte crypt1"));
        assertEquals("wave.running", type(m_console, "spawner activate crypte crypt1"));
        IntStream.range(0, 20).forEach(tick -> m_server.waves().tick());
        assertEquals(8, m_server.monsters().size());

        assertEquals("wave.stopped", type(m_console, "spawner stop crypte crypt1"));
        assertEquals("wave.not-running", type(m_console, "spawner stop crypte crypt1"));
        assertEquals(List.of(), m_server.monsters());
        assertEquals("wave.unknown", type(m_console, "spawner activate crypte crypt9"));
    }

    @Test
    void theMapEndsTheExpeditionAndStartsTheSideMission() throws CommandSyntaxException
    {
        assertEquals("no-expedition", type(m_console, "finish crypte"));
        Expedition group = startedGroup();

        assertEquals("no-side-mission", type(m_console, "unfinish crypte"));
        assertEquals("won", type(m_console, "finish crypte"));
        assertEquals("side-mission", type(m_console, "unfinish crypte"));
        assertEquals(Expedition.State.SIDE_MISSION, group.state());
    }

    @Test
    void resetPutsTheRoomsBack() throws CommandSyntaxException
    {
        assertEquals("reset", type(m_console, "reset crypte"));
        assertEquals(Material.REDSTONE_BLOCK, m_server.world().getBlockAt(1, 11, 1).getType());
    }

    @ParameterizedTest
    @ValueSource(strings = {"finish", "unfinish", "reset", "info", "open", "close", "remove", "spawner list"})
    void anUnknownNestIsRefused(String _command) throws CommandSyntaxException
    {
        assertEquals("unknown-nest", type(m_console, _command + " cave"));
    }

    @Test
    void closeBringsTheGroupBackAndOpenIsWrittenInTheFile() throws CommandSyntaxException
    {
        group();

        assertEquals("closed", type(m_console, "close crypte"));
        assertEquals(m_server.overworld(), m_anna.getWorld());
        assertFalse(m_nests.find("crypte").orElseThrow().isOpen());
        assertEquals("opened", type(m_console, "open crypte"));
        assertTrue(m_nests.find("crypte").orElseThrow().isOpen());
    }

    @Test
    void removeAsksFirstAndWaitsForTheGroup() throws CommandSyntaxException
    {
        group();

        assertEquals("remove-confirm", type(m_console, "remove crypte"));
        assertEquals("occupied", type(m_console, "remove crypte confirm"));
        m_server.expeditions().close("crypte");
        assertEquals("removed", type(m_console, "remove crypte confirm"));
        assertEquals("unknown-nest", type(m_console, "info crypte"));
    }

    @Test
    void aNewNestTellsWhatIsMissing() throws CommandSyntaxException
    {
        assertTrue(type(m_console, "create cave").startsWith("saved broken broken"));
        assertTrue(type(m_console, "open cave").startsWith("saved broken broken"));
        assertEquals("already-exists", type(m_console, "create cave"));
        assertEquals("invalid-name", type(m_console, "create Cave"));
    }

    @Test
    void aPlayerMovesThePlacesAndCreatesTheWaves() throws CommandSyntaxException
    {
        assertEquals("saved", type(m_anna, "set hub 10.5 30 -4 crypte"));
        assertEquals("saved", type(m_anna, "set key 1 2 3 crypte").split(" ")[0]);
        assertEquals("saved", type(m_anna, "spawner create crypte crypt2 Blinde 5 3 0.5 true essaim finish crypte")
                .split(" ")[0]);
        assertEquals("invalid-name", type(m_anna, "spawner create crypte crypt.2 Blinde 5 3 0.5 true"));
        assertEquals("command.players-only", type(m_console, "set hub 10.5 30 -4 crypte"));
    }

    @Test
    void aGroupKeepsItsNestWhenTheFileChanges() throws CommandSyntaxException, IOException
    {
        startedGroup();
        Files.writeString(m_folder.resolve("crypte.yml"), "name: [");

        assertEquals("reloaded broken", type(m_console, "reload"));
        assertEquals("wave.started", type(m_console, "spawner activate crypte crypt1"));
        assertEquals("won", type(m_console, "finish crypte"));
    }

    @Test
    void tellsWhoIsInside() throws CommandSyntaxException
    {
        assertEquals("info.free warning warning warning", type(m_console, "info crypte"));
        startedGroup();
        type(m_console, "spawner activate crypte crypt1");

        assertEquals("info.group info.difficulty info.waves warning warning warning", type(m_console, "info crypte"));
        assertEquals("wave.line", type(m_console, "spawner list crypte"));
    }

    @Test
    void addsAPlayerAndBringsThemBack() throws CommandSyntaxException
    {
        PlayerMock ben = m_server.join("Ben");
        Expedition group = group();

        assertEquals("joined", type(m_console, "forcejoin crypte Ben"));
        assertTrue(group.members().contains(ben.getUniqueId()));
        assertEquals("nest.refused.message", type(m_console, "forcejoin crypte Ben"));
        assertEquals("kicked", type(m_console, "forcekick Ben"));
        assertEquals("not-inside", type(m_console, "forcekick Ben"));
        assertEquals(m_server.overworld(), ben.getWorld());
    }

    @Test
    void marksTheFrameInFrontOfThePlayer() throws CommandSyntaxException
    {
        assertEquals("no-frame", type(m_anna, "frame crypte"));
        ItemFrame frame = m_server.overworld().spawn(new Location(m_server.overworld(), 0, 20, 0), ItemFrame.class);
        NestServer.lookAt(m_anna, frame);

        assertEquals("frame-marked", type(m_anna, "frame crypte"));
        assertEquals(Optional.of("crypte"), m_frames.nestOf(frame));
    }
}
