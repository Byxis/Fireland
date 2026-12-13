package fr.byxis.fireland.core.permission;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

/**
 * Declare the permissions to the server, so LuckPerms can suggest them. {@code fireland.<domain>.admin} gives every
 * permission of its domain, and {@code fireland.admin} gives them all.
 */
public class PermissionRegistrar
{
    private static final Pattern FORMAT = Pattern.compile("fireland\\.([a-z0-9-]+)(\\.[a-z0-9-]+)+");
    private static final String ADMIN = "fireland.admin";

    private final PluginManager m_manager;
    private final List<Permission> m_declared = new ArrayList<>();

    /**
     * Create the registrar.
     *
     * @param _manager the plugin manager of the server
     */
    public PermissionRegistrar(PluginManager _manager)
    {
        this.m_manager = _manager;
    }

    /**
     * Declare the permissions of every module. Call it once, when the plugin starts.
     *
     * @param _nodes the permissions of every module
     * @throws IllegalArgumentException if a name is declared twice or does not follow the format
     */
    public void register(Collection<? extends PermissionNode> _nodes)
    {
        Map<String, Map<String, Boolean>> domains = new TreeMap<>();
        for (PermissionNode node : _nodes)
        {
            String admin = adminOf(node.path());
            declare(new Permission(node.path(), node.description(), node.defaultValue()));
            domains.computeIfAbsent(admin, key -> new HashMap<>()).put(node.path(), true);
        }
        Map<String, Boolean> admins = new HashMap<>();
        domains.forEach((admin, children) ->
        {
            addAdmin(admin, "Every permission of this domain", children);
            admins.put(admin, true);
        });
        addAdmin(ADMIN, "Every permission of Fireland", admins);
    }

    /**
     * Forget the declared permissions. The server keeps them when a plugin stops, so without this a plugin that is
     * reloaded could not declare them again.
     */
    public void unregister()
    {
        m_declared.forEach(m_manager::removePermission);
        m_declared.clear();
    }

    private void addAdmin(String _path, String _description, Map<String, Boolean> _children)
    {
        declare(new Permission(_path, _description, PermissionDefault.OP, _children));
    }

    private void declare(Permission _permission)
    {
        m_manager.addPermission(_permission);
        m_declared.add(_permission);
    }

    private static String adminOf(String _path)
    {
        Matcher matcher = FORMAT.matcher(_path);
        if (!matcher.matches())
        {
            throw new IllegalArgumentException("The permission must look like fireland.<domain>.<action>: " + _path);
        }
        String admin = "fireland." + matcher.group(1) + ".admin";
        if (admin.equals(_path))
        {
            throw new IllegalArgumentException("The admin permission of a domain is created automatically: " + _path);
        }
        return admin;
    }
}
