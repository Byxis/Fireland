package fr.byxis.fireland.notebook.book;

import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Pages with only the letters of the game.
 */
final class PlainStyle implements BookStyle
{
    @Override
    public Component title(String _text)
    {
        return Component.text(_text).decorate(TextDecoration.BOLD);
    }

    @Override
    public List<Component> sketch(Optional<String> _sketch)
    {
        return List.of(Component.empty());
    }

    @Override
    public Component missing(Component _unknown, int _line)
    {
        return _unknown;
    }

    @Override
    public Component page(Component _text)
    {
        return _text;
    }
}
