package fr.byxis.fireland.world.envoy;

/**
 * The drops, which differ by what they hold, what they give and how their crate looks. The order is the one of the custom
 * model data of the resource pack.
 */
public enum EnvoyKind
{
    /** The supplies of a week day, on a pallet. */
    DAILY,
    /** The big drop in a container, which takes the place of the others on Saturdays. */
    SATURDAY,
    /** The ammunition of a week day, in a stack of boxes. */
    AMMO
}
