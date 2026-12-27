package fr.byxis.fireland.notebook.page;

import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.notebook.player.Progress;
import java.util.List;
import java.util.Optional;

/**
 * A place of the map. The player discovers it when they enter its region, then completes it with its papers and its nest.
 *
 * @param name   the name in the files
 * @param region the region of WorldGuard
 * @param notes  the names of the notes that are there
 * @param nest   the identifier of its nest, if it has one
 * @param sketch the name of its drawing, if it has one
 */
public record PlacePage(String name, String region, List<String> notes, Optional<String> nest, Optional<String> sketch) implements Page
{
    /**
     * Copy the notes, so nothing can change them.
     */
    public PlacePage
    {
        notes = List.copyOf(notes);
    }

    @Override
    public int total()
    {
        return 1 + notes.size() + (nest.isPresent() ? 1 : 0);
    }

    @Override
    public int written(Progress _progress)
    {
        if (!_progress.knows(new Fact(Fact.Kind.REGION, region)))
        {
            return 0;
        }
        return 1 + notesRead(_progress) + (isNestWon(_progress) ? 1 : 0);
    }

    @Override
    public boolean isWritten(Progress _progress, int _line)
    {
        return isKnown(_progress);
    }

    @Override
    public boolean uses(Fact _fact)
    {
        return switch (_fact.kind())
        {
            case REGION -> _fact.name().equals(region);
            case NOTE -> notes.contains(_fact.name());
            case NEST -> nest.filter(_fact.name()::equals).isPresent();
            default -> false;
        };
    }

    /**
     * Count the papers of this place that a player read.
     *
     * @param _progress what the player did
     * @return the number
     */
    public int notesRead(Progress _progress)
    {
        return (int) notes.stream().filter(note -> _progress.knows(new Fact(Fact.Kind.NOTE, note))).count();
    }

    /**
     * Tell whether a player won the nest of this place.
     *
     * @param _progress what the player did
     * @return false also when the place has no nest
     */
    public boolean isNestWon(Progress _progress)
    {
        return nest.filter(id -> _progress.knows(new Fact(Fact.Kind.NEST, id))).isPresent();
    }
}
