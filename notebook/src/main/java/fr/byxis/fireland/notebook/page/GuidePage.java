package fr.byxis.fireland.notebook.page;

import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.notebook.player.Progress;
import java.util.Optional;
import java.util.Set;

/**
 * A rule of the game. The player learns it the first time that one of the facts happens.
 *
 * @param name     the name in the files
 * @param triggers the facts that write it, one is enough
 */
public record GuidePage(String name, Set<Fact> triggers) implements Page
{
    /**
     * Copy the facts, so nothing can change them.
     */
    public GuidePage
    {
        triggers = Set.copyOf(triggers);
    }

    @Override
    public Optional<String> sketch()
    {
        return Optional.empty();
    }

    @Override
    public int total()
    {
        return 1;
    }

    @Override
    public int written(Progress _progress)
    {
        return triggers.stream().anyMatch(_progress::knows) ? 1 : 0;
    }

    @Override
    public boolean uses(Fact _fact)
    {
        return triggers.contains(_fact);
    }
}
