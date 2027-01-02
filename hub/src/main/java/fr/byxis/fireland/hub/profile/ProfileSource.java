package fr.byxis.fireland.hub.profile;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/**
 * Where the menus read the survivors.
 */
public interface ProfileSource
{
    /**
     * Read the profile of a survivor. The answer comes later if the survivor is away.
     *
     * @param _reader who reads it
     * @param _player the survivor
     * @param _answer receives the profile on the main thread
     */
    void read(Player _reader, UUID _player, Consumer<Profile> _answer);

    /**
     * Get the survivors that a player can read: the connected ones and the members of their faction, without the player.
     *
     * @param _reader who reads them
     * @return the survivors, in the order of the list
     */
    List<Survivor> survivors(Player _reader);
}
