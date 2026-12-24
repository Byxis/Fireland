package fr.byxis.fireland.nest.file;

/**
 * A place of a nest that a command can move.
 */
public enum NestPlace
{
    /** Where the group arrives. */
    HUB("hub", "places.hall", false),
    /** Where the group comes back. */
    ENTRY("entry", "places.entrance.at", false),
    /** The block that puts the rooms back. */
    RESET("reset", "signals.reset", true),
    /** The block that opens the first room. */
    START("start", "signals.start", true),
    /** The block that tells the size of the group to the map. */
    SOLO("solo", "signals.solo", true),
    /** The block of the easiest difficulty. */
    DIFFICULTY_1("difficulty.1", "signals.difficulty", true),
    /** The block of the second difficulty. */
    DIFFICULTY_2("difficulty.2", "signals.difficulty", true),
    /** The block of the hardest difficulty. */
    DIFFICULTY_3("difficulty.3", "signals.difficulty", true),
    /** The door of the side room. */
    KEY("key", "key.door", true);

    private final String m_word;
    private final String m_path;
    private final boolean m_isBlock;

    NestPlace(String _word, String _path, boolean _isBlock)
    {
        this.m_word = _word;
        this.m_path = _path;
        this.m_isBlock = _isBlock;
    }

    /**
     * Get its name in the commands.
     *
     * @return the name
     */
    public String word()
    {
        return m_word;
    }

    String path()
    {
        return m_path;
    }

    boolean isBlock()
    {
        return m_isBlock;
    }

    /**
     * Get which difficulty it is.
     *
     * @return the index in the list of the file, or -1 for another place
     */
    int difficulty()
    {
        return switch (this)
        {
            case DIFFICULTY_1, DIFFICULTY_2, DIFFICULTY_3 -> ordinal() - DIFFICULTY_1.ordinal();
            default -> -1;
        };
    }
}
