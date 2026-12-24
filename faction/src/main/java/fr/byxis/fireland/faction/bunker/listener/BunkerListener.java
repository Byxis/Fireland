package fr.byxis.fireland.faction.bunker.listener;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.bunker.BunkerDisbander;
import fr.byxis.fireland.faction.bunker.BunkerMessage;
import fr.byxis.fireland.faction.bunker.BunkerSaver;
import fr.byxis.fireland.faction.bunker.Visits;
import fr.byxis.fireland.faction.bunker.event.BunkerUpgradedEvent;
import fr.byxis.fireland.faction.event.FactionDisbandedEvent;
import fr.byxis.fireland.faction.event.MemberLeftEvent;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Follow the players and the factions, so nobody stays in a bunker without a reason, and save the bunkers with the world.
 */
public class BunkerListener implements Listener
{
    private final Visits m_visits;
    private final BunkerDisbander m_disbander;
    private final BunkerSaver m_saver;
    private final FactionTexts m_texts;

    /**
     * Create the listener.
     *
     * @param _visits    who is inside
     * @param _disbander removes the bunker of a faction that ends
     * @param _saver     saves the bunkers
     * @param _texts     the texts
     */
    public BunkerListener(Visits _visits, BunkerDisbander _disbander, BunkerSaver _saver, FactionTexts _texts)
    {
        this.m_visits = _visits;
        this.m_disbander = _disbander;
        this.m_saver = _saver;
        this.m_texts = _texts;
    }

    /**
     * Save every bunker at the same moment as the inventories and the treasuries.
     *
     * @param _event the save of the players
     */
    @EventHandler
    public void onSave(PlayerDataSaveEvent _event)
    {
        m_saver.saveAll();
    }

    /**
     * Take a player who disconnected inside out of the bunker.
     *
     * @param _event the connection
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        m_visits.reconnect(_event.getPlayer());
    }

    /**
     * End the visit of a player who disconnects.
     *
     * @param _event the departure
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent _event)
    {
        m_visits.disconnect(_event.getPlayer());
    }

    /**
     * End the visit of a player who left the world by another way.
     *
     * @param _event the change of world
     */
    @EventHandler
    public void onWorld(PlayerChangedWorldEvent _event)
    {
        m_visits.checkWorld(_event.getPlayer());
    }

    /**
     * Take out a member who left the faction.
     *
     * @param _event the departure
     */
    @EventHandler
    public void onMemberLeft(MemberLeftEvent _event)
    {
        Optional.ofNullable(Bukkit.getPlayer(_event.getPlayerId()))
                .filter(player -> m_visits.visitOf(player)
                        .filter(visit -> visit.faction() == _event.getFaction().id()).isPresent())
                .ifPresent(m_visits::leave);
    }

    /**
     * Remove the bunker of a faction that ends.
     *
     * @param _event the end
     */
    @EventHandler
    public void onDisband(FactionDisbandedEvent _event)
    {
        m_disbander.disband(_event.getFaction().id());
    }

    /**
     * Tell the members the new level of their bunker.
     *
     * @param _event the upgrade
     */
    @EventHandler
    public void onUpgrade(BunkerUpgradedEvent _event)
    {
        m_texts.tellMembers(_event.getFaction(), BunkerMessage.UPGRADED, number("level", _event.getLevel()));
    }
}
