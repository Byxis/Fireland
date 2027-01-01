package fr.byxis.fireland.trade.workshop;

import java.util.Arrays;
import java.util.Optional;

/**
 * A manual that gives its reader more places on the workbench, for good. Each one is read once, and they add up.
 */
public enum Manual
{
    /** The first manual. */
    APPRENTICE("manual_apprentice", 1),
    /** The second manual. */
    ARTISAN("manual_artisan", 2),
    /** The last manual. */
    EXPERT("manual_expert", 3);

    private final String m_item;
    private final int m_slots;

    Manual(String _item, int _slots)
    {
        this.m_item = _item;
        this.m_slots = _slots;
    }

    /**
     * Find the manual of an item.
     *
     * @param _item the identifier of the item
     * @return the manual, empty if the item is not one
     */
    public static Optional<Manual> of(String _item)
    {
        return Arrays.stream(values()).filter(manual -> manual.m_item.equals(_item)).findFirst();
    }

    /**
     * Get the item of the manual.
     *
     * @return its identifier in {@code items.yml}
     */
    public String item()
    {
        return m_item;
    }

    /**
     * Get what the manual gives.
     *
     * @return the number of places on the workbench
     */
    public int slots()
    {
        return m_slots;
    }
}
