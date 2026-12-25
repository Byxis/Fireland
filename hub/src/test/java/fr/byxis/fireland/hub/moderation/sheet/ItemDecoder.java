package fr.byxis.fireland.hub.moderation.sheet;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;
import net.kyori.adventure.nbt.BinaryTagIO;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Reads the material of an item like the server does, for the tests. This class contains no test.
 */
final class ItemDecoder
{
    private ItemDecoder()
    {
    }

    /**
     * Read an item.
     *
     * @param _bytes the item in the format of the game
     * @return one item of this material
     */
    static ItemStack decode(byte[] _bytes)
    {
        try
        {
            CompoundBinaryTag item = BinaryTagIO.reader().read(new ByteArrayInputStream(_bytes),
                    BinaryTagIO.Compression.GZIP);
            if (item.getInt("DataVersion") == 0 || item.keySet().contains("Slot"))
            {
                throw new IllegalArgumentException("The server refuses " + item);
            }
            return ItemStack.of(Objects.requireNonNull(Material.matchMaterial(item.getString("id"))));
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }
}
