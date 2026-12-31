package fr.byxis.fireland.hub.map.menu;

import fr.byxis.fireland.common.dialog.DialogClick;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.map.MapZone;
import fr.byxis.fireland.hub.map.MapZoneMessage;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * The questions about the zones, in the windows of the game.
 */
public class ZoneDialogs implements ZoneQuestions
{
    private static final String TEXT = "text";
    private static final int TEXT_WIDTH = 300;
    private static final int REASON_LENGTH = 200;
    private static final int BUTTON_WIDTH = 145;

    private final Messages m_messages;

    /**
     * Create the windows.
     *
     * @param _messages the texts
     */
    public ZoneDialogs(Messages _messages)
    {
        this.m_messages = _messages;
    }

    @Override
    public void askName(Player _player, String _typed, @Nullable HubMessage _problem, Consumer<String> _answer)
    {
        DialogInput input = DialogInput.text(TEXT, m_messages.text(_player, MapZoneMessage.ASK_NAME_HELP))
                .width(TEXT_WIDTH).maxLength(MapZone.LENGTH).initial(_typed).build();
        List<? extends DialogBody> problem = Stream.ofNullable(_problem).map(key -> DialogBody.plainMessage(m_messages.text(_player, key,
                MapZone.placeholder(MapZone.nameFrom(_typed))).color(NamedTextColor.RED))).toList();
        show(_player, DialogBase.builder(m_messages.text(_player, MapZoneMessage.ASK_NAME)).body(problem)
                        .inputs(List.of(input)).build(),
                button(_player, MapZoneMessage.CREATE, _answer), () ->
                {
                });
    }

    @Override
    public void askReason(Player _player, String _zone, Consumer<String> _answer, Runnable _cancel)
    {
        Component question = m_messages.text(_player, MapZoneMessage.ASK_REASON, MapZone.placeholder(_zone));
        DialogInput input = DialogInput.text(TEXT, m_messages.text(_player, MapZoneMessage.GIVE_BACK_HELP))
                .width(TEXT_WIDTH).maxLength(REASON_LENGTH).build();
        show(_player, DialogBase.builder(question).inputs(List.of(input)).build(),
                button(_player, MapZoneMessage.REFUSE, _answer), _cancel);
    }

    @Override
    public void confirm(Player _player, String _zone, MapZoneMessage _question, MapZoneMessage _warning, Runnable _action,
                        Runnable _cancel)
    {
        show(_player, DialogBase.builder(m_messages.text(_player, _question, MapZone.placeholder(_zone)))
                        .body(List.of(DialogBody.plainMessage(m_messages.text(_player, _warning)))).build(),
                button(_player, MapZoneMessage.CONFIRM, answer -> _action.run()), _cancel);
    }

    private void show(Player _player, DialogBase _base, ActionButton _accept, Runnable _cancel)
    {
        ActionButton cancel = ActionButton.create(m_messages.text(_player, MapZoneMessage.CANCEL), null, BUTTON_WIDTH,
                DialogClick.once(_cancel));
        _player.showDialog(Dialog.create(factory -> factory.empty().base(_base)
                .type(DialogType.confirmation(_accept, cancel))));
    }

    private ActionButton button(Player _player, MapZoneMessage _name, Consumer<String> _answer)
    {
        DialogActionCallback callback = (response, writer) ->
                _answer.accept(Objects.requireNonNullElse(response.getText(TEXT), "").strip());
        return ActionButton.create(m_messages.text(_player, _name), null, BUTTON_WIDTH,
                DialogClick.once(callback));
    }
}
