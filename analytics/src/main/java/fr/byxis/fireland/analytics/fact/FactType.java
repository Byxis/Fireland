package fr.byxis.fireland.analytics.fact;

/**
 * A kind of fact, such as a death or a purchase. Each module lists its own types in an enum.
 */
public interface FactType
{
    /**
     * Get the name stored in the database, which must never change.
     *
     * @return the name in upper case, at most 50 characters
     */
    String name();
}
