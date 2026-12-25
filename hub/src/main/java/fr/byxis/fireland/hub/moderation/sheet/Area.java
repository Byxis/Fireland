package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The kind of place where a player is.
 */
public enum Area implements MessageKey
{
    /** In a safe zone. */
    SAFE_ZONE("staff.area.safe-zone"),
    /** In a nest, with a group. */
    NEST("staff.area.nest"),
    /** In the bunker of a faction. */
    BUNKER("staff.area.bunker"),
    /** Anywhere else. */
    OUTSIDE("staff.area.outside");

    private final String m_path;

    Area(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
