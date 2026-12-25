package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.core.session.HeldItems;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.nbt.BinaryTagIO;
import net.kyori.adventure.nbt.ByteArrayBinaryTag;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.DoubleBinaryTag;
import net.kyori.adventure.nbt.FloatBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import org.bukkit.inventory.ItemStack;

/**
 * Writes the file of a player in the format of the game, for the tests. This class contains no test.
 */
final class PlayerFile
{
    private PlayerFile()
    {
    }

    /**
     * Write a player with a diamond in the first slot, an unknown item in the second one and a helmet.
     *
     * @param _folder the files of the players
     * @param _player the player
     */
    static void write(Path _folder, UUID _player)
    {
        write(_folder, _player, CompoundBinaryTag.empty());
    }

    /**
     * Write the same player, who left with an item on the cursor.
     *
     * @param _folder the files of the players
     * @param _player the player
     * @param _held   the item
     */
    static void writeHolding(Path _folder, UUID _player, ItemStack _held)
    {
        write(_folder, _player, CompoundBinaryTag.builder().put(HeldItems.KEY.asString(),
                ByteArrayBinaryTag.byteArrayBinaryTag(ItemStack.serializeItemsAsBytes(List.of(_held)))).build());
    }

    /**
     * Write the same player, who left in the build mode.
     *
     * @param _folder the files of the players
     * @param _player the player
     */
    static void writeBuilder(Path _folder, UUID _player)
    {
        write(_folder, _player, CompoundBinaryTag.builder().put("fireland:build-mode", CompoundBinaryTag.empty()).build());
    }

    private static void write(Path _folder, UUID _player, CompoundBinaryTag _data)
    {
        CompoundBinaryTag player = CompoundBinaryTag.builder()
                .putInt("DataVersion", 4556)
                .putFloat("Health", 12.5f)
                .putString("Dimension", "minecraft:overworld")
                .put("Pos", ListBinaryTag.builder().add(DoubleBinaryTag.doubleBinaryTag(1)).add(
                        DoubleBinaryTag.doubleBinaryTag(64)).add(DoubleBinaryTag.doubleBinaryTag(-3)).build())
                .put("Rotation", ListBinaryTag.builder().add(FloatBinaryTag.floatBinaryTag(90)).add(
                        FloatBinaryTag.floatBinaryTag(45)).build())
                .put("Inventory", ListBinaryTag.builder().add(item("diamond").putByte("Slot", (byte) 0)).add(
                        item("unknown").putByte("Slot", (byte) 1)).build())
                .put("equipment", CompoundBinaryTag.builder().put("head", item("iron_helmet")).build())
                .put("BukkitValues", _data)
                .build();
        try
        {
            BinaryTagIO.writer().write(player, _folder.resolve(_player + ".dat"), BinaryTagIO.Compression.GZIP);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private static CompoundBinaryTag item(String _name)
    {
        return CompoundBinaryTag.builder().putString("id", "minecraft:" + _name).putInt("count", 1).build();
    }
}
