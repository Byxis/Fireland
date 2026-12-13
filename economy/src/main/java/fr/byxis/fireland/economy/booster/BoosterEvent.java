package fr.byxis.fireland.economy.booster;

import org.bukkit.event.Event;

/**
 * Something happened to the active booster.
 */
public abstract class BoosterEvent extends Event
{
    private final Booster m_booster;

    /**
     * Create the event.
     *
     * @param _booster the booster
     */
    protected BoosterEvent(Booster _booster)
    {
        this.m_booster = _booster;
    }

    /**
     * Get the booster.
     *
     * @return the booster, as it is after the change
     */
    public Booster getBooster()
    {
        return m_booster;
    }
}
