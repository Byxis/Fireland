package fr.byxis.fireland.economy.token;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.economy.EconomyMessage;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The menu that shows the invoices of a player, the newest first.
 */
public class InvoiceMenu
{
    private static final int ROWS = 6;
    private static final int PAGE_SIZE = (ROWS - 1) * Menu.ROW_SIZE;
    private static final int PREVIOUS_SLOT = PAGE_SIZE + 3;
    private static final int BALANCE_SLOT = PAGE_SIZE + 4;
    private static final int NEXT_SLOT = PAGE_SIZE + 5;
    private static final int EMPTY_SLOT = 22;
    private static final MenuModel BALANCE = new MenuModel("balance");
    private static final MenuModel GIVEN = new MenuModel("invoice_given");
    private static final MenuModel TAKEN = new MenuModel("invoice_taken");
    private static final MenuModel CANCELLED = new MenuModel("invoice_cancelled");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Tokens m_tokens;
    private final PlayerDirectory m_players;
    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final ZoneId m_zone;

    /**
     * Create the menu.
     *
     * @param _tokens   reads the invoices
     * @param _players  gives the name of the authors
     * @param _messages the texts
     * @param _zone     the time zone of the dates
     */
    public InvoiceMenu(Tokens _tokens, PlayerDirectory _players, Messages _messages, ZoneId _zone)
    {
        this.m_tokens = _tokens;
        this.m_players = _players;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
        this.m_zone = _zone;
    }

    /**
     * Show the newest invoices.
     *
     * @param _viewer who reads the menu
     * @param _owner  the player of the invoices
     */
    public void open(Player _viewer, KnownPlayer _owner)
    {
        open(_viewer, _owner, 0);
    }

    private void open(Player _viewer, KnownPlayer _owner, int _offset)
    {
        m_tokens.findInvoices(_owner.uuid(), _offset, PAGE_SIZE, page ->
        {
            if (_viewer.isOnline())
            {
                create(_viewer, _owner, _offset, page).open(_viewer);
            }
        }, () -> m_messages.error(_viewer, EconomyMessage.UNAVAILABLE));
    }

    private Menu create(Player _viewer, KnownPlayer _owner, int _offset, InvoicePage _page)
    {
        Menu menu = new Menu(m_messages.text(_viewer, EconomyMessage.INVOICES_TITLE,
                Placeholder.unparsed("player", _owner.name())), ROWS,
                new MenuDrawing("invoices", m_messages.languageOf(_viewer), List.of()));
        m_layout.apply(menu, _viewer);
        menu.set(BALANCE_SLOT, MenuButton.decoration(MenuIcon.of(Material.SUNFLOWER,
                text(_viewer, EconomyMessage.INVOICES_BALANCE, String.valueOf(_page.balance()))), BALANCE));
        if (_page.invoices().isEmpty())
        {
            menu.set(EMPTY_SLOT, MenuButton.decoration(MenuIcon.of(Material.BARRIER,
                    m_messages.text(_viewer, EconomyMessage.INVOICES_EMPTY))));
        }
        for (int i = 0; i < _page.invoices().size(); i++)
        {
            menu.set(i, MenuButton.decoration(icon(_viewer, _page.invoices().get(i)),
                    model(_page.invoices().get(i))));
        }
        if (_offset > 0)
        {
            menu.set(PREVIOUS_SLOT, pageButton(_viewer, EconomyMessage.PREVIOUS_PAGE, MenuModel.PREVIOUS_PAGE,
                    _owner, _offset - PAGE_SIZE));
        }
        if (_page.hasNext())
        {
            menu.set(NEXT_SLOT, pageButton(_viewer, EconomyMessage.NEXT_PAGE, MenuModel.NEXT_PAGE,
                    _owner, _offset + PAGE_SIZE));
        }
        return menu;
    }

    private MenuButton pageButton(Player _viewer, MessageKey _name, MenuModel _model, KnownPlayer _owner, int _offset)
    {
        return new MenuButton(MenuIcon.of(Material.ARROW, m_messages.text(_viewer, _name)),
                click -> open(click.player(), _owner, _offset), _model);
    }

    private ItemStack icon(Player _viewer, Invoice _invoice)
    {
        boolean isGift = _invoice.amount() >= 0;
        List<Component> lines = new ArrayList<>();
        lines.add(text(_viewer, isGift ? EconomyMessage.INVOICES_GIVEN : EconomyMessage.INVOICES_TAKEN,
                String.valueOf(Math.abs(_invoice.amount()))));
        lines.add(m_messages.text(_viewer, EconomyMessage.INVOICES_REASON,
                Placeholder.component("value", m_messages.text(_viewer, _invoice.reason()))));
        if (!_invoice.detail().isBlank())
        {
            lines.add(text(_viewer, EconomyMessage.INVOICES_DETAIL, _invoice.detail()));
        }
        if (_invoice.balanceAfter() != null)
        {
            lines.add(text(_viewer, EconomyMessage.INVOICES_BALANCE_AFTER, _invoice.balanceAfter().toString()));
        }
        if (_invoice.author() != null)
        {
            lines.add(text(_viewer, EconomyMessage.INVOICES_AUTHOR,
                    m_players.find(_invoice.author()).map(KnownPlayer::name).orElse(_invoice.author().toString())));
        }
        lines.add(text(_viewer, EconomyMessage.INVOICES_DATE, DATE.format(_invoice.createdAt().atZone(m_zone))));
        switch (_invoice.state())
        {
            case PENDING -> lines.add(m_messages.text(_viewer, EconomyMessage.INVOICES_PENDING));
            case CANCELLED -> lines.add(m_messages.text(_viewer, EconomyMessage.INVOICES_CANCELLED));
            case CONFIRMED ->
            {
            }
        }
        return MenuIcon.of(material(_invoice),
                text(_viewer, EconomyMessage.INVOICES_NUMBER, String.valueOf(_invoice.number())),
                lines.toArray(Component[]::new));
    }

    private static Material material(Invoice _invoice)
    {
        if (_invoice.state() == InvoiceState.CANCELLED)
        {
            return Material.GRAY_DYE;
        }
        return _invoice.amount() >= 0 ? Material.LIME_DYE : Material.RED_DYE;
    }

    private static MenuModel model(Invoice _invoice)
    {
        if (_invoice.state() == InvoiceState.CANCELLED)
        {
            return CANCELLED;
        }
        return _invoice.amount() >= 0 ? GIVEN : TAKEN;
    }

    private Component text(Player _viewer, MessageKey _key, String _value)
    {
        return m_messages.text(_viewer, _key, Placeholder.unparsed("value", _value));
    }
}
