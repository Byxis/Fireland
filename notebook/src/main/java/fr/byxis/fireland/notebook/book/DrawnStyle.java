package fr.byxis.fireland.notebook.book;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Pages written by hand and drawn with a pencil. Each drawing is a letter of the fonts of the resource pack: {@code notebook.json} for the
 * handwriting and the strokes, and one file of the folder {@code notebook} for each sketch.
 */
final class DrawnStyle implements BookStyle
{
    private static final Key HANDWRITING = Key.key("fireland", "notebook");
    private static final TextColor INK = TextColor.color(0x362F27);
    private static final String SKETCH = "\uE000";
    /** The lines that a sketch covers under its own one. */
    private static final int LINES_UNDER_SKETCH = 7;
    /** This letter and the next ones move the pen to the left, by one pixel more each. */
    private static final char BACK = '\uE100';
    /** A stroke starts a little after the title. */
    private static final char STROKE_START = '\uE205';
    private static final int STROKE_MARGIN = 5;
    private static final char SHORT_STROKE = '\uE300';
    private static final int SHORT_STROKE_WIDTH = 62;
    private static final char LONG_STROKE = '\uE301';
    private static final int LONG_STROKE_WIDTH = 108;
    private static final int SHORT_TITLE = 12;
    /** This letter goes back over the photo, then draws the tick on it. */
    private static final String TICK = "\uE165\uE304";
    private static final String NEWS = "\uE306";
    private static final List<String> SCRIBBLES = List.of("\uE302", "\uE303");

    @Override
    public Component title(String _text)
    {
        boolean isShort = _text.length() <= SHORT_TITLE;
        char stroke = isShort ? SHORT_STROKE : LONG_STROKE;
        int width = isShort ? SHORT_STROKE_WIDTH : LONG_STROKE_WIDTH;
        char backToStart = (char) (BACK + STROKE_MARGIN + width + 1);
        return Component.text().append(Component.text("" + STROKE_START + stroke + backToStart, NamedTextColor.WHITE),
                Component.text(_text.toUpperCase(Locale.ROOT)).decorate(TextDecoration.BOLD)).build();
    }

    @Override
    public List<Component> sketch(Optional<String> _sketch, boolean _isDone)
    {
        List<Component> lines = new ArrayList<>();
        lines.add(_sketch.<Component>map(name -> Component.textOfChildren(
                Component.text(SKETCH, NamedTextColor.WHITE).font(Key.key("fireland", "notebook/" + name)),
                Component.text(_isDone ? TICK : "", NamedTextColor.WHITE))).orElse(Component.empty()));
        lines.addAll(Collections.nCopies(_sketch.isPresent() ? LINES_UNDER_SKETCH : 0, Component.empty()));
        return lines;
    }

    @Override
    public Component missing(Component _unknown, int _line)
    {
        return Component.text(SCRIBBLES.get(_line % SCRIBBLES.size()), NamedTextColor.WHITE);
    }

    @Override
    public Component token()
    {
        return Component.text(TOKEN, NamedTextColor.WHITE).font(Style.DEFAULT_FONT);
    }

    @Override
    public Component news()
    {
        return Component.textOfChildren(Component.text(" "), Component.text(NEWS, NamedTextColor.WHITE));
    }

    @Override
    public int nestRows()
    {
        return 7;
    }

    @Override
    public Component page(Component _text)
    {
        return Component.text().font(HANDWRITING).color(INK).append(_text).build();
    }
}
