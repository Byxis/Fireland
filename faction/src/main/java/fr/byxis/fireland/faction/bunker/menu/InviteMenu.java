package fr.byxis.fireland.faction.bunker.menu;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuPages;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.bunker.BunkerActions;
import fr.byxis.fireland.faction.bunker.BunkerMessage;
import fr.byxis.fireland.faction.bunker.Visits;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * The connected players who are not in the faction, to invite them into the bunker.
 */
class InviteMenu
{
    private static final int ROWS = 6;
    private static final int PAGE_SIZE = 45;

    private final Visits m_visits;
    private final BunkerActions m_actions;
    private final FactionTexts m_texts;
    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final MenuPages m_pages;

    /**
     * Create the menu.
     *
     * @param _visits  who is inside
     * @param _actions what the buttons do
     * @param _texts   the texts
     */
    InviteMenu(Visits _visits, BunkerActions _actions, FactionTexts _texts)
    {
        this.m_visits = _visits;
        this.m_actions = _actions;
        this.m_texts = _texts;
        this.m_messages = _texts.messages();
        this.m_layout = new MenuLayout(m_messages);
        this.m_pages = new MenuPages(m_messages, PAGE_SIZE);
    }

    /**
     * Show the players to a moderator or to the leader.
     *
     * @param _player who invites
     * @param _page   the page, from 0
     * @param _back   opens the previous menu
     */
    void open(Player _player, int _page, Consumer<MenuClick> _back)
    {
        m_visits.ownBunkerOf(_player).ifPresent(faction ->
        {
            List<? extends Player> players = Bukkit.getOnlinePlayers().stream().filter(_player::canSee)
                    .filter(player -> !faction.members().containsKey(player.getUniqueId()))
                    .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER)).toList();
            Menu menu = new Menu(m_messages.text(_player, BunkerMessage.INVITE_TITLE), ROWS,
                    new MenuDrawing("people", m_messages.languageOf(_player), List.of()));
            m_layout.apply(menu, _player, _back);
            List<Player> shown = m_pages.shown(players, _page);
            for (int slot = 0; slot < shown.size(); slot++)
            {
                menu.set(slot, button(_player, shown.get(slot).getUniqueId()));
            }
            m_pages.addArrows(menu, _player, _page, m_pages.hasNext(players.size(), _page),
                    (reader, page) -> open(reader, page, _back));
            menu.open(_player);
        });
    }

    private MenuButton button(Player _player, UUID _target)
    {
        return new MenuButton(MenuIcon.head(_target,
                m_messages.text(_player, BunkerMessage.INVITE_PLAYER, m_texts.player(_target))),
                click -> Optional.ofNullable(Bukkit.getPlayer(_target))
                        .ifPresent(target -> m_actions.invite(click.player(), target)));
    }
}
