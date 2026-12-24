package fr.byxis.fireland.nest.menu;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuFont;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.nest.NestMessage;
import fr.byxis.fireland.nest.NestTexts;
import fr.byxis.fireland.nest.entry.EntryMessages;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The menu of a group: its members, the start, the invitations and the way out. Only the leader sees what they alone can do.
 */
public class NestMenu
{
    private static final int ROWS = 3;
    private static final int MEMBERS_SLOT = 4;
    private static final int START_SLOT = 10;
    private static final int INVITE_SLOT = 13;
    private static final int LEAVE_SLOT = 16;
    private static final MenuCard START_CARD = new MenuCard(0, 3, 2);
    private static final MenuCard MEMBERS_CARD = new MenuCard(3, 2, 2);
    private static final MenuCard INVITE_CARD = new MenuCard(5, 2, 2);
    private static final MenuCard LEAVE_CARD = new MenuCard(7, 2, 2);
    private static final int MEMBERS_CENTER_X = 79;
    private static final int MEMBERS_Y = 42;
    private static final TextColor MEMBERS_COLOR = TextColor.color(0x3B2A1C);

    private final ExpeditionService m_expeditions;
    private final InviteMenu m_inviteMenu;
    private final DifficultyMenu m_difficultyMenu;
    private final EntryMessages m_refusals;
    private final NestTexts m_texts;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _expeditions    the groups
     * @param _inviteMenu     the choice of the members
     * @param _difficultyMenu the choice of the difficulty
     * @param _refusals       explains the refusals
     * @param _messages       the texts
     */
    public NestMenu(ExpeditionService _expeditions, InviteMenu _inviteMenu, DifficultyMenu _difficultyMenu,
            EntryMessages _refusals, Messages _messages)
    {
        this.m_expeditions = _expeditions;
        this.m_inviteMenu = _inviteMenu;
        this.m_difficultyMenu = _difficultyMenu;
        this.m_refusals = _refusals;
        this.m_texts = new NestTexts(_messages);
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show the menu to a member. Nothing opens for a player who left the group.
     *
     * @param _player the member
     * @param _group  the group
     */
    public void open(Player _player, Expedition _group)
    {
        if (!_group.members().contains(_player.getUniqueId()))
        {
            _player.closeInventory();
            return;
        }
        boolean canStart = _group.state() == Expedition.State.HALL && _group.isLedBy(_player.getUniqueId());
        Menu menu = new Menu(m_texts.of(_player, NestMessage.MENU_TITLE, NestTexts.name(_player, _group.nest())), ROWS,
                new MenuDrawing(canStart ? "nest" : "nest_group", m_messages.languageOf(_player),
                        List.of(MenuText.centered(MenuFont.TEXT, MEMBERS_CENTER_X, MEMBERS_Y,
                                String.valueOf(_group.members().size()), MEMBERS_COLOR))));
        m_layout.apply(menu, _player);
        menu.set(MEMBERS_SLOT, MEMBERS_CARD, MenuButton.decoration(MenuIcon.of(Material.PLAYER_HEAD,
                m_texts.of(_player, NestMessage.MENU_MEMBERS, Placeholders.number("amount", _group.members().size())),
                names(_player, _group))));
        if (canStart)
        {
            menu.set(START_SLOT, START_CARD, new MenuButton(MenuIcon.of(Material.LIME_STAINED_GLASS_PANE,
                    m_texts.of(_player, NestMessage.MENU_START)),
                    click -> m_difficultyMenu.open(click.player(), _group, back -> open(back.player(), _group))));
            menu.set(INVITE_SLOT, INVITE_CARD, new MenuButton(MenuIcon.of(Material.YELLOW_STAINED_GLASS_PANE,
                    m_texts.of(_player, NestMessage.MENU_INVITE)),
                    click -> m_inviteMenu.open(click.player(), _group, back -> open(back.player(), _group))));
        }
        menu.set(LEAVE_SLOT, LEAVE_CARD, new MenuButton(MenuIcon.of(Material.RED_STAINED_GLASS_PANE,
                m_texts.of(_player, NestMessage.MENU_LEAVE)), click -> leave(click.player())));
        menu.open(_player);
    }

    private void leave(Player _player)
    {
        _player.closeInventory();
        m_expeditions.leave(_player).ifPresent(refusal -> m_refusals.refuse(_player, refusal));
    }

    private Component[] names(Player _reader, Expedition _group)
    {
        return _group.members().stream().map(Bukkit::getPlayer).filter(Objects::nonNull)
                .map(member -> m_texts.of(_reader, _group.isLedBy(member.getUniqueId()) ? NestMessage.MENU_LEADER
                        : NestMessage.MENU_MEMBER, Placeholder.unparsed("player", member.getName())))
                .toArray(Component[]::new);
    }
}
