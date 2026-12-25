package fr.byxis.fireland.hub.menu;

import fr.byxis.fireland.core.message.Language;
import java.math.RoundingMode;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * Write the title that draws the main menu. The resource pack holds the drawing as one character of a font, which covers
 * the chest, and other fonts write the numbers of the player lower than a normal title. The positions are in pixels of the
 * interface, from the left of the chest.
 */
public final class DrawnTitle
{
    /** The font of the drawings and of the spaces that move the text. */
    static final Key FONT = Key.key("fireland", "menu");
    /** The font of the level, at the height of its card. */
    static final Key LEVEL_FONT = Key.key("fireland", "menu_level");
    /** The font of the money and the tokens, at the height of their bar. */
    static final Key BAR_FONT = Key.key("fireland", "menu_bar");
    /** How far a drawing moves the text: its width without the empty columns on the right, and one pixel. */
    static final int DRAWING_ADVANCE = 214;

    private static final String FRENCH_DRAWING = "\uE000";
    private static final String ENGLISH_DRAWING = "\uE001";
    private static final char FIRST_SPACE_BACK = '\uF800';
    private static final char FIRST_SPACE_FORWARD = '\uF810';

    private static final int TITLE_X = 8;
    private static final int DRAWING_X = -28;
    private static final int LEVEL_CENTER_X = 149;
    private static final int MONEY_X = 11;
    private static final int TOKENS_X = 81;

    private static final int LEVEL_DIGIT_WIDTH = 4;
    private static final int BAR_LETTER_WIDTH = 6;
    private static final String MONEY_SYMBOL = "$";
    private static final String TOKEN_SYMBOL = "\u26C1";

    private static final TextColor MONEY_COLOR = TextColor.color(0xF2C860);
    private static final TextColor TOKENS_COLOR = TextColor.color(0x78DCE8);
    private static final TextColor LEVEL_COLOR = TextColor.color(0x20262A);
    private static final String UNKNOWN = "?";

    private DrawnTitle()
    {
    }

    /**
     * Write the title.
     *
     * @param _language the language of the drawing
     * @param _figures  the numbers of the player
     * @return the title
     */
    public static Component of(Language _language, MenuFigures _figures)
    {
        String level = String.valueOf(_figures.level());
        int levelWidth = level.length() * LEVEL_DIGIT_WIDTH;
        int levelX = LEVEL_CENTER_X + 1 - levelWidth / 2;
        String money = _figures.money().setScale(0, RoundingMode.DOWN).toPlainString() + MONEY_SYMBOL;
        String tokens = _figures.tokens().map(String::valueOf).orElse(UNKNOWN);
        return Component.textOfChildren(
                move(DRAWING_X - TITLE_X),
                Component.text(drawing(_language), NamedTextColor.WHITE).font(FONT),
                move(levelX - DRAWING_X - DRAWING_ADVANCE),
                Component.text(level, LEVEL_COLOR).font(LEVEL_FONT),
                move(MONEY_X - levelX - levelWidth),
                Component.text(money, MONEY_COLOR).font(BAR_FONT),
                move(TOKENS_X - MONEY_X - money.length() * BAR_LETTER_WIDTH),
                Component.text(tokens, TOKENS_COLOR).font(BAR_FONT),
                Component.text(TOKEN_SYMBOL, NamedTextColor.WHITE).font(BAR_FONT));
    }

    private static String drawing(Language _language)
    {
        return switch (_language)
        {
            case FRENCH -> FRENCH_DRAWING;
            case ENGLISH -> ENGLISH_DRAWING;
        };
    }

    /**
     * Move what follows. Each space of the font moves by a power of two, so any distance under 256 is a sum of them.
     *
     * @param _pixels how far, negative to go back
     * @return the spaces
     */
    private static Component move(int _pixels)
    {
        char first = _pixels < 0 ? FIRST_SPACE_BACK : FIRST_SPACE_FORWARD;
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
