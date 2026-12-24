package fr.byxis.fireland.faction.menu;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.Confirmation;
import fr.byxis.fireland.faction.FactionMessage;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.entity.Player;

/**
 * Asks a question in a window with two buttons.
 */
public class ConfirmationDialog implements Confirmation
{
    private static final int WIDTH = 150;

    private final Messages m_messages;

    /**
     * Create the window.
     *
     * @param _messages the texts
     */
    public ConfirmationDialog(Messages _messages)
    {
        this.m_messages = _messages;
    }

    @Override
    public void ask(Player _player, Component _question, Component _warning, Runnable _action)
    {
        ActionButton accept = ActionButton.create(m_messages.text(_player, FactionMessage.CONFIRM_ACCEPT), null, WIDTH,
                DialogAction.customClick((response, player) -> _action.run(),
                        ClickCallback.Options.builder().uses(1).build()));
        ActionButton cancel = ActionButton.create(m_messages.text(_player, FactionMessage.CONFIRM_CANCEL), null, WIDTH,
                null);
        _player.showDialog(Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(_question).body(List.of(DialogBody.plainMessage(_warning))).build())
                .type(DialogType.confirmation(accept, cancel))));
    }
}
