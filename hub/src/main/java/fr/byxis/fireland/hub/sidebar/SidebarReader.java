package fr.byxis.fireland.hub.sidebar;

import fr.byxis.fireland.economy.EconomyModule;
import fr.byxis.fireland.faction.bounty.Bounties;
import fr.byxis.fireland.progression.ProgressionModule;
import fr.byxis.fireland.survival.SurvivalModule;
import fr.byxis.fireland.survival.infection.Infection;
import org.bukkit.entity.Player;

/**
 * Read the values of the sidebar from the modules that own them.
 */
public class SidebarReader
{
    private final EconomyModule m_economy;
    private final ProgressionModule m_progression;
    private final SurvivalModule m_survival;
    private final Bounties m_bounties;

    /**
     * Create the reader.
     *
     * @param _economy     the money
     * @param _progression the ranks and the levels
     * @param _survival    the thirst, the infection and the stealth
     * @param _bounties    the players with a bounty
     */
    public SidebarReader(EconomyModule _economy, ProgressionModule _progression, SurvivalModule _survival,
                         Bounties _bounties)
    {
        this.m_economy = _economy;
        this.m_progression = _progression;
        this.m_survival = _survival;
        this.m_bounties = _bounties;
    }

    /**
     * Read the values of a player.
     *
     * @param _player a connected player
     * @return the values at this moment
     */
    public SidebarContent read(Player _player)
    {
        SidebarContent.Money money = new SidebarContent.Money(m_economy.wallet().balance(_player),
                m_economy.tokens().balance(_player.getUniqueId()), m_economy.bank().account(_player).money());
        SidebarContent.Body body = new SidebarContent.Body(
                m_survival.infections().find(_player.getUniqueId()).map(Infection::kind),
                m_survival.infections().immunityLeft(_player.getUniqueId()), m_survival.isThirsty(_player.getUniqueId()),
                _player.getFoodLevel());
        return new SidebarContent(money, body, m_survival.stealthOf(_player),
                m_bounties.amountOn(_player.getUniqueId()) > 0,
                m_progression.nations().rankNameOf(_player), m_progression.levels().levelOf(_player));
    }
}
