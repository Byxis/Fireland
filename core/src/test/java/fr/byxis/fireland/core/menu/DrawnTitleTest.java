package fr.byxis.fireland.core.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

/**
 * Follow a title as the game does, with the widths of the resource pack.
 */
class DrawnTitleTest
{
    private static final JsonObject SPACES = ResourcePack.read("font/space.json").getAsJsonArray("providers").get(0)
            .getAsJsonObject().getAsJsonObject("advances");

    /**
     * A text of the title and where the game writes it.
     */
    private record Written(String text, int position)
    {
    }

    private static List<Written> read(Component _title)
    {
        List<Written> written = new ArrayList<>();
        int position = TitleSpace.TITLE_X;
        for (Component child : _title.children())
        {
            String text = ((TextComponent) child).content();
            if (TitleSpace.FONT.equals(child.font()))
            {
                position += text.chars().map(space -> SPACES.get(Character.toString(space)).getAsInt()).sum();
                continue;
            }
            written.add(new Written(text, position));
            if (MenuPanel.FONT.equals(child.font()))
            {
                position += DrawnTitle.ADVANCE;
            }
            else if (child.font() != null)
            {
                position += (child.font().value().startsWith("menu_text") ? MenuFont.TEXT : MenuFont.DIGITS).widthOf(text);
            }
        }
        return written;
    }

    @Test
    void writesEachTextAtItsPlace()
    {
        MenuPanel panel = new MenuPanel(3, List.of(
                new MenuText(MenuFont.TEXT, 120, 43, "2500$", NamedTextColor.GOLD),
                MenuText.centered(MenuFont.DIGITS, 50, 29, "12", NamedTextColor.WHITE)));

        assertEquals(List.of(new Written("\uE003", -28), new Written("2500$", 120), new Written("12", 47),
                new Written("Shop", 10)), read(panel.behind(Component.text("Shop"))));
    }

    @Test
    void theSymbolOfTheTokensDoesNotMoveTheNextNumber()
    {
        List<MenuText> tokens = new MenuText(MenuFont.TEXT, 30, 58, "100", NamedTextColor.AQUA).withToken();
        MenuPanel panel = new MenuPanel(6, List.of(tokens.getFirst(), tokens.getLast(),
                new MenuText(MenuFont.TEXT, 80, 58, "200", NamedTextColor.AQUA)));

        assertEquals(List.of(new Written("\uE006", -28), new Written("100", 30), new Written("\u26C1", 48),
                new Written("200", 80), new Written("", 10)), read(panel.behind(Component.empty())));
    }
}
