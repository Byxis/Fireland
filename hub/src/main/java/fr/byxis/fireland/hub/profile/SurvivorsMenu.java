package fr.byxis.fireland.hub.profile;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuPages;
import fr.byxis.fireland.core.menu.MenuTile;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The heads of the survivors, where the wanted ones come first on a red tile.
 */
class SurvivorsMenu
{
    private static final int ROWS = 6;
    private static final int PAGE_SIZE = (ROWS - 1) * Menu.ROW_SIZE;
    private static final int EMPTY_SLOT = 22;

    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final MenuPages m_pages;
    private final ProfileSource m_source;
    private final ProfileOpener m_profiles;

    /**
     * Create the menu.
     *
     * @param _messages the texts
     * @param _source   reads the survivors
     * @param _profiles opens the profile of the chosen survivor
     */
    SurvivorsMenu(Messages _messages, ProfileSource _source, ProfileOpener _profiles)
    {
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
        this.m_pages = new MenuPages(_messages, PAGE_SIZE);
        this.m_source = _source;
        this.m_profiles = _profiles;
    }

    /**
     * Show the first page.
     *
     * @param _reader who reads the list
     * @param _back   opens the previous menu
     */
    void open(Player _reader, Consumer<MenuClick> _back)
    {
        openPage(_reader, 0, _back);
    }

    private void openPage(Player _reader, int _page, Consumer<MenuClick> _back)
    {
        List<Survivor> all = m_source.survivors(_reader);
        List<Survivor> shown = m_pages.shown(all, _page);
        Menu menu = new Menu(text(_reader, HubMessage.SURVIVORS_TITLE), ROWS,
                new MenuDrawing("people", m_messages.languageOf(_reader), IntStream.range(0, shown.size())
                        .filter(slot -> shown.get(slot).isHunted())
                        .mapToObj(MenuTile.ALERT::at)
                        .toList()));
        m_layout.apply(menu, _reader, _back);
        Consumer<MenuClick> reopen = click -> openPage(click.player(), _page, _back);
        for (int slot = 0; slot < shown.size(); slot++)
        {
            menu.set(slot, head(_reader, shown.get(slot), reopen));
        }
        if (all.isEmpty())
        {
            menu.set(EMPTY_SLOT, MenuButton.decoration(MenuIcon.of(Material.BARRIER,
                    text(_reader, HubMessage.SURVIVORS_EMPTY))));
        }
        m_pages.addArrows(menu, _reader, _page, m_pages.hasNext(all.size(), _page),
                (reader, page) -> openPage(reader, page, _back));
        menu.open(_reader);
    }

    private MenuButton head(Player _reader, Survivor _survivor, Consumer<MenuClick> _back)
    {
        List<Component> lines = new ArrayList<>();
        _survivor.faction().ifPresent(faction -> lines.add(text(_reader, HubMessage.PROFILE_FACTION,
                Placeholder.unparsed("faction", faction))));
        if (_survivor.bounty() > 0)
        {
            lines.add(text(_reader, HubMessage.PROFILE_BOUNTY, number("money", _survivor.bounty())));
        }
        if (!_survivor.isOnline())
        {
            lines.add(text(_reader, HubMessage.PROFILE_OFFLINE));
        }
        UUID player = _survivor.player();
        return new MenuButton(MenuIcon.head(player, text(_reader, HubMessage.PROFILE_NAME,
                Placeholder.unparsed("player", _survivor.name())), lines.toArray(Component[]::new)),
                click -> m_profiles.open(click.player(), player, Optional.of(_back)));
    }

    private Component text(Player _reader, MessageKey _key, TagResolver... _values)
    {
        return m_messages.text(_reader, _key, _values);
    }

    /**
     * Open the profile of a survivor.
     */
    @FunctionalInterface
    interface ProfileOpener
    {
        /**
         * Open it.
         *
         * @param _reader who reads it
         * @param _player the survivor
         * @param _back   opens the previous menu
         */
        void open(Player _reader, UUID _player, Optional<Consumer<MenuClick>> _back);
    }
}
