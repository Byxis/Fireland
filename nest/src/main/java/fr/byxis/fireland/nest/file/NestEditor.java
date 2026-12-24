package fr.byxis.fireland.nest.file;

import fr.byxis.fireland.nest.definition.Signals;
import io.papermc.paper.math.FinePosition;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

/**
 * Changes the file of a nest for a command, and reads it again at once. The rest of the file stays as the staff wrote it. A
 * change that leaves a mistake is kept, and the nest stays closed until the file is complete.
 */
public class NestEditor
{
    private static final String WAVES = "waves.";
    private static final double TENTHS = 10;

    private final NestFiles m_files;
    private final Nests m_nests;

    /**
     * Create the editor.
     *
     * @param _files the files
     * @param _nests the nests, which receive each change
     */
    public NestEditor(NestFiles _files, Nests _nests)
    {
        this.m_files = _files;
        this.m_nests = _nests;
    }

    /**
     * Tell if a new nest or a new wave can have this name.
     *
     * @param _name the name
     * @return false if it has something else than small letters without accents, numbers and dashes
     */
    public static boolean isValidName(String _name)
    {
        return NestFiles.isValidId(_name);
    }

    /**
     * Create the file of a closed nest. Its places and its waves are still missing.
     *
     * @param _id its valid and free identifier
     * @throws IOException if the file cannot be written
     */
    public void create(String _id) throws IOException
    {
        YamlConfiguration values = new YamlConfiguration();
        values.set("name.fr", _id);
        values.set("name.en", _id);
        values.set("icon", Material.STONE.name());
        values.set("rating", 1);
        values.set("open", false);
        values.set("rewards.tokens", 0);
        values.set("rewards.experience", 0);
        save(_id, values);
    }

    /**
     * Delete the file of a nest.
     *
     * @param _id its identifier
     * @throws IOException if the file cannot be deleted
     */
    public void remove(String _id) throws IOException
    {
        m_files.delete(_id);
        m_nests.remove(_id);
    }

    /**
     * Open or close a nest.
     *
     * @param _id     its identifier
     * @param _isOpen whether players can enter
     * @throws IOException if the file cannot be read or written
     */
    public void setOpen(String _id, boolean _isOpen) throws IOException
    {
        change(_id, values -> values.set("open", _isOpen));
    }

    /**
     * Move a place of a nest.
     *
     * @param _id    its identifier
     * @param _place the place
     * @param _at    the position. The place of a block keeps the block that contains it
     * @param _world the world of the entrance, which the other places ignore
     * @throws IOException if the file cannot be read or written
     */
    public void move(String _id, NestPlace _place, FinePosition _at, String _world) throws IOException
    {
        String position = _place.isBlock() ? NestText.format(_at.blockX(), _at.blockY(), _at.blockZ())
                : NestText.format(_at.x(), _at.y(), _at.z());
        change(_id, values ->
        {
            if (_place.difficulty() >= 0)
            {
                values.set(_place.path(), replace(values.getStringList(_place.path()), _place.difficulty(), position));
            }
            else
            {
                values.set(_place.path(), position);
            }
            if (_place == NestPlace.ENTRY)
            {
                values.set("places.entrance.world", _world);
            }
        });
    }

    /**
     * Create a wave, or replace the one that has this name.
     *
     * @param _id     the identifier of the nest
     * @param _name   the name of the wave
     * @param _values the values of the wave
     * @throws IOException if the file cannot be read or written
     */
    public void putWave(String _id, String _name, NewWave _values) throws IOException
    {
        change(_id, values ->
        {
            values.set(WAVES + _name, null);
            String wave = WAVES + _name + ".";
            values.set(wave + "monster", _values.monster());
            values.set(wave + "amount", _values.amount());
            values.set(wave + "follows-group-size", _values.followsGroupSize());
            values.set(wave + "at", NestText.format(round(_values.at().x()), round(_values.at().y()), round(_values.at().z())));
            values.set(wave + "first-delay", _values.firstDelay());
            values.set(wave + "delay", _values.delay());
            values.set(wave + "actions", Optional.ofNullable(_values.action()).map(List::of).orElse(null));
        });
    }

    /**
     * Remove a wave.
     *
     * @param _id   the identifier of the nest
     * @param _name the name of the wave
     * @return false if the file has no wave with this name
     * @throws IOException if the file cannot be read or written
     */
    public boolean removeWave(String _id, String _name) throws IOException
    {
        AtomicBoolean exists = new AtomicBoolean();
        change(_id, values ->
        {
            exists.set(values.contains(WAVES + _name));
            values.set(WAVES + _name, null);
        });
        return exists.get();
    }

    /**
     * Keep a tenth of a block, which is enough for a monster and easy to read.
     *
     * @param _axis a coordinate
     * @return the rounded coordinate
     */
    private static double round(double _axis)
    {
        return Math.rint(_axis * TENTHS) / TENTHS;
    }

    private static List<String> replace(List<String> _positions, int _index, String _position)
    {
        List<String> positions = new ArrayList<>(_positions);
        while (positions.size() < Signals.DIFFICULTIES)
        {
            positions.add("missing");
        }
        positions.set(_index, _position);
        return positions;
    }

    private void change(String _id, Consumer<YamlConfiguration> _change) throws IOException
    {
        try
        {
            YamlConfiguration values = m_files.load(_id);
            _change.accept(values);
            save(_id, values);
        }
        catch (InvalidConfigurationException e)
        {
            throw new IOException("The file of the nest " + _id + " is not valid YAML", e);
        }
    }

    private void save(String _id, YamlConfiguration _values) throws IOException
    {
        m_files.save(_id, _values);
        m_nests.put(m_files.read(_id));
    }

    /**
     * The values of a wave created by a command.
     *
     * @param monster          the name of the monster in MythicMobs
     * @param amount           how many appear
     * @param firstDelay       the seconds before the first one
     * @param delay            the seconds between two of them
     * @param followsGroupSize whether the size of the group changes the amount
     * @param at               where they appear
     * @param action           the command that runs when the last one is gone, or null
     */
    public record NewWave(String monster, int amount, double firstDelay, double delay, boolean followsGroupSize,
                          FinePosition at, @Nullable String action)
    {
    }
}
