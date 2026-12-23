package fr.byxis.fireland.hub.sidebar;

import fr.byxis.fireland.economy.EconomyModule;
import fr.byxis.fireland.progression.ProgressionModule;
import fr.byxis.fireland.survival.SurvivalModule;
import org.bukkit.entity.Player;

/**
 * Read the values of the sidebar from the modules that own them.
 */
public class SidebarReader
{
    private final EconomyModule m_economy;
    private final ProgressionModule m_progression;
    private final SurvivalModule m_survival;
    private final PlayerStatus m_status;

    /**
     * Create the reader.
     *
     * @param _economy     the money
     * @param _progression the ranks and the levels
     * @param _survival    the thirst
     * @param _status      what no module owns yet
     */
    public SidebarReader(EconomyModule _economy, ProgressionModule _progression, SurvivalModule _survival,
                         PlayerStatus _status)
    {
        this.m_economy = _economy;
        this.m_progression = _progression;
        this.m_survival = _survival;
        this.m_status = _status;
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
        SidebarContent.Body body = new SidebarContent.Body(m_status.infectionOf(_player),
                m_survival.isThirsty(_player.getUniqueId()), _player.getFoodLevel());
        return new SidebarContent(money, body, m_status.stealthOf(_player), m_status.isWanted(_player),
                m_progression.nations().rankNameOf(_player), m_progression.levels().levelOf(_player));
    }
}
