package fr.byxis.fireland.items;

/**
 * What an item is for. The other modules use it instead of searching for a word in a name.
 */
public enum ItemCategory
{
    /** A gun or a launcher. */
    FIREARM,
    /** A weapon for close combat. */
    MELEE,
    /** A grenade or another thrown weapon. */
    EXPLOSIVE,
    /** A magazine, a cartridge or a rocket. */
    AMMUNITION,
    /** A part that is added to a weapon. */
    ATTACHMENT,
    /** A remedy or a stimulant. */
    MEDICINE,
    /** Something to eat or to drink. */
    FOOD,
    /** A piece of armor. */
    ARMOR,
    /** A tool, such as a mask or a lamp. */
    EQUIPMENT,
    /** A bag that holds other items. */
    BACKPACK,
    /** What the workshop uses to make an item. */
    MATERIAL,
    /** A plan that teaches a recipe. */
    PLAN,
    /** What opens a door. */
    KEY,
    /** A memory of a boss. */
    TROPHY,
    /** Something without any use. */
    JUNK
}
