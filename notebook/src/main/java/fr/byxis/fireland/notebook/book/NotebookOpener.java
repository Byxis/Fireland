package fr.byxis.fireland.notebook.book;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.notebook.NotebookMessage;
import fr.byxis.fireland.notebook.Notebooks;
import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.world.note.Note;
import fr.byxis.fireland.world.note.Notes;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * Opens the notebook of a player, or one of the papers kept inside. It is a book on the screen, never an item.
 */
public class NotebookOpener
{
    private final Notebooks m_notebooks;
    private final NotebookBook m_book;
    private final Notes m_notes;
    private final Messages m_messages;

    /**
     * Create the opener.
     *
     * @param _notebooks what each player did
     * @param _book      writes the pages
     * @param _notes     the notes of the map
     * @param _messages  the texts
     */
    public NotebookOpener(Notebooks _notebooks, NotebookBook _book, Notes _notes, Messages _messages)
    {
        this.m_notebooks = _notebooks;
        this.m_book = _book;
        this.m_notes = _notes;
        this.m_messages = _messages;
    }

    /**
     * Open the notebook on its summary. What it shows as new is not marked at the next opening.
     *
     * @param _player the reader
     */
    public void open(Player _player)
    {
        show(_player, m_book.write(_player, m_notebooks.progressOf(_player)));
        m_notebooks.markSeen(_player);
    }

    /**
     * Open a paper again. The player must have read it on the map.
     *
     * @param _player the reader
     * @param _name   the name of the note
     */
    public void openPaper(Player _player, String _name)
    {
        Optional<Note> note = m_notebooks.progressOf(_player).knows(new Fact(Fact.Kind.NOTE, _name))
                ? m_notes.named(_name) : Optional.empty();
        note.ifPresentOrElse(
                found -> show(_player, m_book.writeText(_player, found.textIn(m_messages.languageOf(_player)))),
                () -> m_messages.error(_player, NotebookMessage.PAPER_UNKNOWN));
    }

    private void show(Player _player, List<Component> _pages)
    {
        _player.openBook(Book.book(Component.empty(), Component.empty(), _pages));
        _player.playSound(_player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1, 1);
    }
}
