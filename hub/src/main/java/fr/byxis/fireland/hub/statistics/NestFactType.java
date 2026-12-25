package fr.byxis.fireland.hub.statistics;

import fr.byxis.fireland.analytics.fact.FactType;

/**
 * What the groups do in the nests. The subject of each fact is the nest and its difficulty, and there is one fact for each player
 * of the start.
 */
public enum NestFactType implements FactType
{
    /** An expedition started. */
    NEST_STARTED,
    /** An expedition succeeded, after the seconds of the amount. */
    NEST_WON,
    /** An expedition failed, after the seconds of the amount. */
    NEST_LOST
}
