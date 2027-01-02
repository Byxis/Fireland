package fr.byxis.fireland.hub;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the hub module.
 */
public enum HubPermission implements PermissionNode
{
    /** Unblock a player who is too young. */
    AGE_MANAGE("fireland.age.manage", PermissionDefault.OP, "Unblock a player who is too young with /age"),
    /** Build in the copy of the map. */
    BUILD_USE("fireland.build.use", PermissionDefault.OP, "Build in a copy of the map with /build"),
    /** Decide what changes on the real map. */
    MAP_PUBLISH("fireland.map.publish", PermissionDefault.OP, "Open and close the real map to the builders with /map"),
    /** Warn everyone in the chat. */
    CHAT_EVERYONE("fireland.chat.everyone", PermissionDefault.OP, "Warn everyone with @everyone in the chat"),
    /** Choose a language. */
    LANGUAGE_CHOOSE("fireland.language.choose", PermissionDefault.TRUE, "Choose the language of the texts with /language"),
    /** Plan or cancel a restart of the server. */
    PROFILE_OPEN("fireland.profile.open", PermissionDefault.TRUE, "Read the profiles with /profile"),
    RESTART_MANAGE("fireland.restart.manage", PermissionDefault.OP, "Plan or cancel a restart with /frestart"),
    /** Read the rules. */
    RULES_READ("fireland.rules.read", PermissionDefault.TRUE, "Read the rules again with /rules"),
    /** Open the main menu. */
    HUB_OPEN("fireland.hub.open", PermissionDefault.OP, "Open the main menu with /hub, for oneself or for a player"),
    /** Hide or show the sidebar. */
    SIDEBAR_TOGGLE("fireland.sidebar.toggle", PermissionDefault.TRUE, "Hide or show the sidebar with /sidebar"),
    /** Speed up while gliding. */
    STAFF_BOOST("fireland.staff.boost", PermissionDefault.OP, "Speed up while gliding with an empty hand"),
    /** Change the speed of the flight. */
    STAFF_FLY("fireland.staff.fly", PermissionDefault.OP, "Change the speed of the flight with /speedfly"),
    /** Watch the game without playing. */
    STAFF_MODE("fireland.staff.mod", PermissionDefault.OP, "Watch the game without playing with /mod, and see who does it"),
    /** Rename an item. */
    STAFF_RENAME("fireland.staff.rename", PermissionDefault.OP, "Rename the item in the hand with /rename"),
    /** Group the items of the inventory. */
    STAFF_STACK("fireland.staff.stack", PermissionDefault.OP, "Group the same items with /stack"),
    /** See at night. */
    STAFF_VISION("fireland.staff.vision", PermissionDefault.OP, "Turn the night vision on or off with /n");

    private final String m_path;
    private final PermissionDefault m_default;
    private final String m_description;

    HubPermission(String _path, PermissionDefault _default, String _description)
    {
        this.m_path = _path;
        this.m_default = _default;
        this.m_description = _description;
    }

    @Override
    public String path()
    {
        return m_path;
    }

    @Override
    public PermissionDefault defaultValue()
    {
        return m_default;
    }

    @Override
    public String description()
    {
        return m_description;
    }
}
