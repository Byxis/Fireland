package fr.byxis.fireland.survival.backpack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import java.sql.SQLException;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import org.bukkit.Material;
import org.bukkit.event.Event;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BackpacksTest
{
    private BackpackServer m_server;
    private PlayerMock m_player;
    private ItemStack m_scrap;

    private static ItemStack hand(PlayerMock _player)
    {
        return _player.getInventory().getItemInMainHand();
    }

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new BackpackServer();
        m_scrap = ItemStack.of(Material.IRON_NUGGET, 12);
        m_player = m_server.join(BackpackServer.LIGHT);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private static List<ItemStack> preview(ItemStack _backpack)
    {
        return ((BundleMeta) _backpack.getItemMeta()).getItems();
    }

    private void execute(String _sql)
    {
        Sql.inTransaction(m_server.database(), "The test could not change the database",
                connection -> Sql.update(connection, _sql));
    }

    private boolean isLookingInABackpack()
    {
        Inventory top = m_player.getOpenInventory().getTopInventory();
        return top != null && top.getHolder() instanceof Backpack;
    }

    private void fill(PlayerMock _player)
    {
        m_server.open(_player).setItem(4, m_scrap);
        _player.closeInventory();
    }

    @Test
    void keepsItsContentAfterARestart()
    {
        fill(m_player);
        m_server.backpacks().saveAll();
        m_server.runBackground();

        m_server.restart().open(m_player);
        m_server.runBackground();

        assertEquals(m_scrap, m_player.getOpenInventory().getTopInventory().getItem(4));
    }

    @Test
    void anUnopenedBackpackIsEmpty()
    {
        assertTrue(m_server.open(m_player).isEmpty());
    }

    @Test
    void aSmallBackpackHasItsPlacesInTheMiddle()
    {
        PlayerMock player = m_server.join(BackpackServer.POUCH);
        Inventory pouch = m_server.open(player);

        assertEquals(9, pouch.getSize());
        assertEquals(Material.LIGHT_GRAY_STAINED_GLASS_PANE, pouch.getItem(1).getType());
        assertEquals(null, pouch.getItem(2));
        assertEquals(null, pouch.getItem(6));
        assertEquals(Material.LIGHT_GRAY_STAINED_GLASS_PANE, pouch.getItem(7).getType());

        pouch.setItem(6, m_scrap);
        player.closeInventory();
        m_server.backpacks().saveAll();
        m_server.runBackground();
        assertEquals(m_scrap, m_server.open(player).getItem(6));
    }

    @Test
    void neverDeletesWhatIsInsideWhenItGetsSmaller()
    {
        ItemStack[] items = new ItemStack[9];
        items[7] = m_scrap;

        Backpack backpack = new Backpack(m_player.getUniqueId(), m_player.getUniqueId(), 5, false, items, Component.empty());

        assertEquals(8, backpack.places());
        assertEquals(m_scrap, backpack.items()[7]);
    }

    @Test
    void showsHowManyPlacesAreUsed()
    {
        fill(m_player);

        assertTrue(BackpackItem.isFilled(hand(m_player)));
        assertEquals(2, hand(m_player).lore().size());
        TranslatableComponent line = assertInstanceOf(TranslatableComponent.class, hand(m_player).lore().getLast());
        assertEquals(Component.text(1), line.arguments().getFirst().asComponent());
        assertEquals(Component.text(9), line.arguments().getLast().asComponent());

        m_server.open(m_player).clear();
        m_player.closeInventory();
        assertFalse(BackpackItem.isFilled(hand(m_player)));
        assertEquals(2, hand(m_player).lore().size());
    }

    @Test
    void previewsItsContentOnlyWhileItIsClosed()
    {
        fill(m_player);
        assertEquals(List.of(m_scrap), preview(hand(m_player)));

        m_server.open(m_player);
        assertEquals(List.of(), preview(hand(m_player)));
    }

    @Test
    void aCopyLosesThePreview()
    {
        fill(m_player);
        ItemStack copy = hand(m_player).clone();

        BackpackItem.forget(copy);

        assertEquals(List.of(), preview(copy));
    }

    @Test
    void countsAsFilledWhileItIsOpen()
    {
        m_server.open(m_player);

        assertTrue(BackpackItem.isFilled(hand(m_player)));
    }

    @Test
    void theContentFollowsTheBackpackToAnotherPlayer()
    {
        fill(m_player);
        PlayerMock other = m_server.get().addPlayer();
        other.getInventory().setItemInMainHand(hand(m_player));
        m_player.getInventory().setItemInMainHand(null);

        assertEquals(m_scrap, m_server.open(other).getItem(4));
    }

    @Test
    void theContentStaysTheSameWhenItIsLostWhileOpen()
    {
        Inventory inventory = m_server.open(m_player);
        ItemStack item = hand(m_player);
        m_player.getInventory().setItemInMainHand(null);
        inventory.setItem(0, m_scrap);
        m_player.closeInventory();
        m_player.getInventory().setItemInMainHand(ItemStack.of(Material.BUNDLE));

        PlayerMock other = m_server.get().addPlayer();
        other.getInventory().setItemInMainHand(item);

        assertTrue(BackpackItem.isFilled(item));
        assertEquals(m_scrap, m_server.open(other).getItem(0));
        assertTrue(BackpackItem.number(hand(m_player)).isEmpty());
    }

    @Test
    void aCopyOfTheBackpackOfAnotherPlayerIsNewAndEmpty()
    {
        fill(m_player);
        PlayerMock staff = m_server.get().addPlayer();
        staff.getInventory().setItemInMainHand(hand(m_player).clone());

        assertTrue(m_server.open(staff).isEmpty());
        assertNotEquals(BackpackItem.number(hand(m_player)), BackpackItem.number(hand(staff)));
        assertEquals(m_scrap, m_server.open(m_player).getItem(4));
    }

    @Test
    void aCopyInTheSameInventoryBecomesANewBackpack()
    {
        fill(m_player);
        m_player.getInventory().setItem(20, hand(m_player).clone());

        m_server.open(m_player);

        ItemStack copy = m_player.getInventory().getItem(20);
        assertTrue(BackpackItem.number(copy).isEmpty());
        assertFalse(BackpackItem.isFilled(copy));
        assertEquals(1, copy.lore().size());
        assertTrue(BackpackItem.number(hand(m_player)).isPresent());
    }

    @Test
    void doesNotOpenWithTwoBackpacks()
    {
        m_player.getInventory().setItem(20, m_server.create(BackpackServer.LIGHT));

        m_server.click(m_player, EquipmentSlot.HAND);
        m_server.runBackground();

        assertTrue(m_player.nextMessage().endsWith("backpack.too-many"));
        assertFalse(isLookingInABackpack());
    }

    @Test
    void doesNotOpenWithTwoBelts()
    {
        PlayerMock player = m_server.join(BackpackServer.POUCH);
        player.getInventory().setItem(20, m_server.create(BackpackServer.POUCH));

        m_server.click(player, EquipmentSlot.HAND);
        m_server.runBackground();

        assertTrue(player.nextMessage().endsWith("backpack.too-many-belts"));
        assertTrue(BackpackItem.number(hand(player)).isEmpty());
    }

    @Test
    void aBeltAndABackpackBothOpen()
    {
        m_player.getInventory().setItem(1, m_server.create(BackpackServer.POUCH));
        fill(m_player);

        m_player.getInventory().setHeldItemSlot(1);

        assertEquals(null, m_server.open(m_player).getItem(4));
        m_player.closeInventory();
        m_player.getInventory().setHeldItemSlot(0);
        assertEquals(m_scrap, m_server.open(m_player).getItem(4));
    }

    @Test
    void aSecondBackpackDoesNotPreventTheBeltFromOpening()
    {
        PlayerMock player = m_server.join(BackpackServer.POUCH);
        player.getInventory().setItem(20, m_server.create(BackpackServer.LIGHT));
        player.getInventory().setItem(21, m_server.create(BackpackServer.LIGHT));

        assertInstanceOf(Backpack.class, m_server.open(player).getHolder());
    }

    @Test
    void theOffHandDoesNothing()
    {
        m_player.getInventory().setItemInOffHand(hand(m_player));
        m_player.getInventory().setItemInMainHand(null);

        assertEquals(Event.Result.DENY, m_server.click(m_player, EquipmentSlot.OFF_HAND).useItemInHand());
        m_server.runBackground();
        assertFalse(isLookingInABackpack());
    }

    @Test
    void neverCopiesAnItemWhenItOpensBeforeTheSaveEnds()
    {
        fill(m_player);
        m_server.backpacks().saveAll();
        Inventory again = m_server.open(m_player);
        again.clear();
        m_player.closeInventory();
        m_server.runBackground();
        assertEquals(1, m_server.backpacks().countUnsaved());

        m_server.backpacks().saveAll();
        m_server.runBackground();
        assertEquals(0, m_server.backpacks().countUnsaved());
        assertTrue(m_server.open(m_player).isEmpty());
    }

    @Test
    void staysInMemoryWhileSomeoneLooksAtIt()
    {
        Inventory inventory = m_server.open(m_player);
        m_server.backpacks().saveAll();
        m_server.runBackground();
        assertEquals(1, m_server.backpacks().countUnsaved());

        PlayerMock staff = m_server.get().addPlayer();
        assertTrue(m_server.backpacks().inspect(staff, hand(m_player)));
        assertSame(inventory, staff.getOpenInventory().getTopInventory());
    }

    @Test
    void savesEverybodyWithTheWorld()
    {
        PlayerMock other = m_server.join(BackpackServer.LIGHT);
        fill(m_player);
        fill(other);

        m_server.get().getPluginManager().callEvent(new PlayerDataSaveEvent());
        m_server.runBackground();
        assertEquals(0, m_server.backpacks().countUnsaved());
    }

    @Test
    void keepsTheItemsWhileTheDatabaseIsDown()
    {
        fill(m_player);
        execute("RENAME TABLE survival_backpacks TO hidden");
        m_server.backpacks().saveAll();
        m_server.runBackground();
        assertEquals(1, m_server.backpacks().countUnsaved());

        execute("RENAME TABLE hidden TO survival_backpacks");
        m_server.backpacks().saveAll();
        m_server.runBackground();
        assertEquals(0, m_server.backpacks().countUnsaved());
        assertEquals(m_scrap, m_server.open(m_player).getItem(4));
    }

    @Test
    void refusesToOpenAnUnreadableContent()
    {
        fill(m_player);
        m_server.backpacks().saveAll();
        m_server.runBackground();
        execute("UPDATE survival_backpacks SET content = 'broken'");

        m_server.open(m_player);

        assertTrue(m_player.nextMessage().contains("backpack.unavailable"));
        assertFalse(isLookingInABackpack());
    }

    @Test
    void closesAndSavesWhenTheServerStops()
    {
        m_server.open(m_player).setItem(0, m_scrap);

        m_server.backpacks().closeAll();
        m_server.backpacks().saveAll();
        m_server.runBackground();

        assertEquals(0, m_server.backpacks().countUnsaved());
        assertTrue(BackpackItem.isFilled(hand(m_player)));
    }
}
