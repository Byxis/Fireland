package fr.byxis.fireland.items;

import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.loot.LootCommand;
import fr.byxis.fireland.items.loot.LootTimesListener;
import java.util.List;
import org.bukkit.plugin.Plugin;

/**
 * The items of the game. This is the only class that the plugin has to know: it creates the others.
 */
public class ItemsModule
{
    private static final long CHECK_TICKS = 60 * 20L;
    private static final String PHATLOOTS = "PhatLoots";

    private final Plugin m_plugin;
    private final Messages m_messages;
    private final ItemCatalog m_catalog;

    /**
     * Read the items.
     *
     * @param _plugin   the plugin that owns the tasks
     * @param _messages the texts
     * @throws IllegalStateException if the file of the items has a mistake
     */
    public ItemsModule(Plugin _plugin, Messages _messages)
    {
        this.m_plugin = _plugin;
        this.m_messages = _messages;
        ItemFile file = ItemFile.load(_plugin.getDataPath(), _plugin.getClass().getClassLoader());
        this.m_catalog = new ItemCatalog(file.categories(), List.of(
                new CustomItemProvider(file.customItems(), _plugin.getLogger()),
                new WeaponItemProvider(file.mechanicsItems(),
                        new WeaponMechanicsFactory(_plugin.getServer().getPluginManager(), _plugin.getLogger()))));
    }

    /**
     * Get what the other modules use to create and recognize an item.
     *
     * @return the items
     */
    public ItemCatalog catalog()
    {
        return m_catalog;
    }

    /**
     * Save the looted chests with the players, and create every item once after a minute, so a title that WeaponMechanics does not know is seen before a player needs
     * it. WeaponMechanics reads its files a few seconds after the start, without announcing it.
     */
    public void start()
    {
        m_plugin.getServer().getScheduler().runTaskLater(m_plugin, this::reportBrokenItems, CHECK_TICKS);
        if (hasPhatLoots())
        {
            m_plugin.getServer().getPluginManager().registerEvents(new LootTimesListener(), m_plugin);
        }
    }

    /**
     * Create the commands.
     *
     * @return the commands to register, none if PhatLoots is missing
     */
    public List<CommandProvider> commands()
    {
        return List.of(new ItemsCommand(m_catalog, m_messages,
                hasPhatLoots() ? List.of(new LootCommand(m_catalog, m_messages).build()) : List.of()));
    }

    private boolean hasPhatLoots()
    {
        return m_plugin.getServer().getPluginManager().isPluginEnabled(PHATLOOTS);
    }

    private void reportBrokenItems()
    {
        List<String> broken = m_catalog.findBroken();
        if (!broken.isEmpty())
        {
            m_plugin.getLogger().severe("These items of items.yml do not work with WeaponMechanics: " + broken);
        }
    }
}
