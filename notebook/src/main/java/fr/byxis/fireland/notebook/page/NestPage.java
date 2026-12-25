package fr.byxis.fireland.notebook.page;

import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.notebook.player.Progress;
import java.util.Optional;

/**
 * A nest. The player discovers it at the start of their first expedition, and completes it with a victory.
 *
 * @param name   the name in the files
 * @param nest   the identifier of the nest
 * @param sketch the name of its photo, if it has one
 */
public record NestPage(String name, String nest, Optional<String> sketch) implements Page
{
    @Override
    public int total()
    {
        return 2;
    }

    @Override
    public int written(Progress _progress)
    {
        if (_progress.knows(new Fact(Fact.Kind.NEST, nest)))
        {
            return total();
        }
        return _progress.knows(new Fact(Fact.Kind.NEST_STARTED, nest)) ? 1 : 0;
    }

    @Override
    public boolean uses(Fact _fact)
    {
        return (_fact.kind() == Fact.Kind.NEST || _fact.kind() == Fact.Kind.NEST_STARTED) && _fact.name().equals(nest);
    }
}
