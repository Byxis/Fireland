package fr.byxis.fireland.hub.staff;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.items.ItemProvider;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class StaffCommandsTest
{
    private static final Component PLAN = Component.text("Plan");

    private ServerMock m_server;
    private PlayerMock m_player;
    private CommandRunner m_commands;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_player = m_server.addPlayer();
        m_player.setOp(true);
        CommandSupport support = new CommandSupport(TestMessages.create(), null);
        ItemCatalog items = new ItemCatalog(Map.of("plan", ItemCategory.values()[0]), List.of(new PaperProvider()));
        m_commands = new CommandRunner(new VisionCommand(support), new FlySpeedCommand(support),
                new RenameCommand(support, items), new StackCommand(support));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void assertSays(String _message, String _command) throws CommandSyntaxException
    {
        assertEquals(List.of(_message), m_commands.run(m_player, _command));
    }

    private Component nameInHand()
    {
        return m_player.getInventory().getItemInMainHand().getItemMeta().customName();
    }

    private void hold(ItemStack _item)
    {
        m_player.getInventory().setItemInMainHand(_item);
    }

    @ParameterizedTest
    @ValueSource(strings = {"n", "speedfly", "speedfly 2", "rename", "rename A name", "stack"})
    void refusesTheConsoleAndThePlayersWithoutPermission(String _command) throws CommandSyntaxException
    {
        m_player.setOp(false);

        assertThrows(CommandSyntaxException.class, () -> m_commands.run(m_player, _command));
        assertEquals(List.of("command.players-only"), m_commands.run(m_server.getConsoleSender(), _command));
    }

    @Test
    void turnsTheNightVisionOnThenOff() throws CommandSyntaxException
    {
        assertSays("staff.vision.enabled", "n");
        assertTrue(m_player.getPotionEffect(PotionEffectType.NIGHT_VISION).isInfinite());

        assertSays("staff.vision.disabled", "n");
        assertNull(m_player.getPotionEffect(PotionEffectType.NIGHT_VISION));
    }

    @Test
    void replacesTheNightVisionOfTheGoggles() throws CommandSyntaxException
    {
        m_player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 800, 2));

        assertSays("staff.vision.enabled", "n");

        assertTrue(m_player.getPotionEffect(PotionEffectType.NIGHT_VISION).isInfinite());
    }

    @Test
    void changesTheSpeedOfTheFlightThenGivesBackTheNormalOne() throws CommandSyntaxException
    {
        m_player.setAllowFlight(true);

        assertSays("staff.fly.changed", "speedfly 10");
        assertEquals(1, m_player.getFlySpeed());

        assertSays("staff.fly.changed", "speedfly");
        assertEquals(0.1f, m_player.getFlySpeed());
    }

    @Test
    void refusesASpeedToAPlayerWhoCannotFly() throws CommandSyntaxException
    {
        assertSays("staff.fly.not-allowed", "speedfly 10");

        assertEquals(0.1f, m_player.getFlySpeed());
        assertFalse(m_player.isFlying());
    }

    @ParameterizedTest
    @ValueSource(strings = {"speedfly 0", "speedfly -1", "speedfly 11", "speedfly fast"})
    void refusesAWrongSpeed(String _command)
    {
        assertThrows(CommandSyntaxException.class, () -> m_commands.run(m_player, _command));
    }

    @Test
    void renamesTheItemWithColors() throws CommandSyntaxException
    {
        hold(ItemStack.of(Material.STONE));

        assertSays("staff.rename.done", "rename &cA name");

        assertEquals(Component.text("A name", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false), nameInHand());
    }

    @Test
    void givesBackTheOriginalName() throws CommandSyntaxException
    {
        hold(new PaperProvider().create("plan").orElseThrow());
        m_commands.run(m_player, "rename Another");

        assertSays("staff.rename.reset", "rename");
        assertEquals(PLAN, nameInHand());

        hold(ItemStack.of(Material.STONE));
        m_commands.run(m_player, "rename Another");
        assertSays("staff.rename.reset", "rename");
        assertNull(nameInHand());
    }

    @Test
    void refusesToRenameAnEmptyHand() throws CommandSyntaxException
    {
        assertSays("staff.rename.empty-hand", "rename Nothing");
    }

    @Test
    void groupsTheSameItemsUpToTheSizeOfTheirStack() throws CommandSyntaxException
    {
        m_player.getInventory().setItem(0, medicine(3));
        m_player.getInventory().setItem(5, medicine(3));
        m_player.getInventory().setItem(9, medicine(1));
        m_player.getInventory().setItem(10, ItemStack.of(Material.PAPER, 1));
        m_player.getInventory().setItemInOffHand(medicine(1));

        assertSays("staff.stack.done", "stack");

        assertEquals(medicine(4), m_player.getInventory().getItem(0));
        assertEquals(medicine(3), m_player.getInventory().getItem(5));
        assertNull(m_player.getInventory().getItem(9));
        assertEquals(ItemStack.of(Material.PAPER, 1), m_player.getInventory().getItem(10));
        assertEquals(medicine(1), m_player.getInventory().getItemInOffHand());
    }

    @Test
    void saysWhenThereIsNothingToGroup() throws CommandSyntaxException
    {
        m_player.getInventory().setItem(0, medicine(4));
        m_player.getInventory().setItem(1, medicine(2));

        assertSays("staff.stack.nothing", "stack");

        assertNotNull(m_player.getInventory().getItem(1));
    }

    private static ItemStack medicine(int _amount)
    {
        ItemStack item = ItemStack.of(Material.PAPER, _amount);
        item.editMeta(meta -> meta.setMaxStackSize(4));
        return item;
    }

    private static final class PaperProvider implements ItemProvider
    {
        @Override
        public Optional<ItemStack> create(String _id)
        {
            ItemStack item = ItemStack.of(Material.MAP);
            item.editMeta(meta -> meta.customName(PLAN));
            return Optional.of(item);
        }

        @Override
        public Optional<String> identify(ItemStack _item)
        {
            return _item.getType() == Material.MAP ? Optional.of("plan") : Optional.empty();
        }
    }
}
