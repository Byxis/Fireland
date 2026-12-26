package fr.byxis.fireland.core.menu;

import fr.byxis.fireland.core.message.CoreMessage;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import java.util.List;
import java.util.function.BiConsumer;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Cut a long list into pages, and give each page of a menu the arrows to the ones around it. The first page is 0.
 */
public class MenuPages
{
    private static final int PREVIOUS_COLUMN = 3;
    private static final int NEXT_COLUMN = 5;

    private final Messages m_messages;
    private final int m_size;
    private final int m_previousColumn;
    private final int m_nextColumn;

    /**
     * Create pages with the arrows on both sides of the middle of the last row.
     *
     * @param _messages the texts
     * @param _size     how many elements a page shows
     */
    public MenuPages(Messages _messages, int _size)
    {
        this(_messages, _size, PREVIOUS_COLUMN, NEXT_COLUMN);
    }

    /**
     * Create pages with the arrows elsewhere in the last row.
     *
     * @param _messages       the texts
     * @param _size           how many elements a page shows
     * @param _previousColumn the column of the arrow to the page before, from 0
     * @param _nextColumn     the column of the arrow to the page after, from 0
     */
    public MenuPages(Messages _messages, int _size, int _previousColumn, int _nextColumn)
    {
        this.m_messages = _messages;
        this.m_size = _size;
        this.m_previousColumn = _previousColumn;
        this.m_nextColumn = _nextColumn;
    }

    /**
     * Get what a page shows.
     *
     * @param _all  the whole list
     * @param _page the number of the page
     * @param <T>   what the list contains
     * @return the elements of this page, empty after the last one
     */
    public <T> List<T> shown(List<? extends T> _all, int _page)
    {
        return _all.stream().skip((long) _page * m_size).limit(m_size).<T>map(element -> element).toList();
    }

    /**
     * Tell if there is something after a page.
     *
     * @param _total the size of the whole list
     * @param _page  the number of the page
     * @return whether another page follows
     */
    public boolean hasNext(int _total, int _page)
    {
        return _total > (_page + 1) * m_size;
    }

    /**
     * Add the arrows to the pages that exist. Fill the last row first, because the arrows take the place of its border.
     *
     * @param _menu    the menu
     * @param _player  who reads it, which gives the language
     * @param _page    the number of the page
     * @param _hasNext whether another page follows
     * @param _open    opens a page, by its number, for the player who clicks
     */
    public void addArrows(Menu _menu, Player _player, int _page, boolean _hasNext, BiConsumer<Player, Integer> _open)
    {
        int lastRow = _menu.size() - Menu.ROW_SIZE;
        if (_page > 0)
        {
            _menu.set(lastRow + m_previousColumn,
                    arrow(_player, CoreMessage.MENU_PREVIOUS, MenuModel.PREVIOUS_PAGE, _page - 1, _open));
        }
        if (_hasNext)
        {
            _menu.set(lastRow + m_nextColumn,
                    arrow(_player, CoreMessage.MENU_NEXT, MenuModel.NEXT_PAGE, _page + 1, _open));
        }
    }

    private MenuButton arrow(Player _player, MessageKey _name, MenuModel _model, int _page,
            BiConsumer<Player, Integer> _open)
    {
        return new MenuButton(MenuIcon.of(Material.ARROW, m_messages.text(_player, _name)),
                click -> _open.accept(click.player(), _page), _model);
    }
}
