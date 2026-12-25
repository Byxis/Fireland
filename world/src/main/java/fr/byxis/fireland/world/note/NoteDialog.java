package fr.byxis.fireland.world.note;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.world.WorldMessage;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.entity.Player;

/**
 * The window where the staff writes a note in French and in English.
 */
public class NoteDialog
{
    private static final String FRENCH = "french";
    private static final String ENGLISH = "english";
    private static final String NAME = "name";
    private static final int NAME_LENGTH = 64;
    private static final int TEXT_WIDTH = 300;
    private static final int TEXT_HEIGHT = 80;
    private static final int TEXT_LENGTH = 4000;
    private static final int BUTTON_WIDTH = 145;

    private final Notes m_notes;
    private final Messages m_messages;

    /**
     * Create the window.
     *
     * @param _notes    the notes
     * @param _messages the texts
     */
    public NoteDialog(Notes _notes, Messages _messages)
    {
        this.m_notes = _notes;
        this.m_messages = _messages;
    }

    /**
     * Show the texts of a note, to change them.
     *
     * @param _player who writes
     * @param _place  where the note is
     */
    public void open(Player _player, NotePlace _place)
    {
        Note note = m_notes.at(_place);
        ActionButton save = ActionButton.create(m_messages.text(_player, WorldMessage.NOTE_SAVE), null, BUTTON_WIDTH,
                DialogAction.customClick((response, writer) -> save(_player, _place, response),
                        ClickCallback.Options.builder().uses(1).build()));
        ActionButton cancel = ActionButton.create(m_messages.text(_player, WorldMessage.NOTE_CANCEL), null, BUTTON_WIDTH,
                null);
        _player.showDialog(Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(m_messages.text(_player, WorldMessage.NOTE_EDIT_TITLE))
                        .inputs(List.of(input(_player, FRENCH, WorldMessage.NOTE_FRENCH, note.french()),
                                input(_player, ENGLISH, WorldMessage.NOTE_ENGLISH, note.english()),
                                DialogInput.text(NAME, m_messages.text(_player, WorldMessage.NOTE_NAME))
                                        .width(TEXT_WIDTH).maxLength(NAME_LENGTH).initial(note.name()).build()))
                        .build())
                .type(DialogType.confirmation(save, cancel))));
    }

    private DialogInput input(Player _player, String _key, WorldMessage _label, String _text)
    {
        return DialogInput.text(_key, m_messages.text(_player, _label))
                .width(TEXT_WIDTH)
                .maxLength(TEXT_LENGTH)
                .initial(_text)
                .multiline(TextDialogInput.MultilineOptions.create(null, TEXT_HEIGHT))
                .build();
    }

    private void save(Player _player, NotePlace _place, DialogResponseView _response)
    {
        Note note = new Note(Objects.requireNonNullElse(_response.getText(FRENCH), ""),
                Objects.requireNonNullElse(_response.getText(ENGLISH), ""),
                Objects.requireNonNullElse(_response.getText(NAME), ""));
        m_notes.write(_place, note, () -> m_messages.success(_player, WorldMessage.NOTE_SAVED),
                () -> m_messages.error(_player, WorldMessage.NOTE_NOT_SAVED));
    }
}
