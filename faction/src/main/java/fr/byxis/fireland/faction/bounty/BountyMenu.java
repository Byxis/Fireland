package fr.byxis.fireland.faction.bounty;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuBackground;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuFont;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.faction.FactionTexts;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The menu where a player chooses the amount of a bounty, opened from the profile of the target.
 */
public class BountyMenu
{
    private static final int ROWS = 4;
    private static final int TARGET_SLOT = 13;
    private static final int CONFIRM_SLOT = 22;
    private static final int OFFER_CENTER_X = 34;
    private static final int OFFER_Y = 60;
    private static final TextColor AMOUNT_COLOR = TextColor.color(0x3B2A1C);
    private static final MenuCard TARGET_CARD = new MenuCard(0, 3, 3, 10, true);
    private static final MenuCard CONFIRM_CARD = new MenuCard(21, 6, 1);
    private static final List<Step> STEPS = List.of(
            new Step(10, new MenuCard(16, 2, 1), -1000, Material.RAW_GOLD),
            new Step(11, new MenuCard(14, 2, 1), -100, Material.GOLD_INGOT),
            new Step(12, new MenuCard(12, 2, 1), -10, Material.GOLD_NUGGET),
            new Step(14, new MenuCard(3, 2, 1), 10, Material.GOLD_NUGGET),
            new Step(15, new MenuCard(5, 2, 1), 100, Material.GOLD_INGOT),
            new Step(16, new MenuCard(7, 2, 1), 1000, Material.RAW_GOLD));

    private final Bounties m_bounties;
    private final Wallet m_wallet;
    private final FactionTexts m_texts;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _bounties the bounties
     * @param _wallet   the pocket money
     * @param _texts    the texts
     */
    BountyMenu(Bounties _bounties, Wallet _wallet, FactionTexts _texts)
    {
        this.m_bounties = _bounties;
        this.m_wallet = _wallet;
        this.m_texts = _texts;
        this.m_messages = _texts.messages();
        this.m_layout = new MenuLayout(m_messages);
    }

    /**
     * Show the choice of the amount that a player offers for another one.
     *
     * @param _player who offers
     * @param _target the other player
     * @param _back   opens the previous menu
     */
    public void open(Player _player, Player _target, Consumer<MenuClick> _back)
    {
        openAmount(_player, _target, 0, _back);
    }

    private void openAmount(Player _player, Player _target, int _amount, Consumer<MenuClick> _back)
    {
        UUID target = _target.getUniqueId();
        Menu menu = create(_player, _back, drawing(_player, _amount > 0 ? "bounty_offer" : "bounty_amount",
                List.of(MenuText.centered(MenuFont.TEXT, OFFER_CENTER_X, OFFER_Y, _amount + "$", AMOUNT_COLOR))));
        menu.set(TARGET_SLOT, TARGET_CARD, MenuButton.decoration(MenuIcon.head(target,
                m_messages.text(_player, BountyMessage.MENU_PLAYER, m_texts.player(target)),
                m_messages.text(_player, BountyMessage.MENU_AMOUNT, number("money", _amount)))));
        int most = m_wallet.balance(_player).min(BigDecimal.valueOf(Integer.MAX_VALUE))
                .setScale(0, RoundingMode.DOWN).intValueExact();
        for (Step step : STEPS)
        {
            BountyMessage name = step.money() > 0 ? BountyMessage.MENU_MORE : BountyMessage.MENU_LESS;
            menu.set(step.slot(), step.card(), new MenuButton(MenuIcon.of(step.icon(),
                    m_messages.text(_player, name, number("money", Math.abs(step.money())))),
                    click -> openAmount(click.player(), _target, Math.clamp((long) _amount + step.money(), 0,
                            Math.max(most, 0)), _back)));
        }
        if (_amount > 0)
        {
            menu.set(CONFIRM_SLOT, CONFIRM_CARD, new MenuButton(MenuIcon.of(Material.LIME_DYE,
                    m_messages.text(_player, BountyMessage.MENU_CONFIRM, number("money", _amount))),
                    click -> offer(click.player(), _target, _amount)));
        }
        menu.open(_player);
    }

    private void offer(Player _player, Player _target, int _amount)
    {
        _player.closeInventory();
        Optional<MessageKey> refusal = m_bounties.offer(_player, _target, _amount);
        if (refusal.isPresent())
        {
            m_messages.error(_player, refusal.get());
            return;
        }
        m_messages.success(_player, BountyMessage.OFFER_DONE, number("money", _amount),
                m_texts.player(_target.getUniqueId()));
        m_messages.error(_target, BountyMessage.OFFER_RECEIVED, number("money", _amount));
    }

    private Menu create(Player _player, Consumer<MenuClick> _back, MenuBackground _background)
    {
        Menu menu = new Menu(m_messages.text(_player, BountyMessage.MENU_TITLE), ROWS, _background);
        m_layout.apply(menu, _player, _back);
        return menu;
    }

    private MenuDrawing drawing(Player _player, String _name, List<MenuText> _texts)
    {
        return new MenuDrawing(_name, m_messages.languageOf(_player), _texts);
    }

    private record Step(int slot, MenuCard card, int money, Material icon)
    {
    }
}
