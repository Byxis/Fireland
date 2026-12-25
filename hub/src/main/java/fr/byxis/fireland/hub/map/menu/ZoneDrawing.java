package fr.byxis.fireland.hub.map.menu;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuFont;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.hub.map.MapZone;
import fr.byxis.fireland.hub.map.ZoneState;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * Where the parts of a zone are in the drawn menus: its blueprint, its name and its state. The sketch on a blueprint is only a
 * decoration, chosen by the name.
 */
final class ZoneDrawing
{
    /** The number of zones in a page. */
    static final int PAGE_SIZE = 6;

    private static final int PER_ROW = 3;
    private static final int COLUMNS = 3;
    private static final int ROWS = 2;
    private static final int SLOT = 18;
    private static final int FIRST_X = 8;
    private static final int FIRST_Y = 36;
    private static final int CARD_CENTER = 26;
    private static final int CARD_WIDTH = 52;
    private static final int NAME_Y = 18;
    private static final int STATE_Y = 25;
    private static final int COUNT_Y = 24;
    private static final int COUNT_END = 50;
    private static final int SHEET_Y = 18;
    private static final int SHEET_STATE_Y = 61;
    private static final int SHEET_SIZE_Y = 49;
    private static final int SKETCHES = 5;
    private static final char FIRST = '\uE000';
    private static final TextColor PAPER_INK = TextColor.color(0xD6ECFF);

    private ZoneDrawing()
    {
    }

    /**
     * Get the slots of a zone in the list.
     *
     * @param _index its place in the page, from 0
     * @return the card, under the tabs
     */
    static MenuCard card(int _index)
    {
        return new MenuCard(Menu.ROW_SIZE + _index / PER_ROW * ROWS * Menu.ROW_SIZE + _index % PER_ROW * COLUMNS, COLUMNS, ROWS);
    }

    /**
     * Draw a zone in the list.
     *
     * @param _index    its place in the page, from 0
     * @param _zone     the zone
     * @param _language the language of the reader
     * @return its blueprint, its name and its state
     */
    static List<MenuText> card(int _index, MapZone _zone, Language _language)
    {
        int x = FIRST_X + _index % PER_ROW * COLUMNS * SLOT;
        int y = FIRST_Y + _index / PER_ROW * ROWS * SLOT;
        return List.of(blueprint(x, y, _zone),
                MenuText.centered(MenuFont.LETTERS, x + CARD_CENTER, y + NAME_Y, shorten(_zone.name()), NamedTextColor.WHITE),
                state(x, y + STATE_Y, _zone.state(), _language));
    }

    /**
     * Write the number of zones of a tab.
     *
     * @param _tab   the tab
     * @param _count the number
     * @return the number, at the right of its name
     */
    static MenuText count(ZoneTab _tab, int _count)
    {
        String text = String.valueOf(_count);
        int end = FIRST_X + _tab.ordinal() * COLUMNS * SLOT + COUNT_END;
        return new MenuText(MenuFont.LETTERS, end - MenuFont.LETTERS.widthOf(text), COUNT_Y, text, NamedTextColor.WHITE);
    }

    /**
     * Draw what changes on the sheet of a zone.
     *
     * @param _zone     the zone
     * @param _language the language of the reader
     * @return its blueprint, its size and its state
     */
    static List<MenuText> sheet(MapZone _zone, Language _language)
    {
        return List.of(blueprint(FIRST_X, SHEET_Y, _zone),
                MenuText.centered(MenuFont.LETTERS, FIRST_X + CARD_CENTER, SHEET_SIZE_Y,
                        _zone.area().width() + "X" + _zone.area().length(), PAPER_INK),
                state(FIRST_X, SHEET_STATE_Y, _zone.state(), _language));
    }

    private static MenuText blueprint(int _x, int _y, MapZone _zone)
    {
        char sketch = (char) (FIRST + Math.floorMod(_zone.name().hashCode(), SKETCHES));
        return new MenuText(MenuFont.BLUEPRINTS, _x, _y, String.valueOf(sketch), NamedTextColor.WHITE);
    }

    private static MenuText state(int _x, int _y, ZoneState _state, Language _language)
    {
        char drawing = (char) (FIRST + _state.ordinal() * Language.values().length + _language.ordinal());
        return new MenuText(MenuFont.STATES, _x, _y, String.valueOf(drawing), NamedTextColor.WHITE);
    }

    /**
     * Cut a name that is wider than its card. The icon under the mouse always gives it in full.
     *
     * @param _name the name of a zone
     * @return its first letters, in capitals
     */
    private static String shorten(String _name)
    {
        String text = _name.toUpperCase(Locale.ROOT);
        while (MenuFont.LETTERS.widthOf(text) > CARD_WIDTH)
        {
            text = text.substring(0, text.length() - 1);
        }
        return text;
    }
}
