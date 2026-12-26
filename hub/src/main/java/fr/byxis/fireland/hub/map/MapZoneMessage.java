package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the menus of the zones, of their borders and of the choice of their corners.
 */
public enum MapZoneMessage implements MessageKey
{
    /** The name above the border of a zone. */
    BORDER_NAME("map-zone.border.name"),
    /** The item that chooses the corners. */
    TOOL("map-zone.corners.tool"),
    /** What the item does. */
    TOOL_HELP("map-zone.corners.help"),
    /** The first corner is missing. */
    FIRST_CORNER("map-zone.corners.first"),
    /** The second corner is missing. */
    SECOND_CORNER("map-zone.corners.second"),
    /** The builder looks at the sky. */
    NO_BLOCK("map-zone.corners.no-block"),
    /** The question about the name. */
    ASK_NAME("map-zone.dialog.name"),
    /** The rules of a name. */
    ASK_NAME_HELP("map-zone.dialog.name-help"),
    /** The button that creates the zone. */
    CREATE("map-zone.dialog.create"),
    /** The question about a refusal. */
    ASK_REASON("map-zone.dialog.reason"),
    /** The button that refuses. */
    REFUSE("map-zone.dialog.refuse"),
    /** The question before the work is lost. */
    ASK_REFRESH("map-zone.dialog.refresh"),
    /** What a refresh does. */
    ASK_REFRESH_HELP("map-zone.dialog.refresh-help"),
    /** The question before a zone is forgotten. */
    ASK_DELETE("map-zone.dialog.delete"),
    /** What a deletion does. */
    ASK_DELETE_HELP("map-zone.dialog.delete-help"),
    /** The button that accepts. */
    CONFIRM("map-zone.dialog.confirm"),
    /** The button that closes a window. */
    CANCEL("map-zone.dialog.cancel"),
    /** The title of the list. */
    LIST_TITLE("map-zone.menu.title"),
    /** The zones that the builders work on. */
    TAB_WORKS("map-zone.menu.works"),
    /** The zones that wait for a reviewer. */
    TAB_REVIEW("map-zone.menu.review"),
    /** The zones of the next update. */
    TAB_READY("map-zone.menu.ready"),
    /** Nothing is in the open tab. */
    EMPTY("map-zone.menu.empty"),
    /** The button that chooses two corners. */
    NEW("map-zone.menu.new"),
    /** What this button does. */
    NEW_HELP("map-zone.menu.new-help"),
    /** The borders are seen. */
    BORDERS_SHOWN("map-zone.menu.borders-shown"),
    /** The borders are hidden. */
    BORDERS_HIDDEN("map-zone.menu.borders-hidden"),
    /** The name of a zone in the list. */
    ZONE("map-zone.menu.zone"),
    /** Its state. */
    STATE("map-zone.menu.state"),
    /** Its size. */
    SIZE("map-zone.menu.size"),
    /** Who submitted it. */
    AUTHOR("map-zone.menu.author"),
    /** Why it was refused. */
    REASON("map-zone.menu.reason"),
    /** The title of the sheet of a zone. */
    SHEET_TITLE("map-zone.sheet.title"),
    /** The button that goes to the zone. */
    GO("map-zone.sheet.go"),
    /** The button that asks for the review. */
    SEND("map-zone.sheet.send"),
    /** What the review is. */
    SEND_HELP("map-zone.sheet.send-help"),
    /** The button that approves. */
    APPROVE("map-zone.sheet.approve"),
    /** What an approval does. */
    APPROVE_HELP("map-zone.sheet.approve-help"),
    /** The button that gives the zone back. */
    GIVE_BACK("map-zone.sheet.refuse"),
    /** What a refusal does. */
    GIVE_BACK_HELP("map-zone.sheet.refuse-help"),
    /** The button that changes the corners. */
    RESIZE("map-zone.sheet.resize"),
    /** What it does. */
    RESIZE_HELP("map-zone.sheet.resize-help"),
    /** The button that copies the real map. */
    REFRESH("map-zone.sheet.refresh"),
    /** The button that forgets the zone. */
    DELETE("map-zone.sheet.delete");

    private final String m_path;

    MapZoneMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
