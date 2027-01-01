package fr.byxis.fireland.world;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the world module.
 */
public enum WorldPermission implements PermissionNode
{
    /** Write the notes placed on the map. */
    NOTE_EDIT("fireland.note.edit", PermissionDefault.OP, "Write the notes of the map, with /fnote or by placing one"),
    /** Turn the ambient sounds on or off. */
    AMBIENT_SOUNDS("fireland.ambience.sound", PermissionDefault.TRUE, "Turn the ambient sounds on or off with /ambientsound"),
    /** Send a player to a safe zone. */
    SAFE_ZONE_SEND("fireland.safezone.send", PermissionDefault.OP, "Send a player to a safe zone with /safezone send"),
    /** Open the heliport without going there. */
    HELIPORT_OPEN("fireland.heliport.open", PermissionDefault.OP, "Open the heliport anywhere, or for a player, with /heliport"),
    /** Add and find the buried stashes. */
    STASH_MANAGE("fireland.stash.manage", PermissionDefault.OP, "Add a buried stash or find the nearest one, with /stash"),
    /** Manage the places of the supply drop and make one appear. */
    ENVOY_MANAGE("fireland.envoy.manage", PermissionDefault.OP, "Manage the supply drop, with /envoy");

    private final String m_path;
    private final PermissionDefault m_default;
    private final String m_description;

    WorldPermission(String _path, PermissionDefault _default, String _description)
    {
        this.m_path = _path;
        this.m_default = _default;
        this.m_description = _description;
    }

    @Override
    public String path()
    {
        return m_path;
    }

    @Override
    public PermissionDefault defaultValue()
    {
        return m_default;
    }

    @Override
    public String description()
    {
        return m_description;
    }
}
