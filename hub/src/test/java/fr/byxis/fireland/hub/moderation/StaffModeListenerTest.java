package fr.byxis.fireland.hub.moderation;

import static fr.byxis.fireland.hub.moderation.StaffModeServer.assertReads;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import fr.byxis.fireland.core.command.CommandRunner;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class StaffModeListenerTest
{
    private StaffModeServer m_server;
    private PlayerMock m_moderator;

    @BeforeEach
    void setUp()
    {
        m_server = new StaffModeServer();
        m_moderator = m_server.joinStaff("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private static Stream<Function<Player, Event>> actions()
    {
        return Stream.of(
                player -> new EntityDamageEvent(player, EntityDamageEvent.DamageCause.KILL, kill(), 100),
                player -> new PlayerDeathEvent(player, kill(), List.of(), 0, Component.empty(), true),
                player -> new PlayerInteractEvent(player, Action.RIGHT_CLICK_AIR, new ItemStack(Material.BREAD), null,
                        BlockFace.SELF),
                player -> new PlayerInteractEntityEvent(player, player),
                player -> new PlayerInteractAtEntityEvent(player, player, new Vector()));
    }

    private static DamageSource kill()
    {
        return DamageSource.builder(DamageType.GENERIC_KILL).build();
    }

    private boolean isRefused(Function<Player, Event> _action)
    {
        Event event = _action.apply(m_moderator);
        m_server.get().getPluginManager().callEvent(event);
        return event instanceof PlayerInteractEvent click
                ? click.useItemInHand() == Event.Result.DENY : ((Cancellable) event).isCancelled();
    }

    @ParameterizedTest
    @MethodSource("actions")
    void anActionIsOnlyRefusedInTheMode(Function<Player, Event> _action)
    {
        assertEquals(false, isRefused(_action));
        m_server.mode().enter(m_moderator);
        assertEquals(true, isRefused(_action));
        m_server.mode().leave(m_moderator);
        assertEquals(false, isRefused(_action));
    }

    @Test
    void anAdvancementIsOnlyAnnouncedOutsideTheMode()
    {
        assertNotNull(finishAdvancement().message());

        m_server.mode().enter(m_moderator);

        assertNull(finishAdvancement().message());
    }

    private PlayerAdvancementDoneEvent finishAdvancement()
    {
        PlayerAdvancementDoneEvent event = new PlayerAdvancementDoneEvent(m_moderator, null, Component.text("Diamonds!"));
        m_server.get().getPluginManager().callEvent(event);
        return event;
    }

    @Test
    void theGameModeDoesNotChange()
    {
        m_server.mode().enter(m_moderator);
        CommandRunner.messages(m_moderator);

        m_moderator.setGameMode(GameMode.CREATIVE);

        assertEquals(GameMode.SPECTATOR, m_moderator.getGameMode());
        assertReads(m_moderator, "staff.mode.game-mode");
    }
}
