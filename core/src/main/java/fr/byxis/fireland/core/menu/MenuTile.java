package fr.byxis.fireland.core.menu;

import net.kyori.adventure.text.format.NamedTextColor;

/**
 * A colored square that fills a slot of a drawn menu, behind its item.
 */
public enum MenuTile
{
    /** Orange, for what the player can take now. */
    READY('\uE000'),
    /** Green, for what is taken or active. */
    ACTIVE('\uE001'),
    /** Red, for what needs attention. */
    ALERT('\uE002');

    private static final int FIRST_X = 8;
    private static final int FIRST_Y = 18;
    private static final int SLOT_WIDTH = 18;

    private final char m_character;

    MenuTile(char _character)
    {
        this.m_character = _character;
    }

    /**
     * Draw the square.
     *
     * @param _slot the slot, from 0
     * @return the drawing
     */
    public MenuText at(int _slot)
    {
        return new MenuText(MenuFont.TILES, FIRST_X + _slot % Menu.ROW_SIZE * SLOT_WIDTH,
                FIRST_Y + _slot / Menu.ROW_SIZE * SLOT_WIDTH, String.valueOf(m_character), NamedTextColor.WHITE);
    }
}
