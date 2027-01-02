package fr.byxis.fireland.hub.profile;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.common.time.PlayerTime;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.progression.nation.NationTexts;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The profile of a survivor. The own profile leads to the levels, the nation, the faction and the other survivors, and the
 * profile of another one allows to put a bounty on them.
 */
public class ProfileMenu
{
    private static final int ROWS = 5;
    private static final int HEAD_SLOT = 10;
    private static final int LEVEL_SLOT = 13;
    private static final int NATION_SLOT = 15;
    private static final int FACTION_SLOT = 22;
    private static final int LAST_SLOT = 24;
    private static final MenuCard HEAD_CARD = new MenuCard(0, 3, 4, HEAD_SLOT, true);
    private static final MenuCard LEVEL_CARD = new MenuCard(3, 3, 2);
    private static final MenuCard NATION_CARD = new MenuCard(6, 3, 2);
    private static final MenuCard FACTION_CARD = new MenuCard(21, 3, 2);
    private static final MenuCard LAST_CARD = new MenuCard(24, 3, 2);
    private static final MenuModel PORTRAIT = new MenuModel("portrait");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(PlayerTime.ZONE);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM/yyyy").withZone(PlayerTime.ZONE);
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(PlayerTime.ZONE);
    private static final String NOTHING = "-";

    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final ProfileSource m_source;
    private final ProfileActions m_actions;
    private final SurvivorsMenu m_survivors;

    /**
     * Create the menu, with the list of the survivors that leads to it.
     *
     * @param _messages the texts
     * @param _source   reads the survivors
     * @param _actions  what the buttons lead to
     */
    public ProfileMenu(Messages _messages, ProfileSource _source, ProfileActions _actions)
    {
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
        this.m_source = _source;
        this.m_actions = _actions;
        this.m_survivors = new SurvivorsMenu(_messages, _source, this::open);
    }

    /**
     * Show the profile of a survivor.
     *
     * @param _reader who reads it
     * @param _player the survivor, who can be the reader
     * @param _back   opens the previous menu, or empty if there is none
     */
    public void open(Player _reader, UUID _player, Optional<Consumer<MenuClick>> _back)
    {
        m_source.read(_reader, _player, profile -> show(_reader, profile, _back));
    }

    /**
     * Show the list of the survivors.
     *
     * @param _reader who reads it
     * @param _back   opens the previous menu
     */
    public void openSurvivors(Player _reader, Consumer<MenuClick> _back)
    {
        m_survivors.open(_reader, _back);
    }

    private void show(Player _reader, Profile _profile, Optional<Consumer<MenuClick>> _back)
    {
        if (!_reader.isOnline())
        {
            return;
        }
        boolean isOwn = _reader.getUniqueId().equals(_profile.player());
        boolean canOffer = _profile.isOnline() && m_actions.canOffer().test(_reader, _profile.player());
        List<Survivor> survivors = isOwn ? m_source.survivors(_reader) : List.of();
        Menu menu = new Menu(title(_reader, _profile, isOwn), ROWS,
                drawing(_reader, _profile, isOwn, canOffer, survivors.size()));
        _back.ifPresentOrElse(back -> m_layout.apply(menu, _reader, back), () -> m_layout.apply(menu, _reader));
        Consumer<MenuClick> reopen = click -> open(click.player(), _profile.player(), _back);
        addHead(menu, _reader, _profile, canOffer, reopen);
        addTiles(menu, _reader, _profile, isOwn, reopen);
        if (isOwn)
        {
            menu.set(LAST_SLOT, LAST_CARD, new MenuButton(MenuIcon.of(Material.SPYGLASS,
                    text(_reader, HubMessage.PROFILE_SURVIVORS)),
                    click -> m_survivors.open(click.player(), reopen)));
        }
        else if (canOffer)
        {
            menu.set(LAST_SLOT, LAST_CARD, new MenuButton(MenuIcon.of(Material.CROSSBOW,
                    text(_reader, HubMessage.PROFILE_OFFER)),
                    click -> m_actions.offer().open(click.player(), _profile.player(), reopen)));
        }
        menu.open(_reader);
    }

    private void addHead(Menu _menu, Player _reader, Profile _profile, boolean _canOffer, Consumer<MenuClick> _back)
    {
        List<Component> lines = new ArrayList<>();
        _profile.firstJoined().ifPresent(date -> lines.add(text(_reader, HubMessage.PROFILE_JOINED,
                Placeholder.unparsed("date", DAY.format(date)))));
        if (_profile.bounty() > 0)
        {
            lines.add(text(_reader, HubMessage.PROFILE_BOUNTY, number("money", _profile.bounty())));
            _profile.bountyEnd().ifPresent(end -> lines.add(text(_reader, HubMessage.PROFILE_BOUNTY_END,
                    Placeholder.unparsed("date", MOMENT.format(end)))));
        }
        if (!_profile.isOnline())
        {
            lines.add(text(_reader, HubMessage.PROFILE_OFFLINE));
        }
        _menu.set(HEAD_SLOT, HEAD_CARD, new MenuButton(MenuIcon.head(_profile.player(),
                text(_reader, HubMessage.PROFILE_NAME, Placeholder.unparsed("player", _profile.name())),
                lines.toArray(Component[]::new)), click ->
        {
            if (_canOffer)
            {
                m_actions.offer().open(click.player(), _profile.player(), _back);
            }
        }, PORTRAIT));
    }

    private void addTiles(Menu _menu, Player _reader, Profile _profile, boolean _isOwn, Consumer<MenuClick> _back)
    {
        _menu.set(LEVEL_SLOT, LEVEL_CARD, button(Material.EXPERIENCE_BOTTLE,
                text(_reader, HubMessage.PROFILE_LEVEL, number("level", _profile.level())),
                _isOwn, List.of(), text(_reader, HubMessage.PROFILE_OPEN_LEVELS),
                click -> m_actions.levels().accept(click.player(), _back)));
        _menu.set(NATION_SLOT, NATION_CARD, button(Material.WHITE_BANNER,
                text(_reader, HubMessage.PROFILE_NATION, Placeholder.component("nation",
                        text(_reader, NationTexts.nameOf(_profile.nation())))),
                _isOwn, List.of(text(_reader, HubMessage.PROFILE_RANK,
                        Placeholder.component("rank", text(_reader, _profile.rank())))),
                text(_reader, HubMessage.PROFILE_CHOOSE_NATION), click ->
                {
                    Player player = click.player();
                    player.closeInventory();
                    m_actions.nation().accept(player, () -> open(player, _profile.player(), Optional.empty()));
                }));
        Component faction = _profile.faction()
                .map(name -> text(_reader, HubMessage.PROFILE_FACTION, Placeholder.unparsed("faction", name)))
                .orElseGet(() -> text(_reader, HubMessage.PROFILE_NO_FACTION));
        _menu.set(FACTION_SLOT, FACTION_CARD, button(Material.NETHERITE_SWORD, faction, _isOwn, List.of(),
                text(_reader, HubMessage.PROFILE_OPEN_FACTION),
                click -> m_actions.faction().accept(click.player(), _back)));
    }

    private static MenuButton button(Material _material, Component _name, boolean _isOwn, List<Component> _lines,
                                     Component _help, Consumer<MenuClick> _action)
    {
        List<Component> lines = new ArrayList<>(_lines);
        if (!_isOwn)
        {
            return MenuButton.decoration(MenuIcon.of(_material, _name, lines.toArray(Component[]::new)));
        }
        lines.add(_help);
        return new MenuButton(MenuIcon.of(_material, _name, lines.toArray(Component[]::new)), _action);
    }

    private Component title(Player _reader, Profile _profile, boolean _isOwn)
    {
        return _isOwn ? text(_reader, HubMessage.PROFILE_TITLE)
                : text(_reader, HubMessage.PROFILE_OTHER_TITLE, Placeholder.unparsed("player", _profile.name()));
    }

    private MenuDrawing drawing(Player _reader, Profile _profile, boolean _isOwn, boolean _canOffer, int _survivors)
    {
        String view = _isOwn ? "profile" : _canOffer ? "profile_hunt" : "profile_other";
        String rank = _profile.grade().map(ProfileMenu::capitalized).orElseGet(() ->
                plain(_reader, HubMessage.PROFILE_CARD_LEVEL, number("level", _profile.level())));
        String bounty = _profile.bounty() > 0 ? _profile.bounty() + "$" : NOTHING;
        return ProfileDrawing.of(view, m_messages.languageOf(_reader), new ProfileDrawing.Texts(rank,
                _profile.firstJoined().map(MONTH::format).orElse(NOTHING),
                bounty,
                String.valueOf(_profile.level()),
                plain(_reader, cardNameOf(_profile.nation())),
                _profile.faction().orElse(NOTHING),
                _isOwn ? Optional.of(String.valueOf(_survivors)) : Optional.of(bounty).filter(value -> _canOffer)));
    }

    private static MessageKey cardNameOf(Nation _nation)
    {
        return switch (_nation)
        {
            case STATE -> HubMessage.PROFILE_CARD_STATE;
            case OUTCASTS -> HubMessage.PROFILE_CARD_OUTCASTS;
            case NEUTRAL -> HubMessage.PROFILE_CARD_NEUTRAL;
        };
    }

    private static String capitalized(String _grade)
    {
        return Character.toUpperCase(_grade.charAt(0)) + _grade.substring(1);
    }

    private String plain(Player _reader, MessageKey _key, TagResolver... _values)
    {
        return PlainTextComponentSerializer.plainText().serialize(text(_reader, _key, _values));
    }

    private Component text(Player _reader, MessageKey _key, TagResolver... _values)
    {
        return m_messages.text(_reader, _key, _values);
    }
}
