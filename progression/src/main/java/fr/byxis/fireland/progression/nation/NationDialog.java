package fr.byxis.fireland.progression.nation;

import static fr.byxis.fireland.common.message.Placeholders.number;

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
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;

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
        if (m_nations.allegianceOf(_player).right() == ChoiceRight.NONE)
        {
            openPayment(_player);
        }
        else
        {
            openChoice(_player);
        }
    }

    private void openPayment(Player _player)
    {
        ChangePrice price = m_nations.changePrice(_player);
        show(_player, ProgressionMessage.NATION_BUY_TITLE,
                List.of(text(_player, ProgressionMessage.NATION_PRICE, number("tokens", price.tokens()),
                        number("money", price.money())), text(_player, ProgressionMessage.NATION_WARNING)),
                List.of(button(text(_player, ProgressionMessage.NATION_BUY), Component.empty(),
                        () -> m_shop.buyChoice(_player, () -> openChoice(_player)))));
    }

    private void openChoice(Player _player)
    {
        show(_player, ProgressionMessage.NATION_TITLE, List.of(text(_player, ProgressionMessage.NATION_WARNING)),
                Stream.of(Nation.values())
                        .filter(m_nations.allegianceOf(_player)::canChoose)
                        .map(nation -> button(text(_player, NationTexts.nameOf(nation)),
                                text(_player, NationTexts.descriptionOf(nation)), () -> choose(_player, nation)))
                        .toList());
    }

    private void choose(Player _player, Nation _nation)
    {
        if (!m_nations.choose(_player, _nation))
        {
            m_messages.error(_player, ProgressionMessage.NATION_REFUSED);
        }
    }

    private void show(Player _player, MessageKey _title, List<Component> _lines, List<ActionButton> _buttons)
    {
        ActionButton cancel = ActionButton.create(text(_player, ProgressionMessage.NATION_CANCEL), null, WIDTH, null);
        _player.showDialog(Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(text(_player, _title))
                        .body(_lines.stream().map(DialogBody::plainMessage).toList())
                        .build())
                .type(DialogType.multiAction(_buttons, cancel, 1))));
    }

    private static ActionButton button(Component _name, Component _description, Runnable _action)
    {
        return ActionButton.create(_name, _description, WIDTH, DialogAction.customClick(
                (response, player) -> _action.run(), ClickCallback.Options.builder().uses(1).build()));
    }

    private Component text(Player _player, MessageKey _key, TagResolver... _values)
    {
        return m_messages.text(_player, _key, _values);
    }
}
