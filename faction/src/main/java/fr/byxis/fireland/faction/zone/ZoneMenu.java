package fr.byxis.fireland.faction.zone;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuBoard;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuFont;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.menu.MenuSign;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.faction.DyedMaterial;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Perk;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The zones, as the members of a faction see them: the ones of the faction first, with the teleport, then the other ones.
 */
class ZoneMenu
{
    private static final int ROWS = 6;
    private static final int FIRST_SLOT = 10;
    private static final int ZONES_PER_ROW = 7;
    private static final int PAGE_SIZE = 15;
    private static final int PREVIOUS_SLOT = 48;
    private static final int NEXT_SLOT = 50;
    private static final int SIGN_Y = 2;
    private static final int MONEY_Y = 9;
    private static final TextColor OWNED_COLOR = TextColor.color(0x7ED957);
    private static final TextColor MONEY_COLOR = TextColor.color(0xFFD84A);

    private final ZoneFile m_file;
    private final Zones m_zones;
    private final Factions m_factions;
    private final ZoneTravel m_travel;
    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final Clock m_clock;

    /**
     * Create the menu.
     *
     * @param _file     the zones
     * @param _zones    who holds them
     * @param _factions the factions
     * @param _travel   the teleport
     * @param _messages the texts
     * @param _clock    the current date
     */
    ZoneMenu(ZoneFile _file, Zones _zones, Factions _factions, ZoneTravel _travel, Messages _messages, Clock _clock)
    {
        this.m_file = _file;
        this.m_zones = _zones;
        this.m_factions = _factions;
        this.m_travel = _travel;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
        this.m_clock = _clock;
    }

    /**
     * Create the button that opens this menu.
     *
     * @param _player the reader
     * @param _back   opens the previous menu
     * @return the button
     */
    MenuButton button(Player _player, Consumer<MenuClick> _back)
    {
        return new MenuButton(MenuIcon.of(Material.GRASS_BLOCK, m_messages.text(_player, ZoneMessage.MENU_BUTTON),
                m_messages.text(_player, ZoneMessage.MENU_ABOUT)), click -> open(click.player(), 0, _back));
    }

    private void open(Player _player, int _page, Consumer<MenuClick> _back)
    {
        m_factions.factionOf(_player.getUniqueId()).ifPresent(faction ->
        {
            List<Zone> all = m_file.all().stream().sorted(Comparator.comparing(zone -> !isOwned(zone, faction))).toList();
            List<Zone> zones = all.stream().skip((long) _page * PAGE_SIZE).limit(PAGE_SIZE).toList();
            List<MenuText> texts = IntStream.range(0, zones.size()).boxed()
                    .flatMap(index -> drawing(faction, zones.get(index), index).stream()).toList();
            Menu menu = new Menu(m_messages.text(_player, ZoneMessage.MENU_TITLE), ROWS,
                    new MenuDrawing("zones", m_messages.languageOf(_player), texts));
            m_layout.apply(menu, _player, _back);
            for (int index = 0; index < zones.size(); index++)
            {
                int slot = FIRST_SLOT + index / ZONES_PER_ROW * Menu.ROW_SIZE + index % ZONES_PER_ROW;
                menu.set(slot, MenuBoard.card(index), zoneButton(_player, faction, zones.get(index)));
            }
            if (_page > 0)
            {
                menu.set(PREVIOUS_SLOT, new MenuButton(MenuIcon.of(Material.ARROW,
                        m_messages.text(_player, EconomyMessage.PREVIOUS_PAGE)),
                        click -> open(click.player(), _page - 1, _back), MenuModel.PREVIOUS_PAGE));
            }
            if (all.size() > (_page + 1) * PAGE_SIZE)
            {
                menu.set(NEXT_SLOT, new MenuButton(MenuIcon.of(Material.ARROW,
                        m_messages.text(_player, EconomyMessage.NEXT_PAGE)),
                        click -> open(click.player(), _page + 1, _back), MenuModel.NEXT_PAGE));
            }
            menu.open(_player);
        });
    }

    private List<MenuText> drawing(Faction _faction, Zone _zone, int _index)
    {
        int left = MenuBoard.detailsX(_index);
        int top = MenuBoard.top(_index);
        boolean isOwned = isOwned(_zone, _faction);
        List<MenuText> texts = new ArrayList<>();
        texts.add(boardOf(_zone, isOwned).at(_index));
        if (isOwned)
        {
            MenuSign sign = _faction.owns(Perk.ZONE_TELEPORT) ? MenuSign.TRAVEL : MenuSign.CHECK;
            texts.add(sign.at(left, top + SIGN_Y, OWNED_COLOR));
        }
        texts.add(new MenuText(MenuFont.DIGITS, left, top + MONEY_Y, _zone.value(ZoneValue.DAILY_MONEY) + "$", MONEY_COLOR));
        return texts;
    }

    private MenuBoard boardOf(Zone _zone, boolean _isOwned)
    {
        if (_isOwned)
        {
            return MenuBoard.OPEN;
        }
        return m_zones.ownerOf(_zone.id()).isPresent() ? MenuBoard.HOSTILE : MenuBoard.OCCUPIED;
    }

    private boolean isOwned(Zone _zone, Faction _faction)
    {
        return m_zones.ownerOf(_zone.id()).filter(owner -> owner.faction() == _faction.id()).isPresent();
    }

    private MenuButton zoneButton(Player _player, Faction _faction, Zone _zone)
    {
        Optional<Ownership> ownership = m_zones.ownerOf(_zone.id());
        Optional<Faction> owner = ownership.flatMap(held -> m_factions.find(held.faction()));
        List<Component> lines = new ArrayList<>();
        owner.ifPresentOrElse(
                holder -> lines.add(m_messages.text(_player, ZoneMessage.MENU_OWNER, FactionTexts.faction(holder))),
                () -> lines.add(m_messages.text(_player, ZoneMessage.MENU_FREE)));
        ownership.ifPresent(held ->
        {
            lines.add(m_messages.text(_player, ZoneMessage.MENU_CONTESTABLE,
                    FactionTexts.moment(held.contestableAt(_zone))));
            lines.add(m_messages.text(_player, ZoneMessage.MENU_END, FactionTexts.moment(held.endsAt(_zone))));
        });
        lines.add(m_messages.text(_player, ZoneMessage.MENU_DAILY,
                number("money", _zone.value(ZoneValue.DAILY_MONEY))));
        Duration held = m_zones.heldFor(_zone.id(), _faction.id(), m_clock.instant());
        lines.add(m_messages.text(_player, ZoneMessage.MENU_HELD, duration(held)));
        boolean canTravel = isOwned(_zone, _faction) && _faction.owns(Perk.ZONE_TELEPORT);
        if (canTravel)
        {
            lines.add(m_messages.text(_player, ZoneMessage.MENU_TRAVEL,
                    number("price", _zone.value(ZoneValue.TRAVEL_PRICE))));
        }
        DyeColor color = owner.map(holder -> holder.color().dye()).orElse(DyeColor.WHITE);
        ItemStack icon = MenuIcon.of(DyedMaterial.BANNER.of(color),
                m_messages.text(_player, ZoneMessage.MENU_NAME, ZoneMessage.zone(_zone)), lines.toArray(Component[]::new));
        return canTravel ? new MenuButton(icon, click ->
        {
            click.player().closeInventory();
            m_travel.start(click.player(), _zone);
        }) : MenuButton.decoration(icon);
    }

    private static TagResolver duration(Duration _duration)
    {
        return TagResolver.resolver(number("days", _duration.toDays()), number("hours", _duration.toHoursPart()),
                number("minutes", _duration.toMinutesPart()));
    }
}
