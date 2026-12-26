package fr.byxis.fireland.survival.remedy;

import java.util.Arrays;
import java.util.Optional;

/**
 * What a player injects, to themselves or to a friend.
 */
public enum Remedy
{
    /** Heals every infection except the mycelial one. */
    ANTIDOTE("antidote_syringe"),
    /** Heals only the mycelial infection. */
    ANTIFUNGAL("antifungal_syringe"),
    /** Protects a healthy player, and makes an infection worse. */
    VACCINE("prototype_vaccine"),
    /** Gives a great strength or the brutal infection, and kills an infected player. */
    BERSERKER_SERUM("berserker_serum"),
    /** Gives speed, and heals for a short time. */
    STIMULANT("combat_stimulant");

    private final String m_item;

    Remedy(String _item)
    {
        this.m_item = _item;
    }

    /**
     * Recognize a remedy.
     *
     * @param _item the identifier of an item in the catalog
     * @return the remedy, or empty for any other item
     */
    public static Optional<Remedy> of(String _item)
    {
        return Arrays.stream(values()).filter(remedy -> remedy.m_item.equals(_item)).findFirst();
    }
}
