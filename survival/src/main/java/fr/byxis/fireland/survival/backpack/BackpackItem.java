package fr.byxis.fireland.survival.backpack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * What a backpack remembers in its item: its number, which gives its content, and whether something is inside.
 */
final class BackpackItem
{
    private static final NamespacedKey NUMBER = new NamespacedKey("fireland", "backpack_number");
    private static final NamespacedKey IS_FILLED = new NamespacedKey("fireland", "backpack_filled");
    private static final String CONTENT = "item.fireland.backpack.content";
    private static final String CONTENT_IN_FRENCH = "Places prises : %s / %s";

    private BackpackItem()
    {
    }

    /**
     * Get the number of a backpack.
     *
     * @param _item the item
     * @return its number, or empty if it was never opened
     */
    static Optional<UUID> number(ItemStack _item)
    {
        return Optional.ofNullable(_item.getPersistentDataContainer().get(NUMBER, PersistentDataType.STRING))
                .map(UUID::fromString);
    }

    static boolean isFilled(ItemStack _item)
    {
        return _item.getPersistentDataContainer().getOrDefault(IS_FILLED, PersistentDataType.BOOLEAN, false);
    }

    /**
     * Mark a backpack that opens. It counts as filled until it closes, so one that is lost while it is open never passes for
     * an empty one.
     *
     * @param _item   the item, which is changed
     * @param _number its number
     */
    static void open(ItemStack _item, UUID _number)
    {
        _item.editMeta(meta ->
        {
            meta.getPersistentDataContainer().set(NUMBER, PersistentDataType.STRING, _number.toString());
            meta.getPersistentDataContainer().set(IS_FILLED, PersistentDataType.BOOLEAN, true);
        });
    }

    /**
     * Show what a backpack contains when it closes.
     *
     * @param _item   the item, which is changed
     * @param _used   how many places hold an item
     * @param _places how many places it has
     */
    static void close(ItemStack _item, int _used, int _places)
    {
        _item.editMeta(meta ->
        {
            meta.getPersistentDataContainer().set(IS_FILLED, PersistentDataType.BOOLEAN, _used > 0);
            List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
            lore.removeIf(BackpackItem::isContent);
            lore.add(Component.translatable(CONTENT, CONTENT_IN_FRENCH, Component.text(_used), Component.text(_places))
                    .color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
        });
    }

    /**
     * Turn a copy into a new backpack, which is empty.
     *
     * @param _item the item, which is changed
     */
    static void forget(ItemStack _item)
    {
        _item.editMeta(meta ->
        {
            meta.getPersistentDataContainer().remove(NUMBER);
            meta.getPersistentDataContainer().remove(IS_FILLED);
            if (meta.hasLore())
            {
                meta.lore(meta.lore().stream().filter(line -> !isContent(line)).toList());
            }
        });
    }

    private static boolean isContent(Component _line)
    {
        return _line instanceof TranslatableComponent text && CONTENT.equals(text.key());
    }
}
