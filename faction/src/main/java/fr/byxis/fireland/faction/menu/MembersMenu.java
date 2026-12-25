package fr.byxis.fireland.faction.menu;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.menu.MenuTile;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionMessage;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Member;
import fr.byxis.fireland.faction.RoleName;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The list of the members of a faction, from the leader to the newest member.
 */
class MembersMenu
{
    private static final int ROWS = 6;
    private static final int PLACES = (ROWS - 1) * Menu.ROW_SIZE;

    private final Factions m_factions;
    private final FactionTexts m_texts;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _factions the factions
     * @param _texts    the texts
     */
    MembersMenu(Factions _factions, FactionTexts _texts)
    {
        this.m_factions = _factions;
        this.m_texts = _texts;
        this.m_messages = _texts.messages();
        this.m_layout = new MenuLayout(m_messages);
    }

    /**
     * Show the members to one of them.
     *
     * @param _player the reader
     * @param _back   opens the previous menu
     */
    void open(Player _player, Consumer<MenuClick> _back)
    {
        m_factions.factionOf(_player.getUniqueId()).ifPresent(faction ->
        {
            List<UUID> members = faction.sortedMembers().stream().limit(PLACES).toList();
            List<MenuText> connected = IntStream.range(0, members.size())
                    .filter(slot -> Bukkit.getPlayer(members.get(slot)) != null).mapToObj(MenuTile.ACTIVE::at).toList();
            Menu menu = new Menu(m_messages.text(_player, FactionMessage.MEMBERS_TITLE, FactionTexts.faction(faction)),
                    ROWS, new MenuDrawing("people", m_messages.languageOf(_player), connected));
            for (int slot = 0; slot < members.size(); slot++)
            {
                menu.set(slot, MenuButton.decoration(icon(_player, faction, members.get(slot))));
            }
            m_layout.apply(menu, _player, _back);
            menu.open(_player);
        });
    }

    private ItemStack icon(Player _reader, Faction _faction, UUID _player)
    {
        Member member = _faction.members().get(_player);
        Player connected = Bukkit.getPlayer(_player);
        FactionMessage name = connected != null && _reader.canSee(connected)
                ? FactionMessage.MEMBERS_ONLINE
                : FactionMessage.MEMBERS_OFFLINE;
        return MenuIcon.head(_player, m_messages.text(_reader, name, m_texts.player(_player)),
                m_messages.text(_reader, new RoleName(member.role())),
                m_messages.text(_reader, FactionMessage.MEMBERS_SINCE, FactionTexts.date(member.since())));
    }
}
