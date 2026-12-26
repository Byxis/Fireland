package fr.byxis.fireland.hub.map;

import java.util.regex.Pattern;

/**
 * What the next start of the server does with the real map.
 *
 * @param name   the name of the update
 * @param isUndo whether it brings back what was there before this update
 */
public record PlannedUpdate(String name, boolean isUndo)
{
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    private static final String UNDO = "undo:";

    /**
     * Tell if a text can be the name of an update, because a folder is written with it.
     *
     * @param _text the text
     * @return whether it only has letters without accent, digits, {@code -} and {@code _}, 32 at most
     */
    public static boolean isName(String _text)
    {
        return NAME.matcher(_text).matches();
    }

    /**
     * Get what is written on the real map once it is done.
     *
     * @return the mark, which is the name for an update
     */
    String mark()
    {
        return isUndo ? UNDO + name : name;
    }

    /**
     * Read a mark again.
     *
     * @param _mark the mark
     * @return what was done
     */
    static PlannedUpdate of(String _mark)
    {
        boolean isUndo = _mark.startsWith(UNDO);
        return new PlannedUpdate(isUndo ? _mark.substring(UNDO.length()) : _mark, isUndo);
    }
}
