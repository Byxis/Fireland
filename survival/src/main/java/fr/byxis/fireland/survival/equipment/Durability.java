package fr.byxis.fireland.survival.equipment;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * What remains of an item that wears out, in percent. It is stored in the hidden data of the item, and shown on the second
 * line of its description.
 */
public final class Durability
{
    /** The durability of a new item. */
    public static final double FULL = 100;

    private static final NamespacedKey KEY = new NamespacedKey("fireland", "remaining");
    private static final String LINE = "item.fireland.durability";
    private static final String LINE_IN_FRENCH = "Durabilité : %s";
    private static final int LINE_NUMBER = 1;

    private Durability()
    {
    }

    /**
     * Get what remains of an item.
     *
     * @param _item the item
     * @return the durability, from 0 to 100, which is the one of an item that never wore out
     */
    public static double of(ItemStack _item)
    {
        return _item.getPersistentDataContainer().getOrDefault(KEY, PersistentDataType.DOUBLE, FULL);
    }

    /**
     * Change what remains of an item.
     *
     * @param _item       the item
     * @param _durability the durability, kept between 0 and 100
     */
    public static void set(ItemStack _item, double _durability)
    {
        double kept = Math.clamp(_durability, 0, FULL);
        _item.editMeta(meta ->
        {
            meta.getPersistentDataContainer().set(KEY, PersistentDataType.DOUBLE, kept);
            List<Component> lines = new ArrayList<>(meta.hasLore() ? meta.lore() : List.of());
            while (lines.size() <= LINE_NUMBER)
            {
                lines.add(Component.empty());
            }
            lines.set(LINE_NUMBER, Component.translatable(LINE, LINE_IN_FRENCH, Component.text(
                    String.format(Locale.ROOT, "%.1f%%", kept), NamedTextColor.GRAY))
                    .color(NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false));
            meta.lore(lines);
        });
    }

    /**
     * Wear an item out.
     *
     * @param _item the item
     * @param _loss what it loses, in percent
     * @return true if nothing remains
     */
    public static boolean lower(ItemStack _item, double _loss)
    {
        set(_item, of(_item) - _loss);
        return of(_item) <= 0;
    }
}
