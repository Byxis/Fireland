package fr.byxis.fireland.economy.bank;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyMessage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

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
    private static final MenuCard MONEY_CARD = new MenuCard(0, 2, 2);
    private static final MenuCard UPGRADE_CARD = new MenuCard(2, 2, 2);
    private static final int FIRST_LOCKER = 5;
    private static final MenuModel LOCKER_OPEN = new MenuModel("locker_open");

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
                number("money", account.money()), number("maximum", level.maximumMoney())), ROWS,
                new MenuDrawing("bank", m_messages.languageOf(_player), List.of()));
        m_layout.apply(menu, _player);
        menu.set(MONEY_SLOT, MONEY_CARD, new MenuButton(MenuIcon.of(Material.GOLD_INGOT,
                text(_player, EconomyMessage.BANK_MONEY),
                text(_player, EconomyMessage.BANK_MONEY_DEPOSIT, number("amount", STEP)),
                text(_player, EconomyMessage.BANK_MONEY_WITHDRAW, number("amount", STEP)),
                text(_player, EconomyMessage.BANK_MONEY_ALL)), this::moveMoney));
        menu.set(UPGRADE_SLOT, UPGRADE_CARD, upgradeButton(_player, level));
        for (int chest = 0; chest < BankChest.MAXIMUM; chest++)
        {
            menu.set(FIRST_CHEST_SLOT + chest, new MenuCard(FIRST_LOCKER + chest, 1, 2), chestButton(_player, level, chest));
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
        BankRank rank = BankRank.of(_player);
        return _level.next().map(next -> new MenuButton(MenuIcon.of(Material.ANVIL,
                text(_player, EconomyMessage.BANK_UPGRADE, number("level", next.number()),
                        number("price", _level.upgradePrice())),
                text(_player, EconomyMessage.BANK_UPGRADE_MONEY, number("before", _level.maximumMoney()),
                        number("after", next.maximumMoney())),
                text(_player, EconomyMessage.BANK_UPGRADE_SLOTS, number("before", rank.slots(_level)),
                        number("after", rank.slots(next)))), this::upgrade))
                .orElseGet(() -> MenuButton.decoration(MenuIcon.of(Material.BOOK,
                        text(_player, EconomyMessage.BANK_UPGRADE_MAXIMUM)), MenuModel.DONE));
    }

    private MenuButton chestButton(Player _player, BankLevel _level, int _chest)
    {
        int unlocked = BankChests.countUnlocked(BankRank.of(_player).slots(_level), _chest);
        Component name = text(_player, EconomyMessage.BANK_CHEST, number("number", _chest + 1));
        ItemStack icon = unlocked > 0
                ? MenuIcon.of(Material.ENDER_CHEST, name,
                        text(_player, EconomyMessage.BANK_CHEST_SLOTS, number("slots", unlocked)))
                : MenuIcon.of(Material.IRON_BARS, name, requirements(_player, _level, _chest));
        return new MenuButton(icon, click -> m_chests.open(click.player(), _chest),
                unlocked > 0 ? LOCKER_OPEN : MenuModel.LOCK);
    }

    private Component[] requirements(Player _player, BankLevel _level, int _chest)
    {
        BankRank current = BankRank.of(_player);
        BankRank rank = Arrays.stream(BankRank.values()).filter(better -> better.compareTo(current) >= 0)
                .filter(better -> BankChests.countUnlocked(better.slots(BankLevel.of(BankLevel.MAXIMUM)), _chest) > 0)
                .findFirst().orElse(BankRank.VETERAN);
        BankLevel level = _level;
        while (BankChests.countUnlocked(rank.slots(level), _chest) == 0 && level.next().isPresent())
        {
            level = level.next().get();
        }
        List<Component> lines = new ArrayList<>();
        if (rank != current)
        {
            lines.add(text(_player, EconomyMessage.BANK_CHEST_RANK,
                    Placeholder.component("rank", text(_player, rank.title()))));
        }
        if (level.number() > _level.number())
        {
            lines.add(text(_player, EconomyMessage.BANK_CHEST_LEVEL, number("level", level.number())));
        }
        return lines.toArray(Component[]::new);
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

    private static void play(Player _player, String _sound)
    {
        _player.playSound(_player.getLocation(), "minecraft:" + _sound, SoundCategory.AMBIENT, 1, 1);
    }
}
