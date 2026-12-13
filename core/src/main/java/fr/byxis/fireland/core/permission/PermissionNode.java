package fr.byxis.fireland.core.permission;

import org.bukkit.permissions.PermissionDefault;

/**
 * A permission of the plugin. Each module lists its own permissions in an enum.
 */
public interface PermissionNode
{
    /**
     * Get the full name of the permission.
     *
     * @return the name, written {@code fireland.<domain>.<action>} in lower case
     */
    String path();

    /**
     * Tell who has the permission when nobody configured it.
     *
     * @return the default value
     */
    PermissionDefault defaultValue();

    /**
     * Explain what the permission allows, for the administrators.
     *
     * @return one short sentence
     */
    String description();
}
