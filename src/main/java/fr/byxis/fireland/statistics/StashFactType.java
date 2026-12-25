package fr.byxis.fireland.statistics;

import fr.byxis.fireland.analytics.fact.FactType;

/**
 * What happens with the buried stashes.
 */
public enum StashFactType implements FactType
{
    /** A player dug a stash. The subject is what it hid. */
    STASH_DUG
}
