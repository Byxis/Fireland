package fr.byxis.fireland.trade.skin;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.trade.TradeMessage;
import fr.byxis.fireland.trade.TradePermission;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

/**
 * The menu where the staff chooses the skins on sale, and prepares the next rotation with its date. Under each skin, a green
 * or a gray pane tells whether it is chosen.
 */
public class SkinMenu
{
    private static final int ROWS = 6;
    private static final int LINES = 2;
    private static final int PAGE_SIZE = LINES * Menu.ROW_SIZE;
    private static final int EMPTY_SLOT = 22;
    private static final int PREVIOUS_SLOT = 45;
    private static final int FOLLOWING_SLOT = 46;
    private static final int COUNT_SLOT = 48;
    private static final int OTHER_VIEW_SLOT = 49;
    private static final int DATE_SLOT = 50;
    private static final int CANCEL_SLOT = 51;
    private static final MenuModel COUNT = new MenuModel("skins_count");
    private static final MenuModel ROTATION = new MenuModel("skins_rotation");
    private static final MenuModel SALE = new MenuModel("skins_sale");
    private static final MenuModel ROTATION_DATE = new MenuModel("skins_date");
    private static final MenuModel CANCEL = new MenuModel("skins_cancel");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final SkinRepository m_repository;
    private final Background m_background;
    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final RotationDate m_dates;
    private final ZoneId m_zone;

    /**
     * Create the menu.
     *
     * @param _repository reads and writes the rotation
     * @param _background runs what uses the database, one task after the other
     * @param _messages   the texts
     * @param _dates      chooses the date of the next rotation
     * @param _zone       the time zone of the dates
     */
    public SkinMenu(SkinRepository _repository, Background _background, Messages _messages, RotationDate _dates, ZoneId _zone)
    {
        this.m_repository = _repository;
        this.m_background = _background;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
        this.m_dates = _dates;
        this.m_zone = _zone;
    }

    /**
     * Show the skins on sale.
     *
     * @param _player who reads the menu
     */
    public void open(Player _player)
    {
        open(_player, View.SALE, 0);
    }

    private void open(Player _player, View _view, int _page)
    {
        m_background.run(m_repository::find, rotation ->
        {
            if (_player.isOnline())
            {
                Menu menu = new Menu(m_messages.text(_player, _view.m_title), ROWS,
                        new MenuDrawing(_view.m_drawing, m_messages.languageOf(_player), List.of()));
                fill(menu, _player, _view, _page, rotation);
                menu.open(_player);
            }
        }, () -> m_messages.error(_player, TradeMessage.SKINS_UNAVAILABLE));
    }

    private void fill(Menu _menu, Player _player, View _view, int _page, SkinRotation _rotation)
    {
        m_layout.apply(_menu, _player);
        List<Skin> skins = _rotation.skins();
        for (int i = 0; i < PAGE_SIZE; i++)
        {
            int slot = i / Menu.ROW_SIZE * 2 * Menu.ROW_SIZE + i % Menu.ROW_SIZE;
            int index = _page * PAGE_SIZE + i;
            if (index < skins.size())
            {
                Skin skin = skins.get(index);
                Consumer<MenuClick> toggle = click -> toggle(_menu, click, _view, _page, _rotation, skin);
                _menu.set(slot, new MenuButton(skinIcon(_player, _view, skin), toggle));
                _menu.set(slot + Menu.ROW_SIZE, new MenuButton(stateIcon(_player, _view, skin), toggle,
                        _view.isChosen(skin) ? MenuModel.DONE : MenuModel.UNCHOSEN));
            }
            else
            {
                _menu.set(slot, MenuButton.decoration(ItemStack.empty()));
                _menu.set(slot + Menu.ROW_SIZE, MenuButton.decoration(ItemStack.empty()));
            }
        }
        if (skins.isEmpty())
        {
            _menu.set(EMPTY_SLOT, MenuButton.decoration(MenuIcon.of(Material.BARRIER, text(_player, TradeMessage.SKINS_NONE))));
        }
        if (_page > 0)
        {
            _menu.set(PREVIOUS_SLOT, openButton(_player, Material.ARROW, TradeMessage.SKINS_PREVIOUS,
                    MenuModel.PREVIOUS_PAGE, _view, _page - 1));
        }
        if ((_page + 1) * PAGE_SIZE < skins.size())
        {
            _menu.set(FOLLOWING_SLOT, openButton(_player, Material.ARROW, TradeMessage.SKINS_FOLLOWING,
                    MenuModel.NEXT_PAGE, _view, _page + 1));
        }
        long count = _view == View.SALE ? _rotation.countOnSale() : _rotation.countNext();
        _menu.set(COUNT_SLOT, MenuButton.decoration(MenuIcon.of(Material.BOOK,
                text(_player, _view.m_count, number("count", count), number("total", skins.size()))), COUNT));
        if (_view == View.SALE)
        {
            _menu.set(OTHER_VIEW_SLOT, new MenuButton(MenuIcon.of(Material.CLOCK,
                    text(_player, TradeMessage.SKINS_NEXT_OPEN), date(_player, _rotation.startsAt())),
                    click -> open(click.player(), View.NEXT, _page), ROTATION));
        }
        else
        {
            _menu.set(OTHER_VIEW_SLOT, openButton(_player, Material.EMERALD, TradeMessage.SKINS_SALE_OPEN,
                    SALE, View.SALE, _page));
            showDate(_menu, _player, _page, _rotation);
        }
    }

    private MenuButton openButton(Player _player, Material _icon, TradeMessage _name, MenuModel _model, View _view,
            int _page)
    {
        return new MenuButton(MenuIcon.of(_icon, text(_player, _name)), click -> open(click.player(), _view, _page), _model);
    }

    private ItemStack skinIcon(Player _player, View _view, Skin _skin)
    {
        ItemStack icon = MenuIcon.of(Objects.requireNonNullElse(_skin.material(), Material.BARRIER),
                LegacyComponentSerializer.legacySection().deserialize(_skin.name()),
                text(_player, TradeMessage.SKINS_PRICE, number("price", _skin.price())),
                text(_player, _skin.isOnSale() ? TradeMessage.SKINS_SALE_YES : TradeMessage.SKINS_SALE_NO),
                text(_player, _skin.isNext() ? TradeMessage.SKINS_NEXT_YES : TradeMessage.SKINS_NEXT_NO),
                text(_player, _view.isChosen(_skin) ? _view.m_remove : _view.m_add));
        icon.editMeta(meta ->
        {
            if (_skin.model() != 0)
            {
                meta.setCustomModelData(_skin.model());
            }
            if (_skin.damage() > 0 && icon.getType().getMaxDurability() > 0 && meta instanceof Damageable damageable)
            {
                damageable.setDamage(_skin.damage());
            }
        });
        return icon;
    }

    private ItemStack stateIcon(Player _player, View _view, Skin _skin)
    {
        boolean isChosen = _view.isChosen(_skin);
        return MenuIcon.of(isChosen ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE,
                text(_player, isChosen ? _view.m_yes : _view.m_no),
                text(_player, isChosen ? _view.m_remove : _view.m_add));
    }

    private void toggle(Menu _menu, MenuClick _click, View _view, int _page, SkinRotation _rotation, Skin _skin)
    {
        boolean isChosen = _view.isChosen(_skin);
        if (_view == View.SALE)
        {
            change(_menu, _click, _view, _page, () -> m_repository.setOnSale(_skin.name(), !isChosen));
        }
        else if (isChosen && _rotation.startsAt() != null && _rotation.countNext() == 1)
        {
            m_messages.error(_click.player(), TradeMessage.SKINS_NEXT_EMPTY);
        }
        else
        {
            change(_menu, _click, _view, _page, () -> m_repository.setNext(_skin.name(), !isChosen));
        }
    }

    private void showDate(Menu _menu, Player _player, int _page, SkinRotation _rotation)
    {
        Instant date = _rotation.startsAt();
        if (date == null)
        {
            _menu.set(DATE_SLOT, new MenuButton(MenuIcon.of(Material.CLOCK, date(_player, null),
                    text(_player, TradeMessage.SKINS_DATE_CHOOSE)),
                    click -> chooseFirstDate(_menu, click, _page, _rotation), ROTATION_DATE));
            return;
        }
        _menu.set(DATE_SLOT, new MenuButton(MenuIcon.of(Material.CLOCK, date(_player, date),
                text(_player, TradeMessage.SKINS_DATE_DAY), text(_player, TradeMessage.SKINS_DATE_HOUR)),
                click -> moveDate(_menu, click, _page, date), ROTATION_DATE));
        _menu.set(CANCEL_SLOT, new MenuButton(MenuIcon.of(Material.BARRIER, text(_player, TradeMessage.SKINS_DATE_CANCEL),
                text(_player, TradeMessage.SKINS_DATE_CANCEL_ABOUT)),
                click -> change(_menu, click, View.NEXT, _page, m_repository::cancelDate), CANCEL));
    }

    private void chooseFirstDate(Menu _menu, MenuClick _click, int _page, SkinRotation _rotation)
    {
        if (_rotation.countNext() == 0)
        {
            m_messages.error(_click.player(), TradeMessage.SKINS_NEXT_EMPTY);
            return;
        }
        change(_menu, _click, View.NEXT, _page, () -> m_repository.plan(m_dates.first()));
    }

    private void moveDate(Menu _menu, MenuClick _click, int _page, Instant _date)
    {
        ChronoUnit unit = _click.type().isShiftClick() ? ChronoUnit.HOURS : ChronoUnit.DAYS;
        m_dates.move(_date, _click.type().isRightClick() ? -1 : 1, unit).ifPresentOrElse(
                moved -> change(_menu, _click, View.NEXT, _page, () -> m_repository.plan(moved)),
                () -> m_messages.error(_click.player(), TradeMessage.SKINS_DATE_PAST));
    }

    private void change(Menu _menu, MenuClick _click, View _view, int _page, Supplier<SkinRotation> _change)
    {
        Player player = _click.player();
        if (TradePermission.SKINS_MANAGE.isGivenTo(player))
        {
            m_background.run(_change, rotation -> fill(_menu, player, _view, _page, rotation),
                    () -> m_messages.error(player, TradeMessage.SKINS_UNAVAILABLE));
        }
    }

    private Component date(Player _player, Instant _date)
    {
        return _date == null ? text(_player, TradeMessage.SKINS_DATE_NONE)
                : text(_player, TradeMessage.SKINS_DATE, Placeholder.unparsed("date", DATE.format(_date.atZone(m_zone))));
    }

    private Component text(Player _player, TradeMessage _key, TagResolver... _values)
    {
        return m_messages.text(_player, _key, _values);
    }

    /**
     * What the clicks on the skins change.
     */
    private enum View
    {
        /** The skins on sale now. */
        SALE("skins_sale", TradeMessage.SKINS_SALE_TITLE, TradeMessage.SKINS_SALE_COUNT, TradeMessage.SKINS_SALE_YES,
                TradeMessage.SKINS_SALE_NO, TradeMessage.SKINS_SALE_ADD, TradeMessage.SKINS_SALE_REMOVE),
        /** The skins of the next rotation. */
        NEXT("skins_next", TradeMessage.SKINS_NEXT_TITLE, TradeMessage.SKINS_NEXT_COUNT, TradeMessage.SKINS_NEXT_YES,
                TradeMessage.SKINS_NEXT_NO, TradeMessage.SKINS_NEXT_ADD, TradeMessage.SKINS_NEXT_REMOVE);

        private final String m_drawing;
        private final TradeMessage m_title;
        private final TradeMessage m_count;
        private final TradeMessage m_yes;
        private final TradeMessage m_no;
        private final TradeMessage m_add;
        private final TradeMessage m_remove;

        View(String _drawing, TradeMessage _title, TradeMessage _count, TradeMessage _yes, TradeMessage _no,
                TradeMessage _add, TradeMessage _remove)
        {
            this.m_drawing = _drawing;
            this.m_title = _title;
            this.m_count = _count;
            this.m_yes = _yes;
            this.m_no = _no;
            this.m_add = _add;
            this.m_remove = _remove;
        }

        private boolean isChosen(Skin _skin)
        {
            return this == SALE ? _skin.isOnSale() : _skin.isNext();
        }
    }
}
