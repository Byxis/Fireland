package fr.byxis.fireland.hub.map.menu;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.map.MapZone;
import fr.byxis.fireland.hub.map.MapZones;
import fr.byxis.fireland.hub.map.ZoneEditor;
import fr.byxis.fireland.hub.map.MapZoneMessage;
import fr.byxis.fireland.hub.map.ZoneReview;
import fr.byxis.fireland.hub.map.ZoneState;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The menu of one zone. The builders send it, and the reviewers approve it or give it back.
 */
class ZoneSheet
{
    private static final int ROWS = 6;
    private static final MenuCard HEAD = new MenuCard(0, 3, 3);
    private static final MenuCard GO_LARGE = new MenuCard(3, 6, 3);
    private static final MenuCard GO_SMALL = new MenuCard(3, 6, 1);
    private static final MenuCard APPROVE = new MenuCard(12, 3, 2);
    private static final MenuCard REFUSE = new MenuCard(15, 3, 2);
    private static final MenuCard SEND = new MenuCard(27, 9, 1);
    private static final MenuCard RESIZE = new MenuCard(36, 3, 1);
    private static final MenuCard REFRESH = new MenuCard(39, 3, 1);
    private static final MenuCard DELETE = new MenuCard(42, 3, 1);

    private final MapZones m_zones;
    private final ZoneEditor m_editor;
    private final ZoneReview m_review;
    private final ZoneSketches m_sketches;
    private final ZoneQuestions m_questions;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _zones     every zone
     * @param _editor    goes to a zone
     * @param _review    submits, approves and refuses
     * @param _sketches  chooses new corners
     * @param _questions asks for a reason or a confirmation
     * @param _messages  the texts
     */
    ZoneSheet(MapZones _zones, ZoneEditor _editor, ZoneReview _review, ZoneSketches _sketches, ZoneQuestions _questions,
              Messages _messages)
    {
        this.m_zones = _zones;
        this.m_editor = _editor;
        this.m_review = _review;
        this.m_sketches = _sketches;
        this.m_questions = _questions;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show a zone.
     *
     * @param _player the builder or the reviewer
     * @param _name   the name of the zone
     * @param _back   opens the list
     */
    void open(Player _player, String _name, Consumer<MenuClick> _back)
    {
        Optional<MapZone> found = find(_player, _name);
        if (found.isEmpty())
        {
            _player.closeInventory();
            return;
        }
        MapZone zone = found.get();
        boolean isReviewer = isReviewer(_player);
        boolean isReviewed = isReviewer && zone.state().isReviewed();
        boolean canSend = !isReviewed && zone.state() != ZoneState.SUBMITTED;
        Menu menu = new Menu(m_messages.text(_player, MapZoneMessage.SHEET_TITLE, MapZone.placeholder(_name)), ROWS,
                new MenuDrawing(drawingOf(isReviewer, isReviewed, canSend), m_messages.languageOf(_player),
                        ZoneDrawing.sheet(zone, m_messages.languageOf(_player))));
        m_layout.apply(menu, _player, _back);
        menu.set(middleOf(HEAD), HEAD, MenuButton.decoration(MenuIcon.of(Material.FILLED_MAP,
                m_messages.text(_player, MapZoneMessage.ZONE, MapZone.placeholder(_name)), describe(_player, zone))));
        MenuCard goCard = isReviewed ? GO_SMALL : GO_LARGE;
        menu.set(middleOf(goCard), goCard, button(_player, _name, Material.ENDER_PEARL, m_editor::go, MapZoneMessage.GO));
        if (isReviewed)
        {
            menu.set(middleOf(APPROVE), APPROVE, reviewButton(_player, _name, Material.LIME_CONCRETE,
                    (reviewer, reviewed) -> m_review.approve(reviewer, reviewed, false),
                    MapZoneMessage.APPROVE, MapZoneMessage.APPROVE_HELP));
            menu.set(middleOf(REFUSE), REFUSE, reviewButton(_player, _name, Material.RED_CONCRETE,
                    (reviewer, reviewed) -> askReason(reviewer, reviewed, _back),
                    MapZoneMessage.GIVE_BACK, MapZoneMessage.GIVE_BACK_HELP));
        }
        if (canSend)
        {
            menu.set(middleOf(SEND), SEND, button(_player, _name, Material.WRITABLE_BOOK, m_review::submit,
                    MapZoneMessage.SEND, MapZoneMessage.SEND_HELP));
        }
        addRareButtons(menu, _player, _name, _back);
        menu.open(_player);
    }

    private void addRareButtons(Menu _menu, Player _player, String _name, Consumer<MenuClick> _back)
    {
        _menu.set(middleOf(RESIZE), RESIZE, button(_player, _name, Material.DEBUG_STICK,
                (builder, zone) -> m_sketches.start(builder, zone.name()), MapZoneMessage.RESIZE, MapZoneMessage.RESIZE_HELP));
        _menu.set(middleOf(REFRESH), REFRESH, button(_player, _name, Material.GRASS_BLOCK, (builder, zone) ->
                        m_questions.confirm(builder, zone.name(), MapZoneMessage.ASK_REFRESH, MapZoneMessage.ASK_REFRESH_HELP,
                                () -> find(builder, zone.name()).ifPresent(current -> m_review.refresh(builder, current)),
                                () -> open(builder, zone.name(), _back)),
                MapZoneMessage.REFRESH, MapZoneMessage.ASK_REFRESH_HELP));
        if (isReviewer(_player))
        {
            _menu.set(middleOf(DELETE), DELETE, reviewButton(_player, _name, Material.BARRIER, (reviewer, zone) ->
                            m_questions.confirm(reviewer, zone.name(), MapZoneMessage.ASK_DELETE, MapZoneMessage.ASK_DELETE_HELP,
                                    () -> find(reviewer, zone.name())
                                            .ifPresent(current -> m_review.delete(reviewer, current)),
                                    () -> open(reviewer, zone.name(), _back)),
                    MapZoneMessage.DELETE, MapZoneMessage.ASK_DELETE_HELP));
        }
    }

    private static String drawingOf(boolean _isReviewer, boolean _isReviewed, boolean _canSend)
    {
        if (_isReviewed)
        {
            return "zone_review";
        }
        if (!_canSend)
        {
            return "zone_waiting";
        }
        return _isReviewer ? "zone_work_staff" : "zone_work";
    }

    /**
     * Write what is known about a zone.
     *
     * @param _reader who reads it
     * @param _zone   the zone
     * @return its state, its size, who submitted it and why it was refused
     */
    Component[] describe(Player _reader, MapZone _zone)
    {
        List<Component> lines = new ArrayList<>();
        lines.add(m_messages.text(_reader, MapZoneMessage.STATE,
                Placeholder.component("state", m_messages.text(_reader, _zone.state().title()))));
        lines.add(m_messages.text(_reader, MapZoneMessage.SIZE, Placeholders.number("width", _zone.area().width()),
                Placeholders.number("length", _zone.area().length())));
        if (!_zone.author().isEmpty())
        {
            lines.add(m_messages.text(_reader, MapZoneMessage.AUTHOR, Placeholder.unparsed("player", _zone.author())));
        }
        if (!_zone.reason().isEmpty())
        {
            lines.add(m_messages.text(_reader, MapZoneMessage.REASON, Placeholder.unparsed("reason", _zone.reason())));
        }
        return lines.toArray(Component[]::new);
    }

    private void askReason(Player _reviewer, MapZone _zone, Consumer<MenuClick> _back)
    {
        m_questions.askReason(_reviewer, _zone.name(), reason ->
        {
            if (reason.isEmpty())
            {
                askReason(_reviewer, _zone, _back);
                return;
            }
            find(_reviewer, _zone.name()).ifPresent(current -> m_review.refuse(_reviewer, current, reason));
        }, () -> open(_reviewer, _zone.name(), _back));
    }

    private MenuButton reviewButton(Player _player, String _zone, Material _icon, BiConsumer<Player, MapZone> _action,
                                    MapZoneMessage _name, MapZoneMessage... _help)
    {
        return button(_player, _zone, _icon, (reviewer, zone) ->
        {
            if (isReviewer(reviewer))
            {
                _action.accept(reviewer, zone);
            }
        }, _name, _help);
    }

    /**
     * Create a button that closes the menu, then uses the zone as it is now, because somebody else may have changed it.
     *
     * @param _player the reader
     * @param _zone   the name of the zone
     * @param _icon   the item of the plain chest
     * @param _action what a click does
     * @param _name   the name of the button
     * @param _help   the lines under it
     * @return the button
     */
    private MenuButton button(Player _player, String _zone, Material _icon, BiConsumer<Player, MapZone> _action,
                              MapZoneMessage _name, MapZoneMessage... _help)
    {
        Component[] lines = Stream.of(_help).map(line -> m_messages.text(_player, line)).toArray(Component[]::new);
        return new MenuButton(MenuIcon.of(_icon, m_messages.text(_player, _name), lines), click ->
        {
            click.player().closeInventory();
            find(click.player(), _zone).ifPresent(zone -> _action.accept(click.player(), zone));
        });
    }

    private Optional<MapZone> find(Player _player, String _name)
    {
        Optional<MapZone> zone = m_zones.find(_name);
        if (zone.isEmpty())
        {
            m_messages.error(_player, HubMessage.ZONE_UNKNOWN, MapZone.placeholder(_name));
        }
        return zone;
    }

    private static boolean isReviewer(Player _player)
    {
        return _player.hasPermission(HubPermission.MAP_PUBLISH.path());
    }

    private static int middleOf(MenuCard _card)
    {
        return _card.slot() + _card.columns() / 2 + (_card.rows() - 1) / 2 * Menu.ROW_SIZE;
    }
}
