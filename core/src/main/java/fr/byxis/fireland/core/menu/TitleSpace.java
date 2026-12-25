package fr.byxis.fireland.core.menu;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

/**
 * Move a part of the title of a menu to the left or to the right, with the invisible characters of the resource pack.
 */
public final class TitleSpace
{
    /** The font of the spaces. */
    public static final Key FONT = Key.key("fireland", "space");
    /** The place where the game starts to write a title, in pixels of the interface from the left of the chest. */
    public static final int TITLE_X = 8;

    private static final char FIRST_BACK = '\uF800';
    private static final char FIRST_FORWARD = '\uF810';

    private TitleSpace()
    {
    }

    /**
     * Move what follows. Each space moves by a power of two, so any distance under 256 is a sum of them.
     *
     * @param _pixels how far, negative to go back
     * @return the spaces
     */
    public static Component move(int _pixels)
    {
        char first = _pixels < 0 ? FIRST_BACK : FIRST_FORWARD;
        int distance = Math.abs(_pixels);
        StringBuilder spaces = new StringBuilder();
        for (int power = 0; power < Byte.SIZE; power++)
        {
            if ((distance >> power & 1) == 1)
            {
                spaces.append((char) (first + power));
            }
        }
        return Component.text(spaces.toString()).font(FONT);
    }
}
