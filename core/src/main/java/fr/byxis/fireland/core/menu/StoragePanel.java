package fr.byxis.fireland.core.menu;

import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

/**
 * The metal case around the items of a {@link MenuStorage}. The resource pack holds one drawing for each number of rows.
 *
 * @param rows the number of rows, from 1 to 6
 */
record StoragePanel(int rows) implements MenuBackground
{
    private static final Key FONT = Key.key("fireland", "storage_panel");
    private static final char BEFORE_FIRST = '\uE000';

    @Override
    public Component behind(Component _title)
    {
        return DrawnTitle.of(FONT, (char) (BEFORE_FIRST + rows), List.of(), _title);
    }
}
