package fr.byxis.fireland.notebook.page;

import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.notebook.player.Progress;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * A rule of the game. The player learns each sentence when they live what it says, in any order.
 *
 * @param name  the name in the files
 * @param lines for each sentence, the facts that write it, one is enough
 */
public record GuidePage(String name, List<Set<Fact>> lines) implements Page
{
    /**
     * Copy the facts, so nothing can change them.
     */
    public GuidePage
    {
        lines = lines.stream().map(Set::copyOf).toList();
    }

    @Override
    public Optional<String> sketch()
    {
        return Optional.empty();
    }

    @Override
    public int total()
    {
        return lines.size();
    }

    @Override
    public int written(Progress _progress)
    {
        return (int) IntStream.range(0, lines.size()).filter(line -> isWritten(_progress, line)).count();
    }

    @Override
    public boolean isWritten(Progress _progress, int _line)
    {
        return lines.get(_line).stream().anyMatch(_progress::knows);
    }

    @Override
    public boolean uses(Fact _fact)
    {
        return lines.stream().anyMatch(line -> line.contains(_fact));
    }
}
