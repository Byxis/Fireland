package fr.byxis.fireland.hub.statistics;

import fr.byxis.fireland.analytics.fact.FactType;

/**
 * What the infection does. The subject of each fact is the infection.
 */
public enum InfectionFactType implements FactType
{
    /** A player caught an infection. */
    INFECTION_CAUGHT,
    /** A player was healed before their death. */
    INFECTION_CURED
}
