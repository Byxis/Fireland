package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.permission.PermissionNode;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;

/**
 * A look of the bunkers, which is a set of schematics.
 *
 * @param id    its name in the files and in the permission
 * @param icon  the item that shows it in the menu
 * @param names its name in each language
 */
public record BunkerSkin(String id, Material icon, Map<Language, String> names) implements PermissionNode
{
    /** The look of every new bunker. */
    public static final String DEFAULT = "default";

    /**
     * Copy the names.
     */
    public BunkerSkin
    {
        names = Map.copyOf(names);
    }

    /**
     * Get the name in a language.
     *
     * @param _language the language of the reader
     * @return the name
     */
    public String nameIn(Language _language)
    {
        return names.get(_language);
    }

    /**
     * Tell whether a player owns this look. Everybody owns the default one.
     *
     * @param _player the player
     * @return true if the player can choose it
     */
    public boolean isOwnedBy(Player _player)
    {
        return DEFAULT.equals(id) || _player.hasPermission(path());
    }

    @Override
    public String path()
    {
        return "fireland.bunker.skin." + id;
    }

    @Override
    public PermissionDefault defaultValue()
    {
        return PermissionDefault.OP;
    }

    @Override
    public String description()
    {
        return "Use the skin " + id + " for the bunker";
    }
}
