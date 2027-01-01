package fr.byxis.fireland.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.TestMessages;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ItemsCommandTest
{
    private ServerMock m_server;
    private CommandRunner m_commands;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        CustomItem plan = new CustomItem(Material.PAPER, 0, 16, Component.text("Plan"), List.of());
        ItemCatalog catalog = new ItemCatalog(Map.of("plan_colt", ItemCategory.PLAN, "colt", ItemCategory.FIREARM),
                List.of(new CustomItemProvider(Map.of("plan_colt", plan), Logger.getAnonymousLogger()),
                        new WeaponItemProvider(Map.of("colt", new MechanicsItem(MechanicsKind.WEAPON, "Colt1911")),
                                item -> Optional.empty())));
        m_commands = new CommandRunner(new ItemsCommand(catalog, TestMessages.create(), List.of()));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void givesOneItemToThePlayer() throws CommandSyntaxException
    {
        PlayerMock staff = staff();
        PlayerMock player = m_server.addPlayer("Ben");

        assertEquals(List.of("items.give.done"), m_commands.run(staff, "items give Ben plan_colt"));
        assertEquals(1, held(player));
    }

    @Test
    void givesTheAmountFromTheConsole() throws CommandSyntaxException
    {
        PlayerMock player = m_server.addPlayer("Ben");

        assertEquals(List.of("items.give.done"),
                m_commands.run(m_server.getConsoleSender(), "items give Ben plan_colt 40"));
        assertEquals(40, held(player));
    }

    @Test
    void saysWhyNothingWasGiven() throws CommandSyntaxException
    {
        PlayerMock staff = staff();
        PlayerMock player = m_server.addPlayer("Ben");

        assertEquals(List.of("items.give.offline"), m_commands.run(staff, "items give Anna plan_colt"));
        assertEquals(List.of("items.give.unknown"), m_commands.run(staff, "items give Ben car"));
        assertEquals(List.of("items.give.broken"), m_commands.run(staff, "items give Ben colt"));
        assertEquals(List.of("items.give.full"), m_commands.run(staff, "items give Ben plan_colt 2304"));
        assertEquals(0, held(player));
    }

    @Test
    void isRefusedWithoutThePermission()
    {
        PlayerMock player = m_server.addPlayer("Ben");

        assertThrows(CommandSyntaxException.class, () -> m_commands.run(player, "items give Ben plan_colt"));
        assertEquals(0, held(player));
    }

    private PlayerMock staff()
    {
        PlayerMock staff = m_server.addPlayer("Carl");
        staff.setOp(true);
        return staff;
    }

    private static int held(PlayerMock _player)
    {
        return Arrays.stream(_player.getInventory().getStorageContents()).filter(Objects::nonNull)
                .mapToInt(ItemStack::getAmount).sum();
    }
}
