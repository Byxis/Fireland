package fr.byxis.player.workshop;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the workshop.
 */
public enum WorkshopMessage implements MessageKey
{
    /** What a click on a waiting item costs and gives. */
    SPEED_UP("workshop.speed-up"),
    /** The item will be ready sooner. */
    SPED_UP("workshop.sped-up"),
    /** The rank makes the crafts faster. */
    FASTER("workshop.faster"),
    /** The item is ready after the payment. */
    READY("workshop.ready");

    private final String m_path;

    WorkshopMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
