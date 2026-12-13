package fr.byxis.fireland.items;

import java.lang.reflect.InvocationTargetException;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import me.deecaad.core.file.Configuration;
import me.deecaad.weaponmechanics.WeaponMechanicsAPI;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

/**
 * Create the items with the real WeaponMechanics. WeaponMechanicsPlus is a paid plugin without a public library, so its
 * two methods are called by their name.
 *
 * <p>Both plugins read their files a few seconds after the start of the server. Until then, they have no item.</p>
 */
public class WeaponMechanicsFactory implements MechanicsItemFactory
{
    private static final String WEAPONS = "WeaponMechanics";
    private static final String ATTACHMENTS = "WeaponMechanicsPlus";

    private final PluginManager m_plugins;
    private final Logger m_logger;

    /**
     * Create the factory.
     *
     * @param _plugins the plugins of the server
     * @param _logger  the logger that reports why an attachment could not be created
     */
    public WeaponMechanicsFactory(PluginManager _plugins, Logger _logger)
    {
        this.m_plugins = _plugins;
        this.m_logger = _logger;
    }

    @Override
    public Optional<ItemStack> create(MechanicsItem _item)
    {
        String plugin = _item.kind() == MechanicsKind.ATTACHMENT ? ATTACHMENTS : WEAPONS;
        if (!m_plugins.isPluginEnabled(plugin))
        {
            return Optional.empty();
        }
        return Optional.ofNullable(switch (_item.kind())
        {
            case WEAPON -> WeaponMechanicsAPI.generateWeapon(_item.title());
            case MAGAZINE -> WeaponMechanicsAPI.generateAmmo(_item.title(), true);
            case BULLET -> WeaponMechanicsAPI.generateAmmo(_item.title(), false);
            case ATTACHMENT -> createAttachment(_item.title());
        });
    }

    private ItemStack createAttachment(String _title)
    {
        Plugin plugin = m_plugins.getPlugin(ATTACHMENTS);
        try
        {
            Configuration attachments = (Configuration) call(plugin, "getAttachmentConfiguration");
            Object attachment = attachments.getObject(_title);
            return attachment == null ? null : (ItemStack) call(attachment, "generateItem");
        }
        catch (InvocationTargetException e)
        {
            m_logger.log(Level.WARNING, e.getCause(), () -> ATTACHMENTS + " could not create " + _title);
            return null;
        }
        catch (ReflectiveOperationException e)
        {
            throw new IllegalStateException("This version of " + ATTACHMENTS + " is not supported", e);
        }
    }

    private static Object call(Object _target, String _method) throws ReflectiveOperationException
    {
        return _target.getClass().getMethod(_method).invoke(_target);
    }
}
