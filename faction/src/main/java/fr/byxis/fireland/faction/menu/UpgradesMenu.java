package fr.byxis.fireland.faction.menu;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuFont;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionActions;
import fr.byxis.fireland.faction.FactionLevel;
import fr.byxis.fireland.faction.FactionMessage;
import fr.byxis.fireland.faction.FactionRules;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Perk;
import fr.byxis.fireland.faction.PerkOffer;
import fr.byxis.fireland.faction.PerkText;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * What the treasury can buy: the next level, the perks and, with a paid rank, another color.
 */
class UpgradesMenu
{
    private static final int ROWS = 6;
    private static final int LEVEL_SLOT = 22;
    private static final int COLOR_SLOT = 40;
    private static final MenuCard LEVEL_CARD = new MenuCard(18, 6, 1);
    private static final MenuCard COLOR_CARD = new MenuCard(24, 3, 1);
    private static final int LEVEL_CENTER_X = 60;
    private static final int LEVEL_Y = 59;
    private static final TextColor LEVEL_COLOR = TextColor.color(0xF2C860);
    private static final MenuModel SWITCH_ON = new MenuModel("switch_on");
    private static final MenuModel SWITCH_OFF = new MenuModel("switch_off");
    private static final List<PerkPlace> PERKS = List.of(
            new PerkPlace(Perk.FRIENDLY_FIRE, 10, new MenuCard(0, 3, 2), Material.SHIELD),
            new PerkPlace(Perk.ZONE_CAPTURE, 13, new MenuCard(3, 3, 2), Material.GRASS_BLOCK),
            new PerkPlace(Perk.CHAT_PREFIX, 16, new MenuCard(6, 3, 2), Material.FLOWER_BANNER_PATTERN),
            new PerkPlace(Perk.SKINS, 28, new MenuCard(27, 3, 2), Material.LEATHER),
            new PerkPlace(Perk.NAMES, 31, new MenuCard(30, 3, 2), Material.NAME_TAG),
            new PerkPlace(Perk.ZONE_TELEPORT, 34, new MenuCard(33, 3, 2), Material.BEACON),
            new PerkPlace(Perk.FACTION_CHAT, 49, new MenuCard(46, 7, 1), Material.WRITABLE_BOOK));

    private final Factions m_factions;
    private final FactionRules m_rules;
    private final FactionActions m_actions;
    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final ColorMenu m_colors;

    /**
     * Create the menu.
     *
     * @param _factions the factions
     * @param _rules    the prices and the limits
     * @param _actions  what the buttons do
     * @param _texts    the texts
     */
    UpgradesMenu(Factions _factions, FactionRules _rules, FactionActions _actions, FactionTexts _texts)
    {
        this.m_factions = _factions;
        this.m_rules = _rules;
        this.m_actions = _actions;
        this.m_messages = _texts.messages();
        this.m_layout = new MenuLayout(m_messages);
        this.m_colors = new ColorMenu(_factions, _actions, m_messages);
    }

    /**
     * Show the upgrades to a member.
     *
     * @param _player the reader
     * @param _back   opens the previous menu
     */
    void open(Player _player, Consumer<MenuClick> _back)
    {
        m_factions.factionOf(_player.getUniqueId()).ifPresent(faction ->
        {
            Menu menu = new Menu(m_messages.text(_player, FactionMessage.UPGRADES_TITLE, FactionTexts.faction(faction)),
                    ROWS, new MenuDrawing("faction_upgrades", m_messages.languageOf(_player),
                    List.of(MenuText.centered(MenuFont.TEXT, LEVEL_CENTER_X, LEVEL_Y, String.valueOf(faction.level()),
                            LEVEL_COLOR))));
            m_layout.apply(menu, _player, _back);
            Consumer<MenuClick> reopen = click -> open(click.player(), _back);
            menu.set(LEVEL_SLOT, LEVEL_CARD, levelButton(_player, faction, reopen));
            PERKS.forEach(place -> menu.set(place.slot(), place.card(), perkButton(_player, faction, place, reopen)));
            menu.set(COLOR_SLOT, COLOR_CARD, new MenuButton(MenuIcon.of(ColorMenu.pane(faction.color()),
                    m_messages.text(_player, FactionMessage.UPGRADES_COLOR, FactionTexts.faction(faction)),
                    m_messages.text(_player, FactionMessage.UPGRADES_COLOR_NEEDS)),
                    click -> m_colors.open(click.player(), reopen)));
            menu.open(_player);
        });
    }

    private MenuButton levelButton(Player _player, Faction _faction, Consumer<MenuClick> _reopen)
    {
        FactionLevel level = m_rules.levelOf(_faction);
        return m_rules.nextLevelOf(_faction).map(next -> new MenuButton(MenuIcon.of(Material.EXPERIENCE_BOTTLE,
                m_messages.text(_player, FactionMessage.UPGRADES_LEVEL, number("level", _faction.level() + 1)),
                price(_player, _faction, level.money()),
                m_messages.text(_player, FactionMessage.UPGRADES_MONEY, number("before", level.money()),
                        number("after", next.money())),
                m_messages.text(_player, FactionMessage.UPGRADES_MEMBERS, number("before", level.members()),
                        number("after", next.members()))), click ->
        {
            m_actions.upgrade(click.player());
            _reopen.accept(click);
        })).orElseGet(() -> MenuButton.decoration(MenuIcon.of(Material.BOOK,
                m_messages.text(_player, FactionMessage.UPGRADES_LAST))));
    }

    private MenuButton perkButton(Player _player, Faction _faction, PerkPlace _place, Consumer<MenuClick> _reopen)
    {
        Perk perk = _place.perk();
        PerkOffer offer = m_rules.offer(perk);
        List<Component> lines = new ArrayList<>();
        lines.add(m_messages.text(_player, new PerkText(perk, PerkText.Part.ABOUT)));
        lines.add(m_messages.text(_player, new PerkText(perk, PerkText.Part.DETAILS)));
        if (!_faction.owns(perk))
        {
            lines.add(m_messages.text(_player, FactionMessage.UPGRADES_NEEDS, number("level", offer.level())));
            lines.add(price(_player, _faction, offer.price()));
        }
        else
        {
            lines.add(m_messages.text(_player, FactionMessage.UPGRADES_OWNED));
        }
        boolean canToggle = perk == Perk.FRIENDLY_FIRE && _faction.owns(perk);
        if (canToggle)
        {
            lines.add(m_messages.text(_player, _faction.hasFriendlyFire()
                    ? FactionMessage.UPGRADES_TOGGLE_ON : FactionMessage.UPGRADES_TOGGLE_OFF));
        }
        return new MenuButton(MenuIcon.of(_place.icon(),
                m_messages.text(_player, new PerkText(perk, PerkText.Part.NAME)), lines.toArray(Component[]::new)), click ->
        {
            if (canToggle)
            {
                m_actions.toggleFriendlyFire(click.player());
            }
            else
            {
                m_actions.buy(click.player(), perk);
            }
            _reopen.accept(click);
        }, modelOf(_faction, perk));
    }

    private static MenuModel modelOf(Faction _faction, Perk _perk)
    {
        if (!_faction.owns(_perk))
        {
            return MenuModel.LOCK;
        }
        if (_perk == Perk.FRIENDLY_FIRE)
        {
            return _faction.hasFriendlyFire() ? SWITCH_OFF : SWITCH_ON;
        }
        return MenuModel.DONE;
    }

    private Component price(Player _player, Faction _faction, int _price)
    {
        return m_messages.text(_player, FactionMessage.UPGRADES_PRICE, number("money", _faction.money()),
                number("price", _price));
    }

    private record PerkPlace(Perk perk, int slot, MenuCard card, Material icon)
    {
    }
}
