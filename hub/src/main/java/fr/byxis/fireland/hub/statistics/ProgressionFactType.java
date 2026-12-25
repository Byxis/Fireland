package fr.byxis.fireland.hub.statistics;

import fr.byxis.fireland.analytics.fact.FactType;

/**
 * How the players progress.
 */
public enum ProgressionFactType implements FactType
{
    /** A player reached a level, which is the amount. */
    LEVEL_REACHED,
    /** A player chose a nation, which is the subject. */
    NATION_CHOSEN,
    /** A player reached a rank, which is the amount. The subject is the nation. */
    RANK_REACHED,
    /** A player finished a quest, which is the subject. */
    QUEST_COMPLETED
}
