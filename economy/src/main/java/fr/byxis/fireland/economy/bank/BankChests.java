package fr.byxis.fireland.economy.bank;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyMessage;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Open and save the chests of the banks.
 */
public class BankChests
{
    private final Bank m_bank;
    private final BankItems m_items;
    private final Messages m_messages;
    private final Set<UUID> m_loading = new HashSet<>();

    /**
     * Create the service.
     *
     * @param _bank     tells how many slots are unlocked
     * @param _items    the items
     * @param _messages the texts
     */
    public BankChests(Bank _bank, BankItems _items, Messages _messages)
    {
        this.m_bank = _bank;
        this.m_items = _items;
        this.m_messages = _messages;
    }

    /**
     * Open a chest of a player. Only one chest is loaded at a time and the previous one is saved first, so the same
     * item can never be in two open chests.
     *
     * @param _player the player
     * @param _number the number of the chest, from 0
     */
    public void open(Player _player, int _number)
    {
        UUID owner = _player.getUniqueId();
        if (!m_loading.add(owner))
        {
            return;
        }
        if (find(_player).isPresent())
        {
            _player.closeInventory();
        }
        m_items.load(owner, items ->
        {
            m_loading.remove(owner);
            if (_player.isOnline())
            {
                show(_player, _number, items);
            }
        }, () ->
        {
            m_loading.remove(owner);
            m_messages.error(_player, EconomyMessage.BANK_UNAVAILABLE);
        });
    }

    private void show(Player _player, int _number, Map<Integer, ItemStack> _items)
    {
        int unlocked = countUnlocked(m_bank.slots(_player), _number);
        if (unlocked == 0 && BankChest.countUsed(_number, _items) == 0)
        {
            m_messages.error(_player, EconomyMessage.BANK_CHEST_LOCKED);
            return;
        }
        BankChest chest = new BankChest(_player.getUniqueId(), _number, unlocked, _items,
                m_messages.text(_player, EconomyMessage.BANK_CHEST_TITLE,
                        number("number", _number + 1)));
        _player.openInventory(chest.getInventory());
    }

    /**
     * Count the unlocked slots of one chest.
     *
     * @param _slots  the unlocked slots of the whole bank
     * @param _number the number of the chest, from 0
     * @return the number of slots, from 0 to {@link BankChest#SIZE}
     */
    static int countUnlocked(int _slots, int _number)
    {
        return Math.clamp((long) _slots - (long) _number * BankChest.SIZE, 0, BankChest.SIZE);
    }

    /**
     * Save a chest.
     *
     * @param _chest the chest, which is closing
     */
    void save(BankChest _chest)
    {
        m_items.save(_chest.owner(), _chest.number(), _chest.items());
    }

    /**
     * Save and close every open chest. The server does not announce that an inventory closes to a plugin that stops, so
     * the module calls this itself.
     */
    public void closeAll()
    {
        for (Player player : Bukkit.getOnlinePlayers())
        {
            find(player).ifPresent(chest ->
            {
                save(chest);
                player.closeInventory();
            });
        }
    }

    /**
     * Save every chest that changed, and those that are still open.
     */
    public void saveAll()
    {
        Bukkit.getOnlinePlayers().forEach(player -> find(player).ifPresent(this::save));
        m_items.saveAll();
    }

    /**
     * Save the closed chests of one player.
     *
     * @param _uuid the player
     */
    public void save(UUID _uuid)
    {
        m_items.save(_uuid);
    }

    private static Optional<BankChest> find(Player _player)
    {
        Inventory top = _player.getOpenInventory().getTopInventory();
        return top != null && top.getHolder() instanceof BankChest chest ? Optional.of(chest) : Optional.empty();
    }
}
