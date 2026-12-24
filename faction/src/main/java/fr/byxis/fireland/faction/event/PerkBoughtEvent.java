package fr.byxis.fireland.faction.event;

import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.Perk;
import org.bukkit.event.HandlerList;

/**
 * The treasury of a faction bought a perk.
 */
public class PerkBoughtEvent extends FactionEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Perk m_perk;

    /**
     * Create the event.
     *
     * @param _faction the faction, which owns the perk
     * @param _perk    the perk
     */
    public PerkBoughtEvent(Faction _faction, Perk _perk)
    {
        super(_faction);
        this.m_perk = _perk;
    }

    /**
     * Get what was bought.
     *
     * @return the perk
     */
    public Perk getPerk()
    {
        return m_perk;
    }

    @Override
    public HandlerList getHandlers()
    {
        return HANDLERS;
    }

    /**
     * Get the listeners of this event. The server needs this method.
     *
     * @return the listeners
     */
    public static HandlerList getHandlerList()
    {
        return HANDLERS;
    }
}
