package fr.byxis.fireland.world.door;

/**
 * What a reader asks for.
 *
 * @param item the identifier of the pass in the catalog
 * @param shop the name of the shop that sells it, whose level also opens the door
 */
public record Pass(String item, String shop)
{
}
