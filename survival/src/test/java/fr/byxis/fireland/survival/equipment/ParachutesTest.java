package fr.byxis.fireland.survival.equipment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.TestMessages;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ParachutesTest
{
    private static final int HEIGHT = 60;

    private PlayerMock m_player;
    private PlayerInventory m_inventory;
    private Parachutes m_parachutes;
    private boolean m_isInNest;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        World world = server.addSimpleWorld("world");
        m_player = server.addPlayer();
        m_player.teleport(new Location(world, 0, HEIGHT, 0));
        m_player.setOnGround(false);
        m_inventory = m_player.getInventory();
        m_inventory.setItemInMainHand(EquipmentFixture.create("parachute"));
        m_parachutes = new Parachutes(EquipmentFixture.catalog(), EquipmentFixture.SETTINGS, player -> m_isInNest,
                TestMessages.create());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void click()
    {
        m_parachutes.onUse(EquipmentFixture.rightClick(m_player));
    }

    private void land()
    {
        m_player.setOnGround(true);
        m_parachutes.run(List.of(m_player));
        m_player.setOnGround(false);
    }

    private boolean isOpen()
    {
        return m_inventory.getItemInMainHand().getType() == Material.DANDELION;
    }

    private boolean isSlow()
    {
        m_player.removePotionEffect(PotionEffectType.SLOW_FALLING);
        m_parachutes.run(List.of(m_player));
        return m_player.hasPotionEffect(PotionEffectType.SLOW_FALLING);
    }

    @Test
    void staysOpenUntilTheGroundAfterOneClick()
    {
        click();
        assertTrue(m_player.hasPotionEffect(PotionEffectType.SLOW_FALLING));
        assertTrue(isOpen());
        assertTrue(isSlow());
        assertTrue(isSlow());

        land();
        assertFalse(isOpen());
        assertEquals(Material.POPPY, m_inventory.getItemInMainHand().getType());
        assertFalse(isSlow());
    }

    @Test
    void wearsOutOnceForEachFall()
    {
        click();
        click();
        assertEquals(95, Durability.of(m_inventory.getItemInMainHand()));

        land();
        click();
        assertEquals(90, Durability.of(m_inventory.getItemInMainHand()));
    }

    @Test
    void breaksWhenItLandsForTheTwentiethTime()
    {
        for (int fall = 1; fall < EquipmentFixture.SETTINGS.parachuteOpenings(); fall++)
        {
            click();
            land();
            assertFalse(m_inventory.getItemInMainHand().isEmpty(), "fall " + fall);
        }

        click();
        assertTrue(isOpen());
        land();
        assertTrue(m_inventory.getItemInMainHand().isEmpty());
        assertTrue(m_player.nextMessage().contains("equipment.parachute-broken"));
    }

    @Test
    void breaksInsteadOfOpeningWhenItWasLostDuringItsLastFall()
    {
        ItemStack worn = m_inventory.getItemInMainHand();
        Durability.lower(worn, Durability.FULL);
        m_inventory.setItemInMainHand(worn);

        click();

        assertTrue(m_inventory.getItemInMainHand().isEmpty());
        assertFalse(isSlow());
    }

    @Test
    void needsTwoEmptyBlocksAndAFall()
    {
        m_player.getWorld().getBlockAt(0, HEIGHT - 2, 0).setType(Material.STONE);
        click();
        assertFalse(isOpen());

        m_player.getWorld().getBlockAt(0, HEIGHT - 2, 0).setType(Material.AIR);
        m_player.setOnGround(true);
        click();
        assertFalse(isOpen());
    }

    @Test
    void closesInWater()
    {
        click();
        m_player.setInWater(true);
        m_parachutes.run(List.of(m_player));

        assertFalse(isOpen());
    }

    @Test
    void doesNotOpenInANest()
    {
        m_isInNest = true;

        click();

        assertFalse(isOpen());
        assertEquals(Durability.FULL, Durability.of(m_inventory.getItemInMainHand()));
        assertTrue(m_player.nextMessage().contains("equipment.parachute-forbidden"));
    }

    @Test
    void closesEvenInAnotherSlot()
    {
        click();
        ItemStack parachute = m_inventory.getItemInMainHand();
        m_inventory.setItemInMainHand(null);
        m_inventory.setItem(30, parachute);

        assertTrue(isSlow());
        land();
        assertEquals(Material.POPPY, m_inventory.getItem(30).getType());
    }

    @Test
    void closesWhenThePlayerLeaves()
    {
        click();

        m_parachutes.onQuit(new PlayerQuitEvent(m_player, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));

        assertFalse(isOpen());
        assertFalse(isSlow());
    }

    @Test
    void leavesTheFlowersAlone()
    {
        m_inventory.setItemInMainHand(ItemStack.of(Material.POPPY));
        click();
        assertEquals(Material.POPPY, m_inventory.getItemInMainHand().getType());

        m_inventory.setItemInMainHand(EquipmentFixture.create("parachute"));
        m_inventory.setItem(8, ItemStack.of(Material.DANDELION));
        click();
        land();
        assertEquals(Material.DANDELION, m_inventory.getItem(8).getType());
    }
}
