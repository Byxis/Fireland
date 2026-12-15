package fr.byxis.fireland.progression.nation;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;

/**
 * The name of a rank. The neutral players have only one.
 *
 * @param nation the nation
 * @param rank   the rank in this nation
 */
public record RankName(Nation nation, int rank) implements MessageKey
{
    @Override
    public String path()
    {
        return "progression.rank." + nation.name().toLowerCase(Locale.ROOT) + "-" + rank;
    }
}
