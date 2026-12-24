package fr.byxis.fireland.hub.moderation.sheet;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.UUID;
import net.kyori.adventure.nbt.BinaryTagIO;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.DoubleBinaryTag;
import net.kyori.adventure.nbt.FloatBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;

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
