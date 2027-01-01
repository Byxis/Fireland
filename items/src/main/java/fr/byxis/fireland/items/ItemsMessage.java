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
    LOOTS_UNKNOWN("items.loots.unknown"),
    /** The item was given. */
    GIVE_DONE("items.give.done"),
    /** The player is not connected. */
    GIVE_OFFLINE("items.give.offline"),
    /** No item has this identifier. */
    GIVE_UNKNOWN("items.give.unknown"),
    /** The item cannot be created. */
    GIVE_BROKEN("items.give.broken"),
    /** The inventory of the player has no room. */
    GIVE_FULL("items.give.full");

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
