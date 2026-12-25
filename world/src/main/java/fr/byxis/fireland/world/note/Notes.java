package fr.byxis.fireland.world.note;

import fr.byxis.fireland.common.task.Background;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Every note of the map. They are read from memory, and a change is written at once in the database. Use it on the main
 * thread.
 */
public class Notes
{
    private static final Comparator<NotePlace> ORDER = Comparator.comparing(NotePlace::world)
            .thenComparingInt(NotePlace::x).thenComparingInt(NotePlace::y).thenComparingInt(NotePlace::z);

    private final NoteRepository m_repository;
    private final Background m_background;
    private final Map<NotePlace, Note> m_notes = new HashMap<>();

    /**
     * Create the notes, without reading them.
     *
     * @param _repository the stored notes
     * @param _background uses the database off the main thread
     */
    public Notes(NoteRepository _repository, Background _background)
    {
        this.m_repository = _repository;
        this.m_background = _background;
    }

    /**
     * Read every note. Call it once, when the plugin starts.
     */
    public void load()
    {
        m_notes.putAll(m_repository.findAll());
    }

    /**
     * Get the text of a note.
     *
     * @param _place where the note is
     * @return the text, or {@link Note#EMPTY} if nobody wrote it
     */
    public Note at(NotePlace _place)
    {
        return m_notes.getOrDefault(_place, Note.EMPTY);
    }

    /**
     * Get where the notes are.
     *
     * @return the places of the notes that have a text
     */
    public Set<NotePlace> places()
    {
        return m_notes.entrySet().stream().filter(note -> !note.getValue().equals(Note.EMPTY)).map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Find a note by its name. If its copies have different texts, the same one is always chosen.
     *
     * @param _name the name
     * @return the note, or empty if no note has this name
     */
    public Optional<Note> named(String _name)
    {
        return m_notes.entrySet().stream()
                .filter(entry -> !_name.isEmpty() && entry.getValue().name().equals(_name))
                .min(Map.Entry.comparingByKey(ORDER))
                .map(Map.Entry::getValue);
    }

    /**
     * Change the text of a note. The old text stays if the new one cannot be stored.
     *
     * @param _place     where the note is
     * @param _note      the text, or {@link Note#EMPTY} to delete it
     * @param _onSuccess runs on the main thread once the text is stored
     * @param _onFailure runs on the main thread if it cannot be stored
     */
    public void write(NotePlace _place, Note _note, Runnable _onSuccess, Runnable _onFailure)
    {
        m_background.run(() -> m_repository.save(_place, _note), () ->
        {
            m_notes.put(_place, _note);
            _onSuccess.run();
        }, _onFailure);
    }
}
