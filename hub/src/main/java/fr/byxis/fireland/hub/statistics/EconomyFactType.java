package fr.byxis.fireland.hub.statistics;

import fr.byxis.fireland.analytics.fact.FactType;

/**
 * What the players earn and spend. The subject of each fact is the reason, and its amount is always positive.
 */
public enum EconomyFactType implements FactType
{
    /** A player received money. */
    MONEY_EARNED,
    /** A player spent or lost money. */
    MONEY_SPENT,
    /** A player received tokens. */
    TOKENS_EARNED,
    /** A player spent tokens. */
    TOKENS_SPENT
}
