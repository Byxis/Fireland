package fr.byxis.fireland.progression.level;

/**
 * What gives experience, except the death of a creature.
 */
public enum ExperienceAction
{
    /** A quest of the day is finished. */
    QUEST("quest"),
    /** Another player dies, once a day for the same victim. */
    PLAYER_KILL("player-kill"),
    /** A zone is captured. */
    ZONE_CAPTURE("zone-capture");

    private final String m_key;

    ExperienceAction(String _key)
    {
        this.m_key = _key;
    }

    /**
     * Get the name of the action in the file.
     *
     * @return the name
     */
    public String key()
    {
        return m_key;
    }
}
