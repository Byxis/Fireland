package fr.byxis.fireland.faction.menu;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.FactionActions;
import fr.byxis.fireland.faction.FactionColor;
import fr.byxis.fireland.faction.FactionMessage;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The colors that the leader of a faction can choose.
 */
class ColorMenu
{
    private static final int ROWS = 6;
    private static final int FIRST_SLOT = 19;
    private static final int COLORS_PER_ROW = 7;

    private final Factions m_factions;
    private final FactionActions m_actions;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _factions the factions
     * @param _actions  what the buttons do
     * @param _messages the texts
     */
    ColorMenu(Factions _factions, FactionActions _actions, Messages _messages)
    {
        this.m_factions = _factions;
        this.m_actions = _actions;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show the colors to a member. The service refuses the ones who cannot choose.
     *
     * @param _player the reader
     * @param _back   opens the previous menu
     */
    void open(Player _player, Consumer<MenuClick> _back)
    {
        m_factions.factionOf(_player.getUniqueId()).ifPresent(faction ->
        {
            Menu menu = new Menu(m_messages.text(_player, FactionMessage.COLOR_TITLE, FactionTexts.faction(faction)),
                    ROWS);
            m_layout.apply(menu, _player, _back);
            for (FactionColor color : FactionColor.values())
            {
                int row = color.ordinal() / COLORS_PER_ROW;
                menu.set(FIRST_SLOT + row * Menu.ROW_SIZE + color.ordinal() % COLORS_PER_ROW, new MenuButton(
                        MenuIcon.of(pane(color), Component.text(faction.name(), color.text())), click ->
                {
                    m_actions.recolor(click.player(), color);
                    _back.accept(click);
                }));
            }
            menu.open(_player);
        });
    }

    /**
     * Get the glass that looks like a color.
     *
     * @param _color the color
     * @return the block
     */
    static Material pane(FactionColor _color)
    {
        return switch (_color)
        {
            case DARK_RED -> Material.RED_STAINED_GLASS_PANE;
            case GOLD -> Material.ORANGE_STAINED_GLASS_PANE;
            case YELLOW -> Material.YELLOW_STAINED_GLASS_PANE;
            case GREEN -> Material.LIME_STAINED_GLASS_PANE;
            case DARK_GREEN -> Material.GREEN_STAINED_GLASS_PANE;
            case DARK_AQUA -> Material.CYAN_STAINED_GLASS_PANE;
            case AQUA -> Material.LIGHT_BLUE_STAINED_GLASS_PANE;
            case DARK_BLUE -> Material.BLUE_STAINED_GLASS_PANE;
            case DARK_PURPLE -> Material.PURPLE_STAINED_GLASS_PANE;
            case LIGHT_PURPLE -> Material.MAGENTA_STAINED_GLASS_PANE;
            case GRAY -> Material.LIGHT_GRAY_STAINED_GLASS_PANE;
            case DARK_GRAY -> Material.GRAY_STAINED_GLASS_PANE;
            case BLACK -> Material.BLACK_STAINED_GLASS_PANE;
        };
    }
}
