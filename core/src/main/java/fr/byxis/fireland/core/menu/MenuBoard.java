package fr.byxis.fireland.core.menu;

import net.kyori.adventure.text.format.NamedTextColor;

/**
 * A board of three slots with a lamp, behind an item and its details. A drawn menu shows three of them in each row.
 */
public enum MenuBoard
{
    /** A green lamp, for a place that is open or already belongs to the player. */
    OPEN('\uE000'),
    /** A red lamp and hazard stripes, for what the player cannot use. */
    CLOSED('\uE001'),
    /** An orange lamp, for a place in use, or for something the player can take. */
    OCCUPIED('\uE002'),
    /** A red lamp, for a place that belongs to somebody else. */
    HOSTILE('\uE003');

    /** The number of slots in the width of a board. */
    public static final int COLUMNS = 3;

    private static final int PER_ROW = Menu.ROW_SIZE / COLUMNS;
    private static final int FIRST_X = 8;
    private static final int FIRST_Y = 18;
    private static final int WIDTH = 54;
    private static final int HEIGHT = 18;
    private static final int DETAILS_X = 19;

    private final char m_character;

    MenuBoard(char _character)
    {
        this.m_character = _character;
    }

    /**
     * Draw the board.
     *
     * @param _index its place, from 0, row after row
     * @return the drawing
     */
    public MenuText at(int _index)
    {
        return new MenuText(MenuFont.BOARDS, FIRST_X + _index % PER_ROW * WIDTH, top(_index), String.valueOf(m_character),
                NamedTextColor.WHITE);
    }

    /**
     * Get the slots of a board, with the item in the first one.
     *
     * @param _index its place, from 0, row after row
     * @return the card to place the button
     */
    public static MenuCard card(int _index)
    {
        return new MenuCard(_index * COLUMNS, COLUMNS, 1, _index * COLUMNS, true);
    }

    /**
     * Get the left of the details, just after the item.
     *
     * @param _index the place of the board, from 0, row after row
     * @return the position, in pixels of the interface
     */
    public static int detailsX(int _index)
    {
        return FIRST_X + _index % PER_ROW * WIDTH + DETAILS_X;
    }

    /**
     * Get the top of a board.
     *
     * @param _index the place of the board, from 0, row after row
     * @return the position, in pixels of the interface
     */
    public static int top(int _index)
    {
        return FIRST_Y + _index / PER_ROW * HEIGHT;
    }
}
