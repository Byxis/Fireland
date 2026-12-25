package fr.byxis.fireland.core.menu;

import fr.byxis.fireland.core.message.Language;
import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

/**
 * A panel drawn for one menu, with its cards and their names. The resource pack holds one drawing for each language.
 *
 * @param name     the name of its font in the resource pack
 * @param language the language of the names
 * @param texts    the numbers written on it
 */
public record MenuDrawing(String name, Language language, List<MenuText> texts) implements MenuBackground
{
    private static final char FRENCH = '\uE000';
    private static final char ENGLISH = '\uE001';

    /**
     * Create the drawing.
     */
    public MenuDrawing
    {
        texts = List.copyOf(texts);
    }

    @Override
    public Component behind(Component _title)
    {
        char drawing = switch (language)
        {
            case FRENCH -> FRENCH;
            case ENGLISH -> ENGLISH;
        };
        return DrawnTitle.of(Key.key("fireland", "menu/" + name), drawing, texts, _title);
    }
}
