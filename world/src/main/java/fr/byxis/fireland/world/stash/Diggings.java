package fr.byxis.fireland.world.stash;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.world.StashSettings;
import fr.byxis.fireland.world.WorldMessage;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.ObjDoubleConsumer;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

/**
 * The players who dig a stash. A player digs one stash at a time, and a stash has one digger. Call every method on the main
 * thread.
 */
public class Diggings
{
    private final Plugin m_plugin;
    private final StashSettings m_settings;
    private final Stashes m_stashes;
    private final Marks m_marks;
    private final StashContents m_contents;
    private final StashContents m_oldContents;
    private final ObjDoubleConsumer<Player> m_noise;
    private final ItemCatalog m_items;
    private final Messages m_messages;
    private final Map<UUID, StashPlace> m_diggers = new HashMap<>();

    /**
     * Create the service, without any digger.
     *
     * @param _plugin   the plugin that owns the tasks and the log
     * @param _settings the shovel and how long the digging lasts
     * @param _stashes  the stashes
     * @param _marks   what shows them
     * @param _items    creates the finds, and recognizes the shovel
     * @param _noise    brings the monsters that hear a player from a distance in blocks
     * @param _messages the texts
     */
    public Diggings(Plugin _plugin, StashSettings _settings, Stashes _stashes, Marks _marks, ItemCatalog _items,
                    ObjDoubleConsumer<Player> _noise, Messages _messages)
    {
        this.m_plugin = _plugin;
        this.m_settings = _settings;
        this.m_stashes = _stashes;
        this.m_marks = _marks;
        this.m_contents = new StashContents(_settings.finds(), _items, RandomGenerator.getDefault());
        this.m_oldContents = new StashContents(_settings.oldFinds(), _items, RandomGenerator.getDefault());
        this.m_noise = _noise;
        this.m_items = _items;
        this.m_messages = _messages;
    }

    /**
     * Tell if an item digs the stashes.
     *
     * @param _item the item, or null for an empty hand
     * @return whether it is the shovel
     */
    public boolean isShovel(@Nullable ItemStack _item)
    {
        return m_items.identify(_item).filter(m_settings.shovel()::equals).isPresent();
    }

    /**
     * Start to dig, which the monsters hear, except if the player already digs or if somebody else digs this stash.
     *
     * @param _player who digs, with the shovel in the main hand
     * @param _place  the stash
     */
    public void start(Player _player, StashPlace _place)
    {
        if (m_diggers.containsKey(_player.getUniqueId()))
        {
            return;
        }
        if (m_diggers.containsValue(_place))
        {
            m_messages.error(_player, WorldMessage.STASH_BUSY);
            return;
        }
        m_diggers.put(_player.getUniqueId(), _place);
        if (m_settings.noise() > 0)
        {
            m_noise.accept(_player, m_settings.noise());
        }
        new Digging(this, m_messages, _player, _place, m_settings.seconds())
                .runTaskTimer(m_plugin, 0, Digging.PERIOD_TICKS);
    }

    /**
     * Tell if a player can continue.
     *
     * @param _player who digs
     * @param _place  the stash
     * @return whether the shovel is still in their hand, and the stash still there
     */
    boolean isPossible(Player _player, StashPlace _place)
    {
        return isShovel(_player.getInventory().getItemInMainHand()) && m_stashes.contains(_place);
    }

    /**
     * Forget a digger who stopped or finished.
     *
     * @param _player who dug
     */
    void forget(Player _player)
    {
        m_diggers.remove(_player.getUniqueId());
    }

    /**
     * Drop what the stash hid, and wear the shovel out. Everything changes in the same tick, so a save has all of it or
     * nothing.
     *
     * @param _player who dug
     * @param _place  the stash
     */
    void finish(Player _player, StashPlace _place)
    {
        Optional<StashContents.Content> content = (m_stashes.isOld(_place) ? m_oldContents : m_contents).draw();
        if (content.isEmpty())
        {
            m_plugin.getLogger().severe(StashSettings.FILE + ": no item of the stashes can be created");
            return;
        }
        m_stashes.remove(_place);
        m_marks.refresh();
        World world = _player.getWorld();
        Location top = _place.top(world);
        content.get().items().forEach(item -> world.dropItemNaturally(top, item));
        world.playSound(top, Sound.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 1, 0.5f);
        int durability = _player.getInventory().getItemInMainHand().getType().getMaxDurability();
        _player.damageItemStack(EquipmentSlot.HAND, Math.ceilDiv(durability, m_settings.uses()));
        m_plugin.getServer().getPluginManager().callEvent(new StashDugEvent(_player, content.get().find()));
    }
}
