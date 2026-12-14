package fr.byxis.fireland.items;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the items module.
 */
public enum ItemsMessage implements MessageKey
{
    /** How many items of PhatLoots were converted. */
    LOOTS_CONVERTED("items.loots.converted"),
    /** The names that must be converted by hand. */
    LOOTS_UNKNOWN("items.loots.unknown");

    private final String m_path;

    ItemsMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
