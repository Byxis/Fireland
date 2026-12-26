package fr.byxis.fireland.core.message;

/**
 * The texts shared by every module.
 */
public enum CoreMessage implements MessageKey
{
    /** What every chat message of the plugin starts with. */
    PREFIX("prefix"),
    /** The button that goes back to the previous menu. */
    MENU_BACK("menu.back"),
    /** The button that closes a menu. */
    MENU_CLOSE("menu.close"),
    /** The arrow to the page before, in a menu with several pages. */
    MENU_PREVIOUS("menu.previous"),
    /** The arrow to the page after, in a menu with several pages. */
    MENU_NEXT("menu.next"),
    /** Why a player whose data cannot be loaded is refused. */
    SESSION_UNAVAILABLE("session.unavailable");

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
