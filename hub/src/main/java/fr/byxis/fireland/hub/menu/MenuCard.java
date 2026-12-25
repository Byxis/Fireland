package fr.byxis.fireland.hub.menu;

import fr.byxis.fireland.core.menu.Menu;
import java.util.List;
import java.util.stream.IntStream;

/**
 * The slots that a card of the drawn menu covers.
 *
 * @param slot    the slot at the top left, from 0
 * @param columns the number of slots in its width
 * @param rows    the number of slots in its height
 */
public record MenuCard(int slot, int columns, int rows)
{
    /**
     * List the slots under the card.
     *
     * @return the slots, from 0
     */
    public List<Integer> slots()
    {
        return IntStream.range(0, rows * columns)
                .map(index -> slot + index / columns * Menu.ROW_SIZE + index % columns)
                .boxed()
                .toList();
    }
}
