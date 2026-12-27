package fr.byxis.fireland.notebook.player;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * All that is stored about the notebook of a player. What the pages show is calculated from it.
 *
 * @param kills       the number of creatures killed, by their name in MythicMobs
 * @param discoveries the other facts
 * @param news        the names of the pages that got something new since the notebook was last opened
 */
public record Progress(Map<String, Integer> kills, Set<Fact> discoveries, Set<String> news)
{
    /** The notebook of a new player. */
    public static final Progress START = new Progress(Map.of(), Set.of());

    /**
     * Create a progress with nothing new to show.
     *
     * @param _kills       the number of creatures killed
     * @param _discoveries the other facts
     */
    public Progress(Map<String, Integer> _kills, Set<Fact> _discoveries)
    {
        this(_kills, _discoveries, Set.of());
    }

    /**
     * Copy the values, so nothing can change them.
     */
    public Progress
    {
        kills = Map.copyOf(kills);
        discoveries = Set.copyOf(discoveries);
        news = Set.copyOf(news);
    }

    /**
     * Mark pages as having something new.
     *
     * @param _pages their names
     * @return the new progress
     */
    public Progress withNews(Collection<String> _pages)
    {
        Set<String> moreNews = new HashSet<>(news);
        moreNews.addAll(_pages);
        return new Progress(kills, discoveries, moreNews);
    }

    /**
     * Forget what was new, once the player has seen it.
     *
     * @return the new progress
     */
    public Progress withoutNews()
    {
        return new Progress(kills, discoveries, Set.of());
    }

    /**
     * Add a fact.
     *
     * @param _fact the fact
     * @return the new progress. It is equal to this one when the fact was already known, except for a creature, which counts each time
     */
    public Progress with(Fact _fact)
    {
        if (_fact.kind() == Fact.Kind.CREATURE)
        {
            Map<String, Integer> moreKills = new HashMap<>(kills);
            moreKills.merge(_fact.name(), 1, Integer::sum);
            return new Progress(moreKills, discoveries, news);
        }
        Set<Fact> moreDiscoveries = new HashSet<>(discoveries);
        moreDiscoveries.add(_fact);
        return new Progress(kills, moreDiscoveries, news);
    }

    /**
     * Tell whether something already happened to the player.
     *
     * @param _fact the fact
     * @return true if it happened at least once
     */
    public boolean knows(Fact _fact)
    {
        return _fact.kind() == Fact.Kind.CREATURE ? killsOf(_fact.name()) > 0 : discoveries.contains(_fact);
    }

    /**
     * Count the creatures of one kind that the player killed.
     *
     * @param _creature its name in MythicMobs
     * @return the number, 0 if there is none
     */
    public int killsOf(String _creature)
    {
        return kills.getOrDefault(_creature, 0);
    }

    /**
     * Get the notes that the player read.
     *
     * @return their names, in alphabetical order
     */
    public List<String> notes()
    {
        return discoveries.stream().filter(fact -> fact.kind() == Fact.Kind.NOTE).map(Fact::name).sorted().toList();
    }
}
