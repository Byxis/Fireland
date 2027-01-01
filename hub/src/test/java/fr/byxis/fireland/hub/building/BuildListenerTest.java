package fr.byxis.fireland.hub.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.command.CommandRunner;
import java.util.HashSet;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Zombie;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BuildListenerTest
{
    private BuildServer m_server;
    private PlayerMock m_builder;
    private Location m_onMap;
    private Location m_inBuild;

    @BeforeEach
    void setUp()
    {
        m_server = new BuildServer();
        m_builder = m_server.join("Anna");
        m_onMap = new Location(m_server.map(), 0, 70, 0);
        m_inBuild = new Location(m_server.buildWorld(), 5, 70, 5);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void enter()
    {
        m_server.mode().enter(m_builder);
        CommandRunner.messages(m_builder);
    }

    private <T extends Event & Cancellable> boolean isRefused(T _event)
    {
        m_server.get().getPluginManager().callEvent(_event);
        return _event.isCancelled();
    }

    @Test
    void aBuilderMovesInTheirWorldButDoesNotLeaveIt()
    {
        enter();

        assertTrue(m_builder.teleport(m_inBuild));
        assertFalse(m_builder.teleport(m_onMap));

        assertEquals(m_server.buildWorld(), m_builder.getWorld());
        assertEquals(List.of("build.leave-first"), CommandRunner.messages(m_builder));
    }

    @Test
    void aPlayerOutsideTheModeDoesNotEnterTheirWorld()
    {
        assertFalse(m_builder.teleport(m_inBuild));
        assertEquals(List.of("build.enter-first"), CommandRunner.messages(m_builder));

        m_builder.setGameMode(GameMode.SPECTATOR);
        assertTrue(m_builder.teleport(m_inBuild));
    }

    @Test
    void thePortalsAreClosed()
    {
        enter();
        Entity item = m_server.buildWorld().dropItem(m_inBuild, new ItemStack(Material.DIAMOND));

        assertTrue(isRefused(new PlayerPortalEvent(m_builder, m_inBuild, m_onMap, TeleportCause.NETHER_PORTAL)));
        assertTrue(isRefused(new EntityPortalEvent(item, m_inBuild, m_onMap)));
        assertFalse(isRefused(new EntityPortalEvent(item, m_onMap, m_onMap)));
    }

    @Test
    void onlyTheGameModesThatPlayAreRefused()
    {
        enter();

        m_builder.setGameMode(GameMode.SURVIVAL);
        assertEquals(GameMode.CREATIVE, m_builder.getGameMode());
        m_builder.setGameMode(GameMode.SPECTATOR);
        assertEquals(GameMode.SPECTATOR, m_builder.getGameMode());
    }

    @Test
    void theCommandsOfTheGameAreOnlyRefusedInTheMode()
    {
        assertFalse(isRefused(new PlayerCommandPreprocessEvent(m_builder, "/bank", new HashSet<>())));
        enter();

        assertTrue(isRefused(new PlayerCommandPreprocessEvent(m_builder, "/bank", new HashSet<>())));
        assertEquals(List.of("build.command"), CommandRunner.messages(m_builder));
        assertFalse(isRefused(new PlayerCommandPreprocessEvent(m_builder, "/build off", new HashSet<>())));
        assertFalse(isRefused(new PlayerCommandPreprocessEvent(m_builder, "//set stone", new HashSet<>())));
    }

    @Test
    void theEnderChestsStayClosed()
    {
        enter();

        m_builder.openInventory(m_builder.getEnderChest());

        assertEquals(List.of("build.ender-chest"), CommandRunner.messages(m_builder));
    }

    @Test
    void aBuilderDoesNotDie()
    {
        assertFalse(isRefused(kill()));
        enter();

        assertTrue(isRefused(kill()));
    }

    private EntityDamageEvent kill()
    {
        return new EntityDamageEvent(m_builder, EntityDamageEvent.DamageCause.KILL,
                DamageSource.builder(DamageType.GENERIC_KILL).build(), 1);
    }

    @Test
    void aCreatureHitByABuilderDisappearsWithoutAnyReward()
    {
        enter();
        Zombie zombie = m_server.buildWorld().spawn(m_inBuild, Zombie.class);
        EntityDamageEvent arrow = new EntityDamageEvent(zombie, EntityDamageEvent.DamageCause.PROJECTILE,
                DamageSource.builder(DamageType.ARROW).withCausingEntity(m_builder).withDirectEntity(m_builder).build(), 1);

        assertTrue(isRefused(arrow));

        assertFalse(zombie.isValid());
    }

    @Test
    void aCreatureHitInTheGameLives()
    {
        Zombie zombie = m_server.map().spawn(m_onMap, Zombie.class);

        assertFalse(isRefused(new EntityDamageEvent(zombie, EntityDamageEvent.DamageCause.ENTITY_ATTACK,
                DamageSource.builder(DamageType.PLAYER_ATTACK).withCausingEntity(m_builder).withDirectEntity(m_builder).build(), 1)));

        assertTrue(zombie.isValid());
    }
}
