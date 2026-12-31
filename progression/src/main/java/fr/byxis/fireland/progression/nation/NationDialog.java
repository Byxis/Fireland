package fr.byxis.fireland.progression.nation;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.common.dialog.DialogClick;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.progression.ProgressionMessage;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.util.List;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * The windows where a player chooses a nation, and pays for it if the first choice is already made.
 */
public class NationDialog
{
    private static final int WIDTH = 200;

    private final Nations m_nations;
    private final NationShop m_shop;
    private final Messages m_messages;

    /**
     * Create the windows.
     *
     * @param _nations  the nations
     * @param _shop     sells another choice
     * @param _messages the texts
     */
    public NationDialog(Nations _nations, NationShop _shop, Messages _messages)
    {
        this.m_nations = _nations;
        this.m_shop = _shop;
        this.m_messages = _messages;
    }

    /**
     * Show the choice, or its price to a player who does not have the right to choose.
     *
     * @param _player the player
     */
    public void open(Player _player)
    {
        open(_player, exit(_player, ProgressionMessage.NATION_CANCEL, null));
    }

    /**
     * Show the choice or its price from a menu.
     *
     * @param _player the player
     * @param _back   opens the menu again if they cancel
     */
    public void open(Player _player, Runnable _back)
    {
        open(_player, exit(_player, ProgressionMessage.NATION_CANCEL, DialogClick.once(_back)));
    }

    private void open(Player _player, ActionButton _cancel)
    {
        if (m_nations.allegianceOf(_player).right() == ChoiceRight.NONE)
        {
            openPayment(_player, _cancel);
        }
        else
        {
            openChoice(_player, _cancel);
        }
    }

    /**
     * Show the choice to a player who has the right to choose, with a button to answer later.
     *
     * @param _player the player
     * @param _later  what the button does
     * @return false if the player has nothing to choose, so nothing was shown
     */
    public boolean openPending(Player _player, Runnable _later)
    {
        boolean canChoose = m_nations.allegianceOf(_player).right() != ChoiceRight.NONE;
        if (canChoose)
        {
            openChoice(_player, exit(_player, ProgressionMessage.NATION_LATER, DialogClick.once(_later)));
        }
        return canChoose;
    }

    private void openPayment(Player _player, ActionButton _cancel)
    {
        ChangePrice price = m_nations.changePrice(_player);
        show(_player, ProgressionMessage.NATION_BUY_TITLE,
                List.of(text(_player, ProgressionMessage.NATION_PRICE, number("tokens", price.tokens()),
                        number("money", price.money())), text(_player, ProgressionMessage.NATION_WARNING)),
                List.of(button(text(_player, ProgressionMessage.NATION_BUY), Component.empty(),
                        () -> m_shop.buyChoice(_player, () -> openChoice(_player, _cancel)))), _cancel);
    }

    private void openChoice(Player _player, ActionButton _exit)
    {
        show(_player, ProgressionMessage.NATION_TITLE, List.of(text(_player, ProgressionMessage.NATION_WARNING)),
                Stream.of(Nation.values())
                        .filter(m_nations.allegianceOf(_player)::canChoose)
                        .map(nation -> button(text(_player, NationTexts.nameOf(nation)),
                                text(_player, NationTexts.descriptionOf(nation)), () -> choose(_player, nation)))
                        .toList(), _exit);
    }

    private void choose(Player _player, Nation _nation)
    {
        if (!m_nations.choose(_player, _nation))
        {
            m_messages.error(_player, ProgressionMessage.NATION_REFUSED);
        }
    }

    private void show(Player _player, MessageKey _title, List<Component> _lines, List<ActionButton> _buttons,
                      ActionButton _exit)
    {
        _player.showDialog(Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(text(_player, _title))
                        .body(_lines.stream().map(DialogBody::plainMessage).toList())
                        .build())
                .type(DialogType.multiAction(_buttons, _exit, 1))));
    }

    private static ActionButton button(Component _name, Component _description, Runnable _action)
    {
        return ActionButton.create(_name, _description, WIDTH, DialogClick.once(_action));
    }

    private ActionButton exit(Player _player, MessageKey _name, @Nullable DialogAction _action)
    {
        return ActionButton.create(text(_player, _name), null, WIDTH, _action);
    }

    private Component text(Player _player, MessageKey _key, TagResolver... _values)
    {
        return m_messages.text(_player, _key, _values);
    }
}
