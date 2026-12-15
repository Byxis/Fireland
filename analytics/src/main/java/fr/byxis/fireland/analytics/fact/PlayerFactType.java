package fr.byxis.fireland.analytics.fact;

/**
 * The facts that this module records by itself.
 */
public enum PlayerFactType implements FactType
{
    /** A player took a PhatLoot. The subject is the name of the loot. */
    LOOT_TAKEN,
    /** A player killed another one. The subject is the item in the hand of the killer. */
    KILL,
    /** A player died. The subject is what killed them. */
    DEATH,
    /** A player killed creatures. The subject is their kind, and the amount is how many in the last minutes. */
    CREATURE_KILLED,
    /**
     * A player left the server. The subject is the language of their game, such as {@code fr-FR}, and the amount is how
     * many minutes they were connected.
     */
    SESSION,
    /** A player joined the server for the first time. */
    FIRST_JOIN,
    /** A player was there. One fact each minute for each player who plays. */
    PRESENCE,
    /** A player found an item in a PhatLoot. The subject is the item, and the amount how many. */
    LOOT_ITEM,
    /** A player ate, drank or used up an item. The subject is the item. */
    ITEM_CONSUMED,
    /** A player hit something with a weapon. The subject is the weapon, and the amount how many hits in the last minutes. */
    WEAPON_HIT,
    /** The same as {@link #WEAPON_HIT}, only for the hits in the head. */
    WEAPON_HEADSHOT,
    /** The damage that a player did with a weapon in the last minutes. The subject is the weapon. */
    WEAPON_DAMAGE,
    /** How many players were connected. Recorded for {@link PlayerFacts#SERVER} every five minutes. */
    SERVER_PLAYERS,
    /** The ticks per second of the last minute. Recorded for {@link PlayerFacts#SERVER} every five minutes. */
    SERVER_TPS
}
