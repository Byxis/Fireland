package fr.byxis.fireland.hub.menu;

import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuFont;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.Language;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;

/**
 * Write the title that draws the main menu, with the numbers of the player on its cards.
 */
final class MainMenuDrawing
{
    private static final String NAME = "main";
    private static final int LEVEL_CENTER_X = 149;
    private static final int LEVEL_Y = 70;
    private static final int BAR_Y = 95;
    private static final int MONEY_X = 11;
    private static final int TOKENS_X = 81;

    private static final String MONEY_SYMBOL = "$";
    private static final String UNKNOWN = "?";

    private static final TextColor MONEY_COLOR = TextColor.color(0xF2C860);
    private static final TextColor TOKENS_COLOR = TextColor.color(0x78DCE8);
    private static final TextColor LEVEL_COLOR = TextColor.color(0x20262A);

    private MainMenuDrawing()
    {
    }

    /**
     * Write the title.
     *
     * @param _language the language of the drawing
     * @param _figures  the numbers of the player
     * @return the title
     */
    static Component of(Language _language, MenuFigures _figures)
    {
        String money = _figures.money().setScale(0, RoundingMode.DOWN).toPlainString() + MONEY_SYMBOL;
        List<MenuText> texts = new ArrayList<>(List.of(
                MenuText.centered(MenuFont.DIGITS, LEVEL_CENTER_X, LEVEL_Y, String.valueOf(_figures.level()), LEVEL_COLOR),
                new MenuText(MenuFont.TEXT, MONEY_X, BAR_Y, money, MONEY_COLOR)));
        texts.addAll(new MenuText(MenuFont.TEXT, TOKENS_X, BAR_Y,
                _figures.tokens().map(String::valueOf).orElse(UNKNOWN), TOKENS_COLOR).withToken());
        return new MenuDrawing(NAME, _language, texts).behind(Component.empty());
    }
}
