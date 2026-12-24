package fr.byxis.fireland.hub.player;

import java.time.Instant;

/**
 * The last time a player accepted the rules.
 *
 * @param version the version of the rules
 * @param date    when they accepted
 */
public record RulesAcceptance(int version, Instant date)
{
}
