package fr.byxis.fireland.nest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.nest.file.NestInstaller;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class NestModuleTest
{
    private static final Path RESOURCES = Path.of("src/main/resources/nests");

    private NestServer m_server;
    private NestModule m_module;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new NestServer();
        EconomyServer economy = m_server.economy();
        Plugin plugin = economy.plugin();
        plugin.getConfig().setDefaults(
                YamlConfiguration.loadConfiguration(Path.of("../src/main/resources/config.yml").toFile()));
        ItemCatalog items = new ItemCatalog(NestInstaller.SHIPPED.stream().flatMap(NestModuleTest::itemsOf).distinct()
                .collect(Collectors.toMap(Function.identity(), id -> ItemCategory.values()[0])), List.of());
        m_module = new NestModule(plugin, economy.database().get(), economy.messages(), economy.players(),
                new Sessions(economy.events(), EconomyServer.logger()), economy.tokens(), items,
                new Travels(plugin, economy.messages()), m_server.links());
        m_module.start();
        m_module.commands().forEach(economy::register);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private static Stream<String> itemsOf(String _nest)
    {
        YamlConfiguration file = YamlConfiguration.loadConfiguration(RESOURCES.resolve(_nest + ".yml").toFile());
        return Stream.of("rewards.item", "key.item").filter(file::isString).map(file::getString);
    }

    @Test
    void createsTheFilesOfTheNests() throws IOException
    {
        try (Stream<Path> files = Files.list(m_server.economy().plugin().getDataPath().resolve("nests")))
        {
            assertEquals(NestInstaller.SHIPPED.size(), files.count());
        }
    }

    @Test
    void bringsTheGroupsBackWhenTheServerStops() throws CommandSyntaxException
    {
        PlayerMock anna = m_server.join("Anna");

        m_server.economy().run(m_server.economy().get().getConsoleSender(), "essaim forcejoin laboratoire Anna");
        assertEquals(m_server.world(), anna.getWorld());
        assertTrue(m_module.isInNest(anna));

        m_module.stop();
        assertEquals(m_server.overworld(), anna.getWorld());
        assertFalse(m_module.isInNest(anna));
    }

    @Test
    void takesAPlayerOutOfTheirGroupWithoutMovingThem() throws CommandSyntaxException
    {
        PlayerMock anna = m_server.join("Anna");
        assertEquals(Optional.empty(), m_module.leaveGroup(anna));
        m_server.economy().run(m_server.economy().get().getConsoleSender(), "essaim forcejoin laboratoire Anna");

        Location exit = m_module.leaveGroup(anna).orElseThrow();

        assertEquals(m_server.overworld(), exit.getWorld());
        assertEquals(m_server.world(), anna.getWorld());
        assertEquals(Optional.empty(), m_module.leaveGroup(anna));
    }

    @Test
    void showsTheCalendar()
    {
        PlayerMock anna = m_server.join("Anna");

        m_module.calendar().open(anna, null);

        assertTrue(EconomyServer.hasMenu(anna));
    }
}
