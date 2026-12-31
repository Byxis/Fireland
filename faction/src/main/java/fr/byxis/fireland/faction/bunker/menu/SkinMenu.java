package fr.byxis.fireland.faction.bunker.menu;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuBoard;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuSign;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.bunker.Bunker;
import fr.byxis.fireland.faction.bunker.BunkerActions;
import fr.byxis.fireland.faction.bunker.BunkerMessage;
import fr.byxis.fireland.faction.bunker.BunkerRules;
import fr.byxis.fireland.faction.bunker.BunkerSites;
import fr.byxis.fireland.faction.bunker.BunkerSkin;
import fr.byxis.fireland.faction.bunker.BunkerSkins;
import fr.byxis.fireland.faction.bunker.Bunkers;
import fr.byxis.fireland.faction.bunker.Visits;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The looks of a bunker: the one in use and the ones that the leader owns, with where to buy the others.
 */
public class SkinMenu
{
    private static final int ROWS = 6;
    private static final int SIGN_Y = 5;
    private static final int SHOP_SLOT = 49;
    private static final TextColor EQUIPPED_COLOR = TextColor.color(0x7ED957);
    private static final TextColor LOCKED_COLOR = TextColor.color(0xA8A08E);

    private final Bunkers m_bunkers;
    private final BunkerRules m_rules;
    private final BunkerSites m_sites;
    private final BunkerSkins m_skins;
    private final Visits m_visits;
    private final BunkerActions m_actions;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _bunkers  the bunkers
     * @param _rules    the looks
     * @param _sites    tells which looks can be built
     * @param _skins    tells when a look can change
     * @param _visits   who is inside
     * @param _actions  what the buttons do
     * @param _messages the texts
     */
    public SkinMenu(Bunkers _bunkers, BunkerRules _rules, BunkerSites _sites, BunkerSkins _skins, Visits _visits,
            BunkerActions _actions, Messages _messages)
    {
        this.m_bunkers = _bunkers;
        this.m_rules = _rules;
        this.m_sites = _sites;
        this.m_skins = _skins;
        this.m_visits = _visits;
        this.m_actions = _actions;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show the looks of the bunker where the leader is.
     *
     * @param _player the leader
     * @param _back   opens the previous menu
     */
    void open(Player _player, Consumer<MenuClick> _back)
    {
        m_visits.ownBunkerOf(_player).flatMap(faction -> m_bunkers.find(faction.id())).ifPresent(bunker ->
        {
            List<BunkerSkin> skins = m_rules.skins().stream()
                    .filter(skin -> bunker.skin().equals(skin.id()) || skin.isOwnedBy(_player))
                    .toList();
            List<MenuText> texts = IntStream.range(0, skins.size()).boxed()
                    .flatMap(index -> drawing(_player, bunker, skins.get(index), index).stream()).toList();
            Menu menu = new Menu(m_messages.text(_player, BunkerMessage.SKINS_TITLE), ROWS,
                    new MenuDrawing("bunker_skins", m_messages.languageOf(_player), texts));
            for (int index = 0; index < skins.size(); index++)
            {
                menu.set(index, MenuBoard.card(index), button(_player, bunker, skins.get(index)));
            }
            m_layout.apply(menu, _player, _back);
            menu.set(SHOP_SLOT, MenuButton.decoration(MenuIcon.of(Material.BOOK,
                    m_messages.text(_player, BunkerMessage.SKIN_SHOP),
                    m_messages.text(_player, BunkerMessage.SKIN_SHOP_ABOUT))));
            menu.open(_player);
        });
    }

    private List<MenuText> drawing(Player _player, Bunker _bunker, BunkerSkin _skin, int _index)
    {
        int left = MenuBoard.detailsX(_index);
        int top = MenuBoard.top(_index) + SIGN_Y;
        if (_bunker.skin().equals(_skin.id()))
        {
            return List.of(MenuBoard.OPEN.at(_index), MenuSign.CHECK.at(left, top, EQUIPPED_COLOR));
        }
        if (!m_sites.has(_skin.id(), _bunker.level()))
        {
            return List.of(MenuBoard.CLOSED.at(_index), MenuSign.LOCK.at(left, top, LOCKED_COLOR));
        }
        return List.of(MenuBoard.OCCUPIED.at(_index));
    }

    private MenuButton button(Player _player, Bunker _bunker, BunkerSkin _skin)
    {
        Component name = m_messages.text(_player, BunkerMessage.SKIN_NAME,
                Placeholder.unparsed("skin", _skin.nameIn(m_messages.languageOf(_player))));
        return new MenuButton(MenuIcon.of(_skin.icon(), name, state(_player, _bunker, _skin).toArray(Component[]::new)),
                click ->
                {
                    click.player().closeInventory();
                    m_actions.choose(click.player(), _skin);
                });
    }

    private List<Component> state(Player _player, Bunker _bunker, BunkerSkin _skin)
    {
        if (_bunker.skin().equals(_skin.id()))
        {
            return List.of(m_messages.text(_player, BunkerMessage.SKIN_EQUIPPED));
        }
        List<Component> lines = new ArrayList<>();
        if (!m_sites.has(_skin.id(), _bunker.level()))
        {
            lines.add(m_messages.text(_player, BunkerMessage.SKIN_MISSING));
        }
        Optional<Instant> next = m_skins.nextChangeOf(_bunker);
        next.ifPresent(date -> lines.add(m_messages.text(_player, BunkerMessage.SKIN_WAIT, FactionTexts.date(date))));
        return lines.isEmpty() ? List.of(m_messages.text(_player, BunkerMessage.SKIN_READY)) : lines;
    }
}
