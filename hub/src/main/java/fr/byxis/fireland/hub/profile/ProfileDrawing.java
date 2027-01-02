package fr.byxis.fireland.hub.profile;

import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuFont;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.Language;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import net.kyori.adventure.text.format.TextColor;

/**
 * Write the title that draws a profile, with the card of the survivor and the value of each tile.
 */
final class ProfileDrawing
{
    private static final int CARD_CENTER_X = 34;
    private static final int LEFT_TILE_CENTER_X = 88;
    private static final int RIGHT_TILE_CENTER_X = 142;
    private static final int RANK_Y = 57;
    private static final int DATE_Y = 66;
    private static final int TOP_VALUE_Y = 44;
    private static final int BOTTOM_VALUE_Y = 80;
    private static final int LONGEST_VALUE = 8;
    private static final String CUT = "..";
    private static final Pattern ACCENTS = Pattern.compile("\\p{M}");
    private static final Pattern NOT_DRAWN = Pattern.compile("[^ -~]");

    private static final TextColor CARD_COLOR = TextColor.color(0x3B2A1C);
    private static final TextColor DATE_COLOR = TextColor.color(0x6E5230);
    private static final TextColor BOUNTY_COLOR = TextColor.color(0x8C1C14);
    private static final TextColor VALUE_COLOR = TextColor.color(0xF3EAD2);

    private ProfileDrawing()
    {
    }

    /**
     * Write the title.
     *
     * @param _view     the picture of the resource pack
     * @param _language the language of the reader
     * @param _texts    what is written on it
     * @return the background of the menu
     */
    static MenuDrawing of(String _view, Language _language, Texts _texts)
    {
        List<MenuText> lines = new ArrayList<>();
        lines.add(centered(CARD_CENTER_X, RANK_Y, _texts.rank(), CARD_COLOR));
        lines.add(centered(CARD_CENTER_X, DATE_Y, _texts.date(), DATE_COLOR));
        lines.add(centered(CARD_CENTER_X, BOTTOM_VALUE_Y, _texts.bounty(), BOUNTY_COLOR));
        lines.add(centered(LEFT_TILE_CENTER_X, TOP_VALUE_Y, _texts.level(), VALUE_COLOR));
        lines.add(centered(RIGHT_TILE_CENTER_X, TOP_VALUE_Y, shortened(_texts.nation()), VALUE_COLOR));
        lines.add(centered(LEFT_TILE_CENTER_X, BOTTOM_VALUE_Y, shortened(_texts.faction()), VALUE_COLOR));
        _texts.survivors().ifPresent(count ->
                lines.add(centered(RIGHT_TILE_CENTER_X, BOTTOM_VALUE_Y, count, VALUE_COLOR)));
        return new MenuDrawing(_view, _language, lines);
    }

    private static String readable(String _value)
    {
        return NOT_DRAWN.matcher(ACCENTS.matcher(Normalizer.normalize(_value, Normalizer.Form.NFD)).replaceAll(""))
                .replaceAll("?");
    }

    private static String shortened(String _value)
    {
        return _value.length() <= LONGEST_VALUE ? _value : _value.substring(0, LONGEST_VALUE - CUT.length()) + CUT;
    }

    private static MenuText centered(int _x, int _y, String _text, TextColor _color)
    {
        return MenuText.centered(MenuFont.TEXT, _x, _y, readable(_text), _color);
    }

    /**
     * What is written on a profile.
     *
     * @param rank      the paid rank or the level, on the card
     * @param date      when the survivor came
     * @param bounty    the money offered for them
     * @param level     their level
     * @param nation    their nation
     * @param faction   their faction
     * @param survivors the number of survivors to read, only on the own profile
     */
    record Texts(String rank, String date, String bounty, String level, String nation, String faction,
                 Optional<String> survivors)
    {
    }
}
