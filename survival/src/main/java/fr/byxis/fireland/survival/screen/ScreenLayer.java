package fr.byxis.fireland.survival.screen;

import org.bukkit.inventory.EquipmentSlot;

/**
 * Where an image is drawn over the view of a player. Each layer shows one image at a time. Both are over the edge of the gas mask,
 * and under the hearts, the hotbar and the titles.
 */
public enum ScreenLayer
{
    /** The blood and the smoke of the spores. */
    BACK(EquipmentSlot.BODY),
    /** The white veil of an explosion, over the other layer. */
    FRONT(EquipmentSlot.SADDLE);

    private final EquipmentSlot m_slot;

    ScreenLayer(EquipmentSlot _slot)
    {
        this.m_slot = _slot;
    }

    /**
     * Get the slot that carries the image. The body of a player has these slots, but the game never uses them.
     *
     * @return a slot that no inventory shows
     */
    EquipmentSlot slot()
    {
        return m_slot;
    }
}
