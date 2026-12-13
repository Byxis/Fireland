package fr.byxis.fireland.core.item;

/**
 * The kinds of items of WeaponMechanics. Each kind has its own names, so a weapon and its magazine can share a title.
 */
public enum MechanicsKind
{
    /** A weapon, or any other object described in the same files, such as a mask. */
    WEAPON,
    /** Ammunition that is loaded at once. */
    MAGAZINE,
    /** Ammunition that is loaded one by one. */
    BULLET,
    /** A part that is added to a weapon, from WeaponMechanicsPlus. */
    ATTACHMENT
}
