package fr.byxis.fireland.notebook.book;

import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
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
    public List<Component> sketch(Optional<String> _sketch, boolean _isDone)
    {
        return List.of(Component.empty());
    }

    @Override
    public Component missing(Component _unknown, int _line)
    {
        return _unknown;
    }

    @Override
    public Component token()
    {
        return Component.text(TOKEN, NamedTextColor.GOLD);
    }

    @Override
    public Component news()
    {
        return Component.text(" (i)", NamedTextColor.DARK_RED);
    }

    @Override
    public int nestRows()
    {
        return 5;
    }

    @Override
    public Component page(Component _text)
    {
        return _text;
    }
}
