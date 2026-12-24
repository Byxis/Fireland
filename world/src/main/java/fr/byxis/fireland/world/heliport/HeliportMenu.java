package fr.byxis.fireland.world.heliport;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.world.HeliportSettings;
import fr.byxis.fireland.world.WorldMessage;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The map of the destinations. Its title is a texture of the resource pack, so it has no common last row.
 */
public class HeliportMenu
{
    private final List<Destination> m_destinations;
    private final Heliport m_heliport;
    private final Messages m_messages;

    /**
     * Create the menu.
     *
     * @param _destinations where the players can go
     * @param _heliport     sends the players
     * @param _messages     the texts
     */
    public HeliportMenu(List<Destination> _destinations, Heliport _heliport, Messages _messages)
    {
        this.m_destinations = List.copyOf(_destinations);
        this.m_heliport = _heliport;
        this.m_messages = _messages;
    }

    /**
     * Show the menu.
     *
     * @param _player who sees it
     */
    public void open(Player _player)
    {
        create(_player).open(_player);
    }

    /**
     * Create the menu for one player. Its title already draws a map with the resource pack, so it has no panel.
     *
     * @param _player who reads it, which gives the language
     * @return the menu
     */
    Menu create(Player _player)
    {
        Menu menu = new Menu(m_messages.text(_player, WorldMessage.HELIPORT_TITLE),
                HeliportSettings.SLOTS / Menu.ROW_SIZE, title -> title);
        for (Destination destination : m_destinations)
        {
            MenuButton button = new MenuButton(iconOf(destination, _player), click ->
            {
                click.player().closeInventory();
                m_heliport.leave(click.player(), destination);
            });
            destination.slots().forEach(slot -> menu.set(slot, button));
        }
        return menu;
    }

    private ItemStack iconOf(Destination _destination, Player _player)
    {
        Map<Language, String> names = _destination.names();
        ItemStack icon = MenuIcon.of(_destination.icon(),
                Component.text(names.get(m_messages.languageOf(_player)), null, TextDecoration.BOLD),
                m_messages.text(_player, WorldMessage.HELIPORT_PRICE,
                        Placeholders.money("price", BigDecimal.valueOf(_destination.price()))));
        if (_destination.modelData() > 0)
        {
            icon.editMeta(meta -> meta.setCustomModelData(_destination.modelData()));
        }
        return icon;
    }
}
