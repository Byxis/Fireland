package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.session.HeldItems;
import fr.byxis.fireland.hub.building.BuildMode;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.nbt.BinaryTag;
import net.kyori.adventure.nbt.BinaryTagIO;
import net.kyori.adventure.nbt.ByteArrayBinaryTag;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

/**
 * Reads the inventory of a player who is not connected, from the file that the server writes when they leave. This class never
 * writes this file, because the server reads it again at the next connection.
 */
public class AwayInventory
{
    private static final Map<String, Integer> EQUIPMENT = Map.of("feet", 36, "legs", 37, "chest", 38, "head", 39,
            "offhand", 40);
    private static final String SLOT = "Slot";
    private static final String PLUGIN_DATA = "BukkitValues";
    private static final String BUILDING = new NamespacedKey(HeldItems.KEY.getNamespace(), BuildMode.DATA).asString();
    private static final String VERSION = "DataVersion";

    private final Path m_folder;
    private final Function<byte[], ItemStack> m_decoder;
    private final Executor m_background;
    private final Executor m_mainThread;
    private final Logger m_logger;

    /**
     * Create the reader.
     *
     * @param _folder     the files of the players
     * @param _decoder    creates an item from its bytes, and throws if it cannot
     * @param _background runs the reading off the main thread
     * @param _mainThread runs the answers on the main thread
     * @param _logger     reports a file or an item that cannot be read
     */
    public AwayInventory(Path _folder, Function<byte[], ItemStack> _decoder, Executor _background, Executor _mainThread,
                         Logger _logger)
    {
        this.m_folder = _folder;
        this.m_decoder = _decoder;
        this.m_background = _background;
        this.m_mainThread = _mainThread;
        this.m_logger = _logger;
    }

    /**
     * Read the file of a player without blocking the game.
     *
     * @param _player    the player
     * @param _answer    receives the content on the main thread
     * @param _onFailure receives the reason on the main thread, if there is no file or if it cannot be read
     */
    public void read(UUID _player, Consumer<AwayPlayer> _answer, Consumer<SheetMessage> _onFailure)
    {
        m_background.execute(() ->
        {
            Path file = m_folder.resolve(_player + ".dat");
            if (!Files.exists(file))
            {
                m_mainThread.execute(() -> _onFailure.accept(SheetMessage.NO_FILE));
                return;
            }
            Optional<AwayPlayer> content = read(file);
            m_mainThread.execute(() -> content.ifPresentOrElse(_answer,
                    () -> _onFailure.accept(SheetMessage.BROKEN_FILE)));
        });
    }

    private Optional<AwayPlayer> read(Path _file)
    {
        try
        {
            CompoundBinaryTag player = BinaryTagIO.unlimitedReader().read(_file, BinaryTagIO.Compression.GZIP);
            ItemStack[] items = new ItemStack[SheetLayout.INVENTORY_SIZE];
            Arrays.fill(items, ItemStack.empty());
            Set<Integer> unreadable = new HashSet<>();
            int version = player.getInt(VERSION);
            for (BinaryTag tag : player.getList("Inventory"))
            {
                CompoundBinaryTag item = (CompoundBinaryTag) tag;
                put(items, unreadable, item.getByte(SLOT), item.remove(SLOT), version);
            }
            CompoundBinaryTag equipment = player.getCompound("equipment");
            EQUIPMENT.forEach((part, slot) ->
            {
                if (equipment.keySet().contains(part))
                {
                    put(items, unreadable, slot, equipment.getCompound(part), version);
                }
            });
            return Optional.of(new AwayPlayer(Arrays.asList(items), Set.copyOf(unreadable), readHeld(player),
                    player.getFloat("Health"), placeOf(player), Files.getLastModifiedTime(_file).toInstant(),
                    player.getCompound(PLUGIN_DATA).keySet().contains(BUILDING)));
        }
        catch (IOException | RuntimeException e)
        {
            m_logger.log(Level.WARNING, e, () -> "The file " + _file + " cannot be read");
            return Optional.empty();
        }
    }

    private List<ItemStack> readHeld(CompoundBinaryTag _player)
    {
        if (!(_player.getCompound(PLUGIN_DATA).get(HeldItems.KEY.asString()) instanceof ByteArrayBinaryTag held))
        {
            return List.of();
        }
        try
        {
            return List.of(HeldItems.decode(held.value()));
        }
        catch (RuntimeException e)
        {
            m_logger.log(Level.WARNING, e, () -> "The items held by a player who left cannot be read: " + held);
            return List.of();
        }
    }

    private void put(ItemStack[] _items, Set<Integer> _unreadable, int _slot, CompoundBinaryTag _item, int _version)
    {
        if (_slot < 0 || _slot >= _items.length || _item.isEmpty())
        {
            return;
        }
        try
        {
            _items[_slot] = m_decoder.apply(write(_item.putInt(VERSION, _version)));
        }
        catch (RuntimeException e)
        {
            m_logger.log(Level.WARNING, e, () -> "The item of the slot " + _slot + " cannot be read: " + _item);
            _unreadable.add(_slot);
        }
    }

    private static byte[] write(CompoundBinaryTag _item)
    {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try
        {
            BinaryTagIO.writer().write(_item, bytes, BinaryTagIO.Compression.GZIP);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    private static Place placeOf(CompoundBinaryTag _player)
    {
        ListBinaryTag position = _player.getList("Pos");
        ListBinaryTag look = _player.getList("Rotation");
        return new Place(_player.getString("Dimension"), position.getDouble(0), position.getDouble(1), position.getDouble(2),
                look.getFloat(0), look.getFloat(1));
    }
}
