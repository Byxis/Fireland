package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.hub.moderation.GameModules;
import fr.byxis.fireland.survival.SurvivalModule;
import fr.byxis.fireland.survival.infection.Infection;
import fr.byxis.fireland.survival.thirst.Thirst;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * Reads the state of a player from the modules that own it.
 */
public class PlayerReader
{
    private final GameModules m_modules;

    /**
     * Create the reader.
     *
     * @param _modules the modules
     */
    public PlayerReader(GameModules _modules)
    {
        this.m_modules = _modules;
    }

    /**
     * Read the state of a player.
     *
     * @param _player a connected player
     * @return the state at this moment
     */
    public PlayerState read(Player _player)
    {
        UUID uuid = _player.getUniqueId();
        SurvivalModule survival = m_modules.survival();
        PlayerState.Body body = new PlayerState.Body(_player.getHealth(), _player.getFoodLevel(),
                survival.thirstOf(uuid).orElse(Thirst.FULL).level(),
                survival.infections().find(uuid).map(Infection::kind), survival.injuries().isLegBroken(uuid),
                survival.stealthOf(_player).score());
        PlayerState.Fight fight = new PlayerState.Fight(survival.remainingCombat(uuid),
                survival.attackerOf(uuid).map(m_modules.factions().texts()::nameOf));
        PlayerState.Fortune fortune = new PlayerState.Fortune(m_modules.economy().wallet().balance(_player),
                m_modules.economy().tokens().balance(uuid), m_modules.progression().levels().levelOf(_player),
                m_modules.bounties().bounties().amountOn(uuid));
        return new PlayerState(body, fight, fortune, m_modules.factions().factions().factionOf(uuid), areaOf(_player));
    }

    /**
     * Tell if a player is in combat, without reading the rest.
     *
     * @param _player a connected player
     * @return whether the combat goes on
     */
    public boolean isFighting(Player _player)
    {
        return m_modules.survival().isInCombat(_player.getUniqueId());
    }

    private Area areaOf(Player _player)
    {
        if (m_modules.nests().isInNest(_player))
        {
            return Area.NEST;
        }
        if (m_modules.bunkers().exitOf(_player).isPresent())
        {
            return Area.BUNKER;
        }
        return m_modules.world().isInSafeZone(_player) ? Area.SAFE_ZONE : Area.OUTSIDE;
    }
}
