package fr.byxis.fireland.survival.combat;

import org.bukkit.entity.Player;

/**
 * Describe two players who fight. The levels, the factions and the safe zones belong to modules that this one does not
 * know, so the plugin puts their answers together.
 */
@FunctionalInterface
public interface CombatPermission
{
    /**
     * Describe a fight.
     *
     * @param _attacker who hurts
     * @param _victim   who is hurt
     * @return what the rules need to know
     */
    Fight between(Player _attacker, Player _victim);
}
