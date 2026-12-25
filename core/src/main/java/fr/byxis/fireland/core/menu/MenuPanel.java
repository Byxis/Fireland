package fr.byxis.fireland.core.menu;

import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

/**
 * The wooden panel that the menus share, with a frame around each slot. The resource pack holds one drawing for each number of
 * rows.
 *
 * @param rows  the number of rows, from 1 to 6
 * @param texts the numbers written on it
 */
public record MenuPanel(int rows, List<MenuText> texts) implements MenuBackground
{
    /** The font of the drawings. */
    static final Key FONT = Key.key("fireland", "menu_panel");

    private static final char BEFORE_FIRST = '\uE000';

    /**
     * Create the panel.
     */
    public MenuPanel
    {
        texts = List.copyOf(texts);
    }

    @Override
    public Component behind(Component _title)
    {
        return DrawnTitle.of(FONT, (char) (BEFORE_FIRST + rows), texts, _title);
    }
}
