package fr.byxis.fireland.survival.backpack;

import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.survival.SurvivalMessage;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * Open, close and save the backpacks. The content belongs to the number of a backpack, never to its item. An opened backpack
 * stays in memory until the database has it, so an item is never lost nor copied when it opens again too soon. Call every
 * method on the main thread.
 */
class Backpacks
{
    private final BackpackRepository m_repository;
    private final Background m_background;
    private final ItemCatalog m_items;
    private final BackpackSettings m_settings;
    private final Messages m_messages;
    private final Logger m_logger;
    private final Map<UUID, Backpack> m_loaded = new HashMap<>();
    private final Set<UUID> m_loading = new HashSet<>();

    Backpacks(BackpackRepository _repository, Background _background, ItemCatalog _items, BackpackSettings _settings,
              Messages _messages, Logger _logger)
    {
        this.m_repository = _repository;
        this.m_background = _background;
        this.m_items = _items;
        this.m_settings = _settings;
        this.m_messages = _messages;
        this.m_logger = _logger;
    }

    boolean isBackpack(ItemStack _item)
    {
        return m_items.identify(_item).filter(m_settings.places()::containsKey).isPresent();
    }

    private boolean isBelt(ItemStack _item)
    {
        return m_items.identify(_item).filter(m_settings.belts()::contains).isPresent();
    }

    /**
     * Tell if an item can go in a backpack.
     *
     * @param _backpack the backpack
     * @param _item     the item
     * @return false for anything but ammunition in a belt
     */
    boolean accepts(Backpack _backpack, ItemStack _item)
    {
        return !_backpack.isBelt()
                || m_items.identify(_item).map(m_items::categoryOf).filter(ItemCategory.AMMUNITION::equals).isPresent();
    }

    /**
     * Find the backpacks that a player carries.
     *
     * @param _player the player
     * @return their slots, from the first one
     */
    List<Integer> findCarried(HumanEntity _player)
    {
        PlayerInventory inventory = _player.getInventory();
        return IntStream.range(0, inventory.getSize()).filter(slot -> isBackpack(inventory.getItem(slot))).boxed().toList();
    }

    /**
     * Tell if a player carries a given backpack.
     *
     * @param _player the player
     * @param _number the number of the backpack
     * @return whether one of their items has this number
     */
    boolean isCarrying(HumanEntity _player, UUID _number)
    {
        return findSlot(_player, _number).isPresent();
    }

    private Optional<Integer> findSlot(HumanEntity _player, UUID _number)
    {
        return findCarried(_player).stream()
                .filter(slot -> BackpackItem.number(_player.getInventory().getItem(slot)).filter(_number::equals).isPresent())
                .findFirst();
    }

    /**
     * Open the backpack in the main hand of a player, who can only carry one belt and one other backpack.
     *
     * @param _player the player
     */
    void open(Player _player)
    {
        PlayerInventory inventory = _player.getInventory();
        int hand = inventory.getHeldItemSlot();
        ItemStack item = inventory.getItemInMainHand();
        UUID number = BackpackItem.number(item).orElseGet(UUID::randomUUID);
        forgetCopies(inventory, hand, number);
        boolean isBelt = isBelt(item);
        if (findCarried(_player).stream().filter(slot -> isBelt(inventory.getItem(slot)) == isBelt).count() > 1)
        {
            m_messages.error(_player, isBelt ? SurvivalMessage.BACKPACK_TOO_MANY_BELTS : SurvivalMessage.BACKPACK_TOO_MANY);
            return;
        }
        BackpackItem.open(item, number);
        inventory.setItemInMainHand(item);
        load(_player, number, item, backpack -> show(_player, backpack));
    }

    private void forgetCopies(PlayerInventory _inventory, int _hand, UUID _number)
    {
        for (int slot = 0; slot < _inventory.getSize(); slot++)
        {
            ItemStack item = _inventory.getItem(slot);
            if (slot != _hand && isBackpack(item) && BackpackItem.number(item).filter(_number::equals).isPresent())
            {
                BackpackItem.forget(item);
                _inventory.setItem(slot, item);
            }
        }
    }

    /**
     * Show the backpack of a player to the staff, who can only look at it.
     *
     * @param _viewer who looks
     * @param _item   the backpack
     * @return false if it was never opened
     */
    boolean inspect(Player _viewer, ItemStack _item)
    {
        Optional<UUID> number = BackpackItem.number(_item);
        number.ifPresent(found -> load(_viewer, found, _item, backpack -> _viewer.openInventory(backpack.getInventory())));
        return number.isPresent();
    }

    private void load(Player _viewer, UUID _number, ItemStack _item, Consumer<Backpack> _answer)
    {
        Backpack loaded = m_loaded.get(_number);
        if (loaded != null)
        {
            _answer.accept(loaded);
            return;
        }
        if (!m_loading.add(_number))
        {
            return;
        }
        ItemStack item = _item.clone();
        m_background.run(() -> m_repository.load(_number), stored ->
        {
            m_loading.remove(_number);
            if (_viewer.isOnline())
            {
                read(_viewer, _number, item, stored).ifPresent(_answer);
            }
        }, () ->
        {
            m_loading.remove(_number);
            m_messages.error(_viewer, SurvivalMessage.BACKPACK_UNAVAILABLE);
        });
    }

    private Optional<Backpack> read(Player _viewer, UUID _number, ItemStack _item, Optional<StoredBackpack> _stored)
    {
        try
        {
            ItemStack[] items = _stored.map(backpack -> ItemStack.deserializeItemsFromBytes(backpack.items()))
                    .orElseGet(() -> new ItemStack[0]);
            UUID holder = _stored.map(StoredBackpack::holder).orElse(_viewer.getUniqueId());
            return Optional.of(create(_number, holder, _item, items));
        }
        catch (RuntimeException e)
        {
            m_logger.log(Level.SEVERE, "The backpack " + _number + " contains an unreadable item", e);
            m_messages.error(_viewer, SurvivalMessage.BACKPACK_UNAVAILABLE);
            return Optional.empty();
        }
    }

    private Backpack create(UUID _number, UUID _holder, ItemStack _item, ItemStack[] _content)
    {
        String id = m_items.identify(_item).orElseThrow();
        Backpack backpack = new Backpack(_number, _holder, m_settings.places().get(id), isBelt(_item), _content,
                nameOf(_item));
        m_loaded.put(_number, backpack);
        return backpack;
    }

    private static Component nameOf(ItemStack _item)
    {
        Component name = _item.getItemMeta().displayName();
        return name == null ? Component.translatable(_item) : name;
    }

    private void show(Player _player, Backpack _backpack)
    {
        Optional<Integer> slot = findSlot(_player, _backpack.number());
        if (slot.isEmpty())
        {
            return;
        }
        Backpack backpack = _backpack;
        if (isCopy(_player, _backpack))
        {
            ItemStack item = _player.getInventory().getItem(slot.get());
            BackpackItem.forget(item);
            backpack = create(UUID.randomUUID(), _player.getUniqueId(), item, new ItemStack[0]);
            BackpackItem.open(item, backpack.number());
            _player.getInventory().setItem(slot.get(), item);
        }
        backpack.setHolder(_player.getUniqueId());
        _player.openInventory(backpack.getInventory());
        BackpackSound.OPEN.play(_player);
    }

    /**
     * Tell if a player opens a copy, for example made in creative mode: the last player who opened the backpack still has it.
     *
     * @param _player   who opens it
     * @param _backpack the backpack with the same number
     * @return true if the content belongs to another item
     */
    private boolean isCopy(Player _player, Backpack _backpack)
    {
        Player holder = Bukkit.getPlayer(_backpack.holder());
        return holder != null && !holder.equals(_player) && isCarrying(holder, _backpack.number());
    }

    /**
     * Write on the item of a backpack what it contains, when its player closes it.
     *
     * @param _player   who closes it
     * @param _backpack the backpack
     */
    void close(Player _player, Backpack _backpack)
    {
        findSlot(_player, _backpack.number()).ifPresent(slot ->
        {
            ItemStack item = _player.getInventory().getItem(slot);
            BackpackItem.close(item, _backpack.content(), _backpack.places());
            _player.getInventory().setItem(slot, item);
            BackpackSound.CLOSE.play(_player);
        });
    }

    /**
     * Close every backpack. The server does not announce that an inventory closes to a plugin that stops, so the module calls
     * this itself.
     */
    void closeAll()
    {
        for (Backpack backpack : List.copyOf(m_loaded.values()))
        {
            for (HumanEntity viewer : List.copyOf(backpack.getInventory().getViewers()))
            {
                if (viewer instanceof Player player)
                {
                    close(player, backpack);
                }
                viewer.closeInventory();
            }
        }
    }

    /**
     * Save every backpack that was opened since the last save. The work is done off the main thread.
     */
    void saveAll()
    {
        List.copyOf(m_loaded.values()).forEach(this::save);
    }

    private void save(Backpack _backpack)
    {
        byte[] items = ItemStack.serializeItemsAsBytes(_backpack.items());
        StoredBackpack stored = new StoredBackpack(_backpack.holder(), items);
        m_background.run(() -> m_repository.save(_backpack.number(), stored), () -> forgetIfSaved(_backpack, stored),
                () -> m_logger.log(Level.SEVERE, "The backpack {0} is not saved yet", _backpack.number()));
    }

    private void forgetIfSaved(Backpack _backpack, StoredBackpack _stored)
    {
        if (_backpack.getInventory().getViewers().isEmpty() && _backpack.holder().equals(_stored.holder())
                && Arrays.equals(ItemStack.serializeItemsAsBytes(_backpack.items()), _stored.items()))
        {
            m_loaded.remove(_backpack.number());
        }
    }

    /**
     * Count the backpacks that are not in the database yet, when nobody looks at them.
     *
     * @return the number of backpacks
     */
    int countUnsaved()
    {
        return m_loaded.size();
    }
}
