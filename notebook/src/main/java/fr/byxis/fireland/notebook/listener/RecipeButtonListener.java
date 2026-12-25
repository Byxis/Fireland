package fr.byxis.fireland.notebook.listener;

import java.util.function.Consumer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRecipeBookSettingsChangeEvent;
import org.bukkit.plugin.Plugin;

/**
 * Open the notebook with the button of the recipes, which is of no use because the crafts of Minecraft are refused.
 */
public class RecipeButtonListener implements Listener
{
    private final Plugin m_plugin;
    private final Consumer<Player> m_panel;
    private final Consumer<Player> m_notebook;

    /**
     * Create the listener.
     *
     * @param _plugin   the plugin that owns the tasks
     * @param _panel    closes the panel of the recipes on the screen of a player
     * @param _notebook opens the notebook of a player
     */
    public RecipeButtonListener(Plugin _plugin, Consumer<Player> _panel, Consumer<Player> _notebook)
    {
        this.m_plugin = _plugin;
        this.m_panel = _panel;
        this.m_notebook = _notebook;
    }

    /**
     * Close the panel of a player who left it open, because the server remembers it from one visit to the next.
     *
     * @param _event the arrival
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        m_panel.accept(_event.getPlayer());
    }

    /**
     * Open the notebook at the next tick, when the server is done with the click. Closing the inventory gives back the item held by the
     * cursor. The state sent by the game does not matter, because the panel is closed each time.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerRecipeBookSettingsChangeEvent _event)
    {
        if (_event.getRecipeBookType() == PlayerRecipeBookSettingsChangeEvent.RecipeBookType.CRAFTING)
        {
            m_plugin.getServer().getScheduler().runTask(m_plugin, () -> replacePanel(_event.getPlayer()));
        }
    }

    private void replacePanel(Player _player)
    {
        if (_player.isOnline())
        {
            m_panel.accept(_player);
            _player.closeInventory();
            m_notebook.accept(_player);
        }
    }
}
