package fr.byxis.fireland.hub.map.menu;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.map.MapZone;
import fr.byxis.fireland.hub.map.MapZones;
import fr.byxis.fireland.hub.map.MapZoneMessage;
import fr.byxis.fireland.hub.map.border.ZoneBorders;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The menu of the builders: the zones in progress, the ones to review and the ones that are ready.
 */
public class ZoneMenu
{
    private static final int ROWS = 6;
    private static final int EMPTY_SLOT = 22;
    private static final int TAB_WIDTH = 3;
    private static final MenuCard NEW_CARD = new MenuCard(45, 3, 1);
    private static final MenuCard BORDERS_CARD = new MenuCard(48, 3, 1);
    private static final int PREVIOUS_SLOT = 51;
    private static final int NEXT_SLOT = 52;

    private final MapZones m_zones;
    private final ZoneSheet m_sheet;
    private final ZoneSketches m_sketches;
    private final ZoneBorders m_borders;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _zones    every zone
     * @param _sheet    shows one zone
     * @param _sketches chooses the corners of a new zone
     * @param _borders  shows or hides the borders
     * @param _messages the texts
     */
    ZoneMenu(MapZones _zones, ZoneSheet _sheet, ZoneSketches _sketches, ZoneBorders _borders, Messages _messages)
    {
        this.m_zones = _zones;
        this.m_sheet = _sheet;
        this.m_sketches = _sketches;
        this.m_borders = _borders;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show the zone where a builder stands. Outside any zone, show the list, with what waits for a reviewer first.
     *
     * @param _player the builder
     */
    public void open(Player _player)
    {
        m_zones.at(_player.getLocation().getBlockX(), _player.getLocation().getBlockZ()).ifPresentOrElse(
                zone -> openSheet(_player, zone.name(), firstTab(_player), 0), () -> openList(_player, firstTab(_player), 0));
    }

    private ZoneTab firstTab(Player _player)
    {
        boolean mustReview = _player.hasPermission(HubPermission.MAP_PUBLISH.path())
                && !ZoneTab.REVIEW.of(m_zones).isEmpty();
        return mustReview ? ZoneTab.REVIEW : ZoneTab.WORKS;
    }

    private void openSheet(Player _player, String _zone, ZoneTab _tab, int _page)
    {
        m_sheet.open(_player, _zone, back -> openList(back.player(), _tab, _page));
    }

    private void openList(Player _player, ZoneTab _tab, int _page)
    {
        List<MapZone> zones = _tab.of(m_zones);
        List<MapZone> shown = zones.stream().skip((long) _page * ZoneDrawing.PAGE_SIZE).limit(ZoneDrawing.PAGE_SIZE).toList();
        Menu menu = new Menu(m_messages.text(_player, MapZoneMessage.LIST_TITLE), ROWS,
                new MenuDrawing(_tab.drawing(), m_messages.languageOf(_player), drawingOf(_player, shown)));
        m_layout.apply(menu, _player);
        for (ZoneTab tab : ZoneTab.values())
        {
            int slot = tab.ordinal() * TAB_WIDTH;
            Component title = m_messages.text(_player, tab.title(), Placeholders.number("count", tab.of(m_zones).size()));
            menu.set(slot + 1, new MenuCard(slot, TAB_WIDTH, 1),
                    new MenuButton(MenuIcon.of(tab.icon(), title), click -> openList(click.player(), tab, 0)));
        }
        for (int index = 0; index < shown.size(); index++)
        {
            MapZone zone = shown.get(index);
            MenuCard card = ZoneDrawing.card(index);
            menu.set(card.slot() + 1, card, new MenuButton(iconOf(_player, _tab, zone),
                    click -> openSheet(click.player(), zone.name(), _tab, _page)));
        }
        if (shown.isEmpty())
        {
            menu.set(EMPTY_SLOT, MenuButton.decoration(
                    MenuIcon.of(Material.PAPER, m_messages.text(_player, MapZoneMessage.EMPTY))));
        }
        addLastRow(menu, _player, _tab, _page);
        if (_page > 0)
        {
            menu.set(PREVIOUS_SLOT, pageButton(_player, EconomyMessage.PREVIOUS_PAGE, _tab, _page - 1));
        }
        if (zones.size() > (_page + 1) * ZoneDrawing.PAGE_SIZE)
        {
            menu.set(NEXT_SLOT, pageButton(_player, EconomyMessage.NEXT_PAGE, _tab, _page + 1));
        }
        menu.open(_player);
    }

    private List<MenuText> drawingOf(Player _player, List<MapZone> _shown)
    {
        List<MenuText> texts = new ArrayList<>();
        Stream.of(ZoneTab.values()).forEach(tab -> texts.add(ZoneDrawing.count(tab, tab.of(m_zones).size())));
        for (int index = 0; index < _shown.size(); index++)
        {
            texts.addAll(ZoneDrawing.card(index, _shown.get(index), m_messages.languageOf(_player)));
        }
        return texts;
    }

    private void addLastRow(Menu _menu, Player _player, ZoneTab _tab, int _page)
    {
        _menu.set(NEW_CARD.slot() + 1, NEW_CARD, new MenuButton(MenuIcon.of(Material.DEBUG_STICK,
                m_messages.text(_player, MapZoneMessage.NEW), m_messages.text(_player, MapZoneMessage.NEW_HELP)), click ->
        {
            click.player().closeInventory();
            m_sketches.start(click.player(), null);
        }));
        boolean isShown = m_borders.isShown(_player);
        _menu.set(BORDERS_CARD.slot() + 1, BORDERS_CARD, new MenuButton(MenuIcon.of(isShown ? Material.LIME_DYE : Material.GRAY_DYE,
                m_messages.text(_player, isShown ? MapZoneMessage.BORDERS_SHOWN : MapZoneMessage.BORDERS_HIDDEN)), click ->
        {
            m_borders.toggle(click.player());
            openList(click.player(), _tab, _page);
        }, new MenuModel(isShown ? "switch_on" : "switch_off")));
    }

    private MenuButton pageButton(Player _player, MessageKey _name, ZoneTab _tab, int _page)
    {
        return new MenuButton(MenuIcon.of(Material.ARROW, m_messages.text(_player, _name)),
                click -> openList(click.player(), _tab, _page),
                _name == EconomyMessage.NEXT_PAGE ? MenuModel.NEXT_PAGE : MenuModel.PREVIOUS_PAGE);
    }

    private ItemStack iconOf(Player _player, ZoneTab _tab, MapZone _zone)
    {
        return MenuIcon.of(_zone.reason().isEmpty() ? _tab.icon() : Material.RED_CONCRETE,
                m_messages.text(_player, MapZoneMessage.ZONE, MapZone.placeholder(_zone.name())),
                m_sheet.describe(_player, _zone));
    }
}
