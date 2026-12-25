package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.economy.EconomyModule;
import fr.byxis.fireland.faction.FactionModule;
import fr.byxis.fireland.faction.bounty.BountyModule;
import fr.byxis.fireland.faction.bunker.BunkerModule;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.nest.NestModule;
import fr.byxis.fireland.progression.ProgressionModule;
import fr.byxis.fireland.survival.SurvivalModule;
import fr.byxis.fireland.world.WorldModule;

/**
 * What the staff mode uses in the rest of the game.
 *
 * @param economy     the money and the tokens
 * @param progression the levels
 * @param survival    the body, the combats and the backpacks
 * @param factions    the factions
 * @param bounties    the players with a bounty
 * @param bunkers     who is in a bunker
 * @param nests       who is in a nest
 * @param world       the safe zones and the respawn points
 * @param items       the names of the items
 * @param facts       where the trace is recorded
 */
public record GameModules(EconomyModule economy, ProgressionModule progression, SurvivalModule survival,
                          FactionModule factions, BountyModule bounties, BunkerModule bunkers, NestModule nests,
                          WorldModule world, ItemCatalog items, PlayerFacts facts)
{
}
