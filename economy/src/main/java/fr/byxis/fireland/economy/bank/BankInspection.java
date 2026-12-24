package fr.byxis.fireland.economy.bank;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.economy.EconomyMessage;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Show the bank of any player to the staff. It shows copies of the items, which cannot be taken. If the owner has a
 * chest open, it shows the chest as it was before.
 */
public class BankInspection
{
    private static final int ROWS = 6;
    private static final int PAGE_SIZE = (ROWS - 1) * Menu.ROW_SIZE;
    private static final int PREVIOUS_SLOT = PAGE_SIZE + 3;
    private static final int ACCOUNT_SLOT = PAGE_SIZE + 4;
    private static final int NEXT_SLOT = PAGE_SIZE + 5;
    private static final MenuModel ACCOUNT = new MenuModel("account");

    private final SessionStore<BankAccount> m_connected;
    private final BankAccountRepository m_accounts;
    private final BankItems m_items;
    private final Background m_background;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the inspection.
     *
     * @param _connected  the accounts of the connected players
     * @param _accounts   the accounts of the others
     * @param _items      the items
     * @param _background runs what uses the database
     * @param _messages   the texts
     */
    public BankInspection(SessionStore<BankAccount> _connected, BankAccountRepository _accounts, BankItems _items,
            Background _background, Messages _messages)
    {
        this.m_connected = _connected;
        this.m_accounts = _accounts;
        this.m_items = _items;
        this.m_background = _background;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show a bank.
     *
     * @param _viewer who reads it
     * @param _owner  the player who owns the bank, connected or not
     */
    public void open(Player _viewer, KnownPlayer _owner)
    {
        Runnable onFailure = () -> m_messages.error(_viewer, EconomyMessage.BANK_UNAVAILABLE);
        findAccount(_owner, account -> m_items.load(_owner.uuid(), items ->
        {
            if (_viewer.isOnline())
            {
                show(_viewer, new Content(_owner.name(), account, items), 0);
            }
        }, onFailure), onFailure);
    }

    private void findAccount(KnownPlayer _owner, Consumer<BankAccount> _answer, Runnable _onFailure)
    {
        Optional<BankAccount> connected = m_connected.find(_owner.uuid());
        if (connected.isPresent())
        {
            _answer.accept(connected.get());
            return;
        }
        m_background.run(() -> m_accounts.load(_owner.uuid()), _answer, _onFailure);
    }

    private void show(Player _viewer, Content _content, int _page)
    {
        Menu menu = new Menu(m_messages.text(_viewer, EconomyMessage.BANK_INSPECTION_TITLE,
                Placeholder.unparsed("player", _content.owner())), ROWS);
        m_layout.apply(menu, _viewer);
        int first = _page * PAGE_SIZE;
        _content.items().forEach((slot, item) ->
        {
            if (slot / PAGE_SIZE == _page)
            {
                menu.set(slot - first, MenuButton.decoration(item));
            }
        });
        menu.set(ACCOUNT_SLOT, MenuButton.decoration(MenuIcon.of(Material.GOLD_INGOT,
                m_messages.text(_viewer, EconomyMessage.BANK_INSPECTION_ACCOUNT,
                        number("money", _content.account().money()),
                        number("level", _content.account().level()))), ACCOUNT));
        if (_page > 0)
        {
            menu.set(PREVIOUS_SLOT, pageButton(_viewer, EconomyMessage.PREVIOUS_PAGE, MenuModel.PREVIOUS_PAGE,
                    _content, _page - 1));
        }
        if (_content.items().keySet().stream().anyMatch(slot -> slot >= first + PAGE_SIZE))
        {
            menu.set(NEXT_SLOT, pageButton(_viewer, EconomyMessage.NEXT_PAGE, MenuModel.NEXT_PAGE,
                    _content, _page + 1));
        }
        menu.open(_viewer);
    }

    private MenuButton pageButton(Player _viewer, MessageKey _name, MenuModel _model, Content _content, int _page)
    {
        return new MenuButton(MenuIcon.of(Material.ARROW, m_messages.text(_viewer, _name)),
                click -> show(click.player(), _content, _page), _model);
    }

    /**
     * What the staff sees.
     */
    private record Content(String owner, BankAccount account, Map<Integer, ItemStack> items)
    {
    }
}
