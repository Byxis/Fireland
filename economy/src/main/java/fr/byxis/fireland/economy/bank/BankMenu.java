package fr.byxis.fireland.economy.bank;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;

/**
 * The menu of a bank: the money, the level and the chests.
 */
public class BankMenu
{
    private static final int ROWS = 3;
    private static final int MONEY_SLOT = 10;
    private static final int UPGRADE_SLOT = 11;
    private static final int FIRST_CHEST_SLOT = 13;
    private static final int STEP = 100;

    private final Bank m_bank;
    private final BankChests m_chests;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _bank     the money and the levels
     * @param _chests   the chests
     * @param _messages the texts
     */
    public BankMenu(Bank _bank, BankChests _chests, Messages _messages)
    {
        this.m_bank = _bank;
        this.m_chests = _chests;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show their bank to a player.
     *
     * @param _player the player
     */
    public void open(Player _player)
    {
        BankAccount account = m_bank.account(_player);
        BankLevel level = BankLevel.of(account.level());
        Menu menu = new Menu(text(_player, EconomyMessage.BANK_TITLE,
                number("money", account.money()), number("maximum", level.maximumMoney())), ROWS);
        m_layout.apply(menu, _player);
        menu.set(MONEY_SLOT, new MenuButton(MenuIcon.of(Material.GOLD_INGOT,
                text(_player, EconomyMessage.BANK_MONEY),
                text(_player, EconomyMessage.BANK_MONEY_DEPOSIT, number("amount", STEP)),
                text(_player, EconomyMessage.BANK_MONEY_WITHDRAW, number("amount", STEP)),
                text(_player, EconomyMessage.BANK_MONEY_ALL)), this::moveMoney));
        menu.set(UPGRADE_SLOT, upgradeButton(_player, level));
        int slots = m_bank.slots(_player);
        for (int chest = 0; chest < BankChest.MAXIMUM; chest++)
        {
            menu.set(FIRST_CHEST_SLOT + chest, chestButton(_player, slots, chest));
        }
        menu.open(_player);
    }

    /**
     * Show the menu again after a chest, unless the player left or already opened something else.
     *
     * @param _player the player
     */
    void reopen(Player _player)
    {
        if (_player.isOnline() && _player.getOpenInventory().getType() == InventoryType.CRAFTING)
        {
            open(_player);
        }
    }

    private MenuButton upgradeButton(Player _player, BankLevel _level)
    {
        return _level.next().map(next -> new MenuButton(MenuIcon.of(Material.ANVIL,
                text(_player, EconomyMessage.BANK_UPGRADE, number("level", next.number()),
                        number("price", _level.upgradePrice())),
                text(_player, EconomyMessage.BANK_UPGRADE_MONEY, number("before", _level.maximumMoney()),
                        number("after", next.maximumMoney())),
                text(_player, EconomyMessage.BANK_UPGRADE_SLOTS, number("before", _level.slots()),
                        number("after", next.slots()))), this::upgrade))
                .orElseGet(() -> MenuButton.decoration(MenuIcon.of(Material.BOOK,
                        text(_player, EconomyMessage.BANK_UPGRADE_MAXIMUM))));
    }

    private MenuButton chestButton(Player _player, int _slots, int _chest)
    {
        int unlocked = BankChests.countUnlocked(_slots, _chest);
        Component name = text(_player, EconomyMessage.BANK_CHEST, number("number", _chest + 1));
        Component line = unlocked > 0
                ? text(_player, EconomyMessage.BANK_CHEST_SLOTS, number("slots", unlocked))
                : text(_player, EconomyMessage.BANK_CHEST_BONUS, number("level", Bank.BONUS_LEVEL));
        return new MenuButton(MenuIcon.of(unlocked > 0 ? Material.ENDER_CHEST : Material.IRON_BARS, name, line),
                click -> m_chests.open(click.player(), _chest));
    }

    private void moveMoney(MenuClick _click)
    {
        Player player = _click.player();
        int wanted = _click.type().isShiftClick() ? Integer.MAX_VALUE : STEP;
        boolean isDeposit = _click.type().isLeftClick();
        int moved = isDeposit ? m_bank.deposit(player, wanted) : m_bank.withdraw(player, wanted);
        if (moved == 0)
        {
            m_messages.error(player, isDeposit ? EconomyMessage.BANK_NO_DEPOSIT : EconomyMessage.BANK_NO_WITHDRAWAL);
            return;
        }
        play(player, isDeposit ? "gun.hud.money_drop" : "gun.hud.money_pickup");
        open(player);
    }

    private void upgrade(MenuClick _click)
    {
        Player player = _click.player();
        switch (m_bank.upgrade(player))
        {
            case UPGRADED ->
            {
                m_messages.success(player, EconomyMessage.BANK_UPGRADED,
                        number("level", m_bank.account(player).level()));
                play(player, "block.anvil.use");
                play(player, "entity.player.levelup");
                open(player);
            }
            case TOO_EXPENSIVE -> m_messages.error(player, EconomyMessage.BANK_TOO_EXPENSIVE);
            case MAXIMUM -> m_messages.error(player, EconomyMessage.BANK_UPGRADE_MAXIMUM);
        }
    }

    private Component text(Player _player, MessageKey _key, TagResolver... _values)
    {
        return m_messages.text(_player, _key, _values);
    }

    private static TagResolver number(String _name, int _value)
    {
        return Placeholder.unparsed(_name, String.valueOf(_value));
    }

    private static void play(Player _player, String _sound)
    {
        _player.playSound(_player.getLocation(), "minecraft:" + _sound, SoundCategory.AMBIENT, 1, 1);
    }
}
