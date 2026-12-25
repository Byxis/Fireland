package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.core.menu.MenuListener;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.hub.CommandRunner;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * A server with the menus of the staff about the players, for the tests. This class contains no test.
 */
class SheetServer implements AutoCloseable
{
    private final ServerMock m_server = MockBukkit.mock();
    private final Set<Player> m_fighters = new HashSet<>();
    private final List<Player> m_watched = new ArrayList<>();
    private final List<Player> m_left = new ArrayList<>();
    private final List<Material> m_searched = new ArrayList<>();
    private final List<Material> m_closed = new ArrayList<>();
    private final PlayerSheets m_sheets;
    private final PlayerListMenu m_list;

    /**
     * Start the server.
     *
     * @param _files where the files of the players are
     */
    SheetServer(Path _files)
    {
        Plugin plugin = MockBukkit.createMockPlugin();
        m_server.getPluginManager().registerEvents(new MenuListener(Runnable::run, player -> false), plugin);
        SheetText text = new SheetText(TestMessages.create());
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        AwayChanges changes = new AwayChanges(null, null, logger);
        m_sheets = new PlayerSheets(this::state,
                new AwayInventory(_files, ItemDecoder::decode, Runnable::run, Runnable::run, logger), changes, text,
                (moderator, target) -> m_watched.add(target), new Desk());
        m_server.getPluginManager().registerEvents(new AwayListener(changes, m_sheets), plugin);
        m_list = new PlayerListMenu(this::state, m_fighters::contains, m_sheets, text,
                (moderator, target) -> m_watched.add(target), m_left::add);
    }

    private PlayerState state(Player _player)
    {
        Duration remaining = m_fighters.contains(_player) ? Duration.ofSeconds(9) : Duration.ZERO;
        return new PlayerState(new PlayerState.Body(_player.getHealth(), 20, 80, Optional.empty(), true, 50),
                new PlayerState.Fight(remaining, Optional.of("Carl")),
                new PlayerState.Fortune(BigDecimal.TEN, Optional.empty(), 3, 0), Optional.empty(), Area.OUTSIDE);
    }

    /**
     * Connect a player.
     *
     * @param _name their name
     * @return the player, who has read their first messages
     */
    PlayerMock join(String _name)
    {
        PlayerMock player = m_server.addPlayer(_name);
        CommandRunner.messages(player);
        return player;
    }

    /**
     * Name a player like the menus do.
     *
     * @param _player the player
     * @return the identifier and the name
     */
    static KnownPlayer known(Player _player)
    {
        return new KnownPlayer(_player.getUniqueId(), _player.getName());
    }

    /**
     * Read the material of a slot of the menu that a player reads.
     *
     * @param _reader the reader
     * @param _slot   the slot
     * @return the material, or air
     */
    static Material shown(Player _reader, int _slot)
    {
        ItemStack item = _reader.getOpenInventory().getTopInventory().getItem(_slot);
        return item == null ? Material.AIR : item.getType();
    }

    Set<Player> fighters()
    {
        return m_fighters;
    }

    List<Player> watched()
    {
        return m_watched;
    }

    List<Player> left()
    {
        return m_left;
    }

    List<Material> searched()
    {
        return m_searched;
    }

    List<Material> closed()
    {
        return m_closed;
    }

    PlayerSheets sheets()
    {
        return m_sheets;
    }

    PlayerListMenu list()
    {
        return m_list;
    }

    @Override
    public void close()
    {
        MockBukkit.unmock();
    }

    private class Desk implements BackpackDesk
    {
        @Override
        public void inspect(Player _moderator, Collection<ItemStack> _items)
        {
            _items.stream().filter(item -> !item.isEmpty()).map(ItemStack::getType).forEach(m_searched::add);
        }

        @Override
        public void close(Player _player, ItemStack _backpack)
        {
            m_closed.add(_backpack.getType());
        }
    }
}
