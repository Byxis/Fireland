package fr.byxis.fireland.core.menu;

import java.util.List;
import java.util.stream.IntStream;

/**
 * The slots that a card of a drawn menu covers.
 *
 * @param slot      the slot at the top left, from 0
 * @param columns   the number of slots in its width
 * @param rows      the number of slots in its height
 * @param modelSlot the slot that shows the button. The others stay invisible
 * @param hasItem   true to show the icon of a button without a model, such as a head. If false, it stays invisible
 */
public record MenuCard(int slot, int columns, int rows, int modelSlot, boolean hasItem)
{
    /**
     * Create a card that shows only the model of its button.
     *
     * @param _slot      the slot at the top left, from 0
     * @param _columns   the number of slots in its width
     * @param _rows      the number of slots in its height
     * @param _modelSlot the slot that shows the model
     */
    public MenuCard(int _slot, int _columns, int _rows, int _modelSlot)
    {
        this(_slot, _columns, _rows, _modelSlot, false);
    }

    /**
     * Create a card that shows the model of its button at the top right.
     *
     * @param _slot    the slot at the top left, from 0
     * @param _columns the number of slots in its width
     * @param _rows    the number of slots in its height
     */
    public MenuCard(int _slot, int _columns, int _rows)
    {
        this(_slot, _columns, _rows, _slot + _columns - 1);
    }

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
