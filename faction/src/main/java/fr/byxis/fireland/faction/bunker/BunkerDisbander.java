package fr.byxis.fireland.faction.bunker;

/**
 * Removes the bunker of a faction that ends, with its items, so its place is free.
 */
public class BunkerDisbander
{
    private final Bunkers m_bunkers;
    private final BunkerSites m_sites;
    private final BunkerChests m_chests;
    private final Visits m_visits;

    /**
     * Create the service.
     *
     * @param _bunkers the bunkers
     * @param _sites   the blocks of the bunkers
     * @param _chests  the chests
     * @param _visits  who is inside
     */
    public BunkerDisbander(Bunkers _bunkers, BunkerSites _sites, BunkerChests _chests, Visits _visits)
    {
        this.m_bunkers = _bunkers;
        this.m_sites = _sites;
        this.m_chests = _chests;
        this.m_visits = _visits;
    }

    /**
     * Take everyone out, then remove the bunker.
     *
     * @param _faction the number of the faction
     */
    public void disband(int _faction)
    {
        m_bunkers.find(_faction).ifPresent(bunker ->
        {
            m_visits.expelAll(_faction);
            m_chests.remove(_faction);
            m_sites.erase(bunker);
            m_bunkers.remove(_faction);
        });
    }
}
