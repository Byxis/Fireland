package fr.byxis.fireland.core.item;

/**
 * The name of an item in the files of WeaponMechanics.
 *
 * @param kind  the kind of item
 * @param title the title, where the case matters
 */
public record MechanicsItem(MechanicsKind kind, String title)
{
}
