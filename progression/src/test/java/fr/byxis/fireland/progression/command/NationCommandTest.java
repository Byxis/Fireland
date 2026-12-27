package fr.byxis.fireland.progression.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.token.TokenCashier;
import fr.byxis.fireland.progression.ProgressionPermission;
import fr.byxis.fireland.progression.ProgressionServer;
import fr.byxis.fireland.progression.nation.ChoiceRight;
import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.progression.nation.NationDialog;
import fr.byxis.fireland.progression.nation.NationShop;
import fr.byxis.fireland.progression.nation.Nations;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class NationCommandTest
{
    @TempDir
    private Path m_folder;

    private ProgressionServer m_server;
    private Nations m_nations;
    private PlayerMock m_staff;
    private PlayerMock m_player;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new ProgressionServer(m_folder);
        EconomyServer economy = m_server.economy();
        m_nations = m_server.nations();
        NationShop shop = new NationShop(m_nations, economy.wallet(), economy.tokens(),
                new TokenCashier(economy.tokens(), economy.messages()), economy.messages());
        economy.register(new NationCommand(economy.commandSupport(),
                new NationDialog(m_nations, shop, economy.messages()), m_nations));
        m_staff = economy.join("Staff");
        economy.allow(m_staff, ProgressionPermission.NATION_MANAGE);
        m_player = economy.join("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    @Test
    void theStaffOffersAChangeOfNation() throws CommandSyntaxException
    {
        m_nations.choose(m_player, Nation.STATE);

        assertEquals(List.of("progression.nation.allowed"), run(m_staff, "nation allow Anna"));
        assertEquals(List.of("progression.nation.offered"), EconomyServer.read(m_player));
        assertEquals(ChoiceRight.BOUGHT, m_nations.allegianceOf(m_player).right());
        assertTrue(m_nations.choose(m_player, Nation.OUTCASTS));
    }

    @Test
    void aPlayerWhoCanAlreadyChooseReceivesNothing() throws CommandSyntaxException
    {
        assertEquals(List.of("progression.nation.already-allowed"), run(m_staff, "nation allow Anna"));
        assertEquals(List.of(), EconomyServer.read(m_player));
        assertEquals(ChoiceRight.FIRST, m_nations.allegianceOf(m_player).right());
    }

    @Test
    void anAbsentPlayerIsRefused() throws CommandSyntaxException
    {
        assertEquals(List.of("command.not-connected"), run(m_staff, "nation allow Nobody"));
    }

    @Test
    void aPlayerCannotOfferAChange()
    {
        assertThrows(CommandSyntaxException.class, () -> run(m_player, "nation allow Staff"));
    }

    private List<String> run(PlayerMock _sender, String _command) throws CommandSyntaxException
    {
        return m_server.economy().run(_sender, _command);
    }
}
