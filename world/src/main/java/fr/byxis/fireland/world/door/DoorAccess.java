package fr.byxis.fireland.world.door;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.common.event.PlayerDeedEvent;
import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.world.DoorSettings;
import fr.byxis.fireland.world.WorldLinks;
import fr.byxis.fireland.world.WorldMessage;
import java.util.Optional;
import java.util.OptionalInt;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Decides who can open a door, and tells the others why they cannot.
 */
public class DoorAccess
{
    private static final String REFUSED = "minecraft:gun.hud.carddeny";
    private static final float REFUSED_VOLUME = 0.1f;

    private final DoorSettings m_settings;
    private final ItemCatalog m_items;
    private final WorldLinks m_links;
    private final Messages m_messages;

    /**
     * Create the rules.
     *
     * @param _settings the readers and their passes
     * @param _items    recognizes the passes
     * @param _links    gives the levels, the fights and the infected players
     * @param _messages the texts
     */
    public DoorAccess(DoorSettings _settings, ItemCatalog _items, WorldLinks _links, Messages _messages)
    {
        this.m_settings = _settings;
        this.m_items = _items;
        this.m_links = _links;
        this.m_messages = _messages;
    }

    /**
     * Check a player who uses a reader.
     *
     * @param _player the player
     * @param _reader the reader
     * @param _held   the item in the main hand, or null if it is empty
     * @return whether the door opens. Otherwise, the player knows why
     */
    public boolean isAccepted(Player _player, Reader _reader, @Nullable ItemStack _held)
    {
        return _reader.pass()
                .map(pass -> isPassAccepted(_player, pass, _held))
                .orElseGet(() -> isHandAccepted(_player, _held));
    }

    private boolean isPassAccepted(Player _player, Pass _pass, @Nullable ItemStack _held)
    {
        OptionalInt missingLevel = m_links.missingLevel().apply(_player, _pass.shop());
        Optional<String> item = m_items.identify(_held);
        if (missingLevel.isPresent())
        {
            m_messages.error(_player, WorldMessage.DOOR_LEVEL, Placeholders.number("level", missingLevel.getAsInt()));
            new PlayerDeedEvent(_player, Deed.REFUSED_FOR_LEVEL).callEvent();
            return false;
        }
        if (item.filter(_pass.item()::equals).isPresent())
        {
            new PlayerDeedEvent(_player, Deed.OPENED_WITH_PASS).callEvent();
            return true;
        }
        if (item.filter(m_settings::isPass).isPresent())
        {
            refuse(_player, WorldMessage.DOOR_WRONG_PASS);
            return false;
        }
        m_messages.info(_player, WorldMessage.DOOR_PASS_NEEDED, Placeholder.component("pass", nameOf(_pass)));
        return false;
    }

    private boolean isHandAccepted(Player _player, @Nullable ItemStack _held)
    {
        if (_held != null && !_held.isEmpty())
        {
            m_messages.info(_player, WorldMessage.DOOR_HAND_NEEDED);
            return false;
        }
        if (m_links.isInCombat().test(_player))
        {
            refuse(_player, WorldMessage.DOOR_IN_COMBAT);
            return false;
        }
        if (m_links.isInfected().test(_player))
        {
            refuse(_player, WorldMessage.DOOR_INFECTED);
            return false;
        }
        return true;
    }

    private void refuse(Player _player, WorldMessage _reason)
    {
        _player.getWorld().playSound(_player.getLocation(), REFUSED, SoundCategory.PLAYERS, REFUSED_VOLUME, 1);
        m_messages.error(_player, _reason);
    }

    private Component nameOf(Pass _pass)
    {
        return m_items.create(_pass.item(), 1)
                .map(item -> item.getItemMeta().displayName())
                .orElseGet(() -> Component.text(_pass.item()));
    }
}
