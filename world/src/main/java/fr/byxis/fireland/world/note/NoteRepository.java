package fr.byxis.fireland.world.note;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The notes in the database. Every method blocks.
 */
public class NoteRepository
{
    private static final String READ = "SELECT world, x, y, z, french, english, name FROM world_notes";
    private static final String WRITE = "INSERT INTO world_notes (world, x, y, z, french, english, name)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)"
            + " ON DUPLICATE KEY UPDATE french = VALUES(french), english = VALUES(english), name = VALUES(name)";
    private static final String DELETE = "DELETE FROM world_notes WHERE world = ? AND x = ? AND y = ? AND z = ?";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public NoteRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Read every note.
     *
     * @return the notes, by place
     */
    public Map<NotePlace, Note> findAll()
    {
        return Sql.inTransaction(m_database, "Could not read the notes", connection ->
                Sql.query(connection, result -> Map.entry(
                        new NotePlace(result.getString("world"), result.getInt("x"), result.getInt("y"), result.getInt("z")),
                        new Note(result.getString("french"), result.getString("english"),
                                result.getString("name"))), READ))
                .stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    /**
     * Store the text of a note, in place of the old one.
     *
     * @param _place where the note is
     * @param _note  the text, or {@link Note#EMPTY} to delete it
     */
    public void save(NotePlace _place, Note _note)
    {
        Sql.inTransaction(m_database, "Could not save the note at " + _place, connection ->
                _note.equals(Note.EMPTY)
                        ? Sql.update(connection, DELETE, _place.world(), _place.x(), _place.y(), _place.z())
                        : Sql.update(connection, WRITE, _place.world(), _place.x(), _place.y(), _place.z(),
                                _note.french(), _note.english(), _note.name()));
    }
}
