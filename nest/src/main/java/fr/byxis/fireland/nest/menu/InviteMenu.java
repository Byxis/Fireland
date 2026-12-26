package fr.byxis.fireland.nest.menu;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.menu.MenuTile;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.nest.NestLinks;
import fr.byxis.fireland.nest.NestMessage;
import fr.byxis.fireland.nest.NestTexts;
import fr.byxis.fireland.nest.entry.Doorway;
import fr.byxis.fireland.nest.expedition.Expedition;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

/**
 * The members of the faction of the leader, who can be invited if they are connected.
 */
public class InviteMenu
{
    private static final int ROWS = 6;

    private final Doorway m_doorway;
    private final NestLinks m_links;
    private final PlayerDirectory m_players;
    private final NestTexts m_texts;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _doorway  sends the invitations
     * @param _links    gives the members of the faction
     * @param _players  gives the names of the players who are away
     * @param _messages the texts
     */
    public InviteMenu(Doorway _doorway, NestLinks _links, PlayerDirectory _players, Messages _messages)
    {
        this.m_doorway = _doorway;
        this.m_links = _links;
        this.m_players = _players;
        this.m_texts = new NestTexts(_messages);
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show the menu.
     *
     * @param _leader the leader of the group
     * @param _group  the group
     * @param _back   opens the previous menu
     */
    public void open(Player _leader, Expedition _group, Consumer<MenuClick> _back)
    {
        List<KnownPlayer> guests = m_links.factionOf().apply(_leader.getUniqueId()).stream()
                .filter(member -> !_group.members().contains(member))
                .flatMap(member -> m_players.find(member).stream())
                .sorted(Comparator.<KnownPlayer>comparingInt(guest -> isConnected(guest.uuid()) ? 0 : 1)
                        .thenComparing(KnownPlayer::name, String.CASE_INSENSITIVE_ORDER))
                .limit((ROWS - 1) * Menu.ROW_SIZE).toList();
        List<MenuText> connected = IntStream.range(0, guests.size())
                .filter(slot -> isConnected(guests.get(slot).uuid())).mapToObj(MenuTile.ACTIVE::at).toList();
        Menu menu = new Menu(m_texts.of(_leader, NestMessage.INVITE_TITLE), ROWS,
                new MenuDrawing("people", m_messages.languageOf(_leader), connected));
        m_layout.apply(menu, _leader, _back);
        for (int slot = 0; slot < guests.size(); slot++)
        {
            menu.set(slot, button(_leader, guests.get(slot), _group, _back));
        }
        menu.open(_leader);
    }

    private MenuButton button(Player _leader, KnownPlayer _guest, Expedition _group, Consumer<MenuClick> _back)
    {
        boolean isConnected = isConnected(_guest.uuid());
        TagResolver name = Placeholder.unparsed("player", _guest.name());
        ItemStack icon = MenuIcon.of(Material.PLAYER_HEAD, m_texts.of(_leader, NestMessage.INVITE_PLAYER, name),
                m_texts.of(_leader, isConnected ? NestMessage.INVITE_CLICK : NestMessage.INVITE_AWAY));
        icon.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(Bukkit.getOfflinePlayer(_guest.uuid())));
        return isConnected ? new MenuButton(icon, click -> invite(click.player(), _guest.uuid(), _group, _back))
                : MenuButton.decoration(icon);
    }

    private void invite(Player _leader, UUID _guest, Expedition _group, Consumer<MenuClick> _back)
    {
        Player guest = Bukkit.getPlayer(_guest);
        if (guest != null && _group.isLedBy(_leader.getUniqueId()))
        {
            m_doorway.invite(_leader, guest, _group);
        }
        open(_leader, _group, _back);
    }

    private static boolean isConnected(UUID _player)
    {
        return Bukkit.getPlayer(_player) != null;
    }
}
