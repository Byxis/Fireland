package fr.byxis.fireland.hub.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.session.HeldItems;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BuildModeTest
{
    private static final int LEFT_HAND = 40;

    private BuildServer m_server;
    private BuildMode m_mode;
    private PlayerMock m_builder;
    private Location m_start;

    @BeforeEach
    void setUp()
    {
        m_server = new BuildServer();
        m_mode = m_server.mode();
        m_builder = m_server.join("Anna");
        m_start = m_builder.getLocation();
        m_builder.getInventory().setItem(3, new ItemStack(Material.BREAD, 33));
        m_builder.getInventory().setHelmet(new ItemStack(Material.IRON_HELMET));
        m_builder.getInventory().setItemInOffHand(new ItemStack(Material.SHIELD));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void assertReads(String... _messages)
    {
        assertEquals(List.of(_messages), CommandRunner.messages(m_builder));
    }

    private void assertHasOwnInventory()
    {
        assertEquals(new ItemStack(Material.BREAD, 33), m_builder.getInventory().getItem(3));
        assertEquals(new ItemStack(Material.IRON_HELMET), m_builder.getInventory().getHelmet());
        assertEquals(new ItemStack(Material.SHIELD), m_builder.getInventory().getItem(LEFT_HAND));
        assertFalse(m_builder.getInventory().contains(Material.TNT));
    }

    private void enter()
    {
        m_mode.enter(m_builder);
        assertReads("build.entered");
        m_builder.getInventory().addItem(new ItemStack(Material.TNT, 64));
    }

    @Test
    void aBuilderEntersWithEmptyHandsInCreativeMode()
    {
        m_mode.enter(m_builder);

        assertTrue(m_mode.isInside(m_builder));
        assertEquals(m_server.buildWorld(), m_builder.getWorld());
        assertEquals(GameMode.CREATIVE, m_builder.getGameMode());
        assertTrue(m_builder.getInventory().isEmpty());
    }

    @Test
    void leavingGivesBackTheInventoryThePlaceAndTheGameMode()
    {
        enter();

        m_mode.leave(m_builder);

        assertReads("build.left");
        assertFalse(m_mode.isInside(m_builder));
        assertEquals(m_start, m_builder.getLocation());
        assertEquals(GameMode.SURVIVAL, m_builder.getGameMode());
        assertHasOwnInventory();
        assertTrue(m_builder.getPersistentDataContainer().getKeys().stream()
                .noneMatch(key -> "build-inventory".equals(key.getKey())));
    }

    @Test
    void theEffectsOfTheCreativeModeNeverComeIntoTheGame()
    {
        PotionEffect poison = new PotionEffect(PotionEffectType.POISON, 200, 1, true, false, true);
        m_builder.addPotionEffect(poison);
        m_builder.setAbsorptionAmount(3);
        enter();
        assertTrue(m_builder.getActivePotionEffects().isEmpty());
        assertEquals(0, m_builder.getAbsorptionAmount());
        m_builder.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 9000, 4));
        m_builder.setAbsorptionAmount(16);

        m_mode.leave(m_builder);

        assertEquals(List.of(poison), List.copyOf(m_builder.getActivePotionEffects()));
        assertEquals(3, m_builder.getAbsorptionAmount());
        assertTrue(m_builder.getPersistentDataContainer().getKeys().stream()
                .noneMatch(key -> key.getKey().startsWith("build-effects")));
    }

    @Test
    void whatABuilderHeldAtADisconnectionNeverComesIntoTheGame()
    {
        enter();
        m_builder.getPersistentDataContainer().set(HeldItems.KEY, PersistentDataType.BYTE_ARRAY, new byte[] {1});

        m_builder.setLocation(m_start);
        m_mode.join(m_builder);

        assertFalse(m_builder.getPersistentDataContainer().has(HeldItems.KEY));
        assertHasOwnInventory();
    }

    @Test
    void aBuilderComesBackWhereTheyWereBuilding()
    {
        enter();
        Location site = new Location(m_server.buildWorld(), 300, 80, -40, 12, 3);
        m_builder.setLocation(site);
        m_mode.leave(m_builder);

        m_mode.enter(m_builder);

        assertEquals(site, m_builder.getLocation());
    }

    @Test
    void enteringTwiceNeverReplacesTheInventoryThatWaits()
    {
        enter();

        m_mode.enter(m_builder);
        assertReads("build.already");
        m_mode.leave(m_builder);

        assertHasOwnInventory();
    }

    @Test
    void leavingOutsideTheModeIsRefused()
    {
        m_mode.leave(m_builder);
        m_mode.interrupt(m_builder);

        assertReads("build.outside");
        assertHasOwnInventory();
    }

    @Test
    void aFightOrADeathMustEndFirst()
    {
        m_server.startFight(m_builder);
        m_mode.enter(m_builder);
        assertReads("build.combat");

        m_builder.setHealth(0);
        m_mode.enter(m_builder);
        assertReads("staff.mode.dead");
        assertFalse(m_mode.isInside(m_builder));
    }

    @Test
    void aMissingWorldChangesNothing()
    {
        m_server.get().removeWorld(m_server.buildWorld());

        m_mode.enter(m_builder);

        assertReads("build.no-world");
        assertFalse(m_mode.isInside(m_builder));
        assertHasOwnInventory();
    }

    @Test
    void aTripRefusedByAnotherPluginGivesEverythingBack()
    {
        refuseTrips();

        m_mode.enter(m_builder);

        assertReads("build.refused");
        assertFalse(m_mode.isInside(m_builder));
        assertEquals(GameMode.SURVIVAL, m_builder.getGameMode());
        assertHasOwnInventory();
    }

    @Test
    void aWayBackRefusedByAnotherPluginKeepsTheMode()
    {
        enter();
        refuseTrips();

        m_mode.leave(m_builder);

        assertReads("build.stuck");
        assertTrue(m_mode.isInside(m_builder));
        assertTrue(m_builder.getInventory().contains(Material.TNT));
    }

    private void refuseTrips()
    {
        m_server.get().getPluginManager().registerEvents(new Listener()
        {
            @EventHandler
            void onTeleport(PlayerTeleportEvent _event)
            {
                _event.setCancelled(true);
            }
        }, m_server.plugin());
    }

    @Test
    void anUnreadableInventoryStaysOnThePlayer()
    {
        enter();
        NamespacedKey key = new NamespacedKey(m_server.plugin(), "build-inventory");
        m_builder.getPersistentDataContainer().set(key, PersistentDataType.BYTE_ARRAY, new byte[] {1, 2, 3});

        m_mode.leave(m_builder);

        assertReads("build.inventory-lost");
        assertTrue(m_mode.isInside(m_builder));
        assertEquals(m_server.buildWorld(), m_builder.getWorld());
        assertTrue(m_builder.getPersistentDataContainer().has(key));
    }

    @Test
    void aLostPlaceBecomesTheRespawnPoint()
    {
        enter();
        m_builder.getPersistentDataContainer().set(new NamespacedKey(m_server.plugin(), "build-mode"),
                PersistentDataType.TAG_CONTAINER,
                m_builder.getPersistentDataContainer().getAdapterContext().newPersistentDataContainer());

        m_mode.leave(m_builder);

        assertReads("staff.mode.place-lost");
        assertEquals(m_server.respawn(), m_builder.getLocation());
        assertHasOwnInventory();
    }

    @Test
    void aConnectionInTheWorldOfTheBuildersGoesOn()
    {
        enter();

        m_mode.join(m_builder);

        assertTrue(m_mode.isInside(m_builder));
        assertReads();
    }

    @Test
    void aConnectionElsewhereEndsTheModeBecauseTheWorldIsGone()
    {
        enter();
        m_builder.setLocation(new Location(m_server.map(), 0, 70, 0));

        m_mode.join(m_builder);

        assertFalse(m_mode.isInside(m_builder));
        assertHasOwnInventory();
    }

    @Test
    void theModeEndsWithoutThePermission()
    {
        enter();
        m_mode.run();
        assertTrue(m_mode.isInside(m_builder));

        m_server.allow(m_builder, false);
        m_mode.run();

        assertFalse(m_mode.isInside(m_builder));
        assertHasOwnInventory();
    }
}
