package fr.byxis.fireland.core.message;

/**
 * The texts shared by every module.
 */
public enum CoreMessage implements MessageKey
{
    /** What every chat message of the plugin starts with. */
    PREFIX("prefix");

    private final String m_path;

    CoreMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
