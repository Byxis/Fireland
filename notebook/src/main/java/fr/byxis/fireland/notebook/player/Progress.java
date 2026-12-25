package fr.byxis.fireland.notebook.player;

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
 */
public record Progress(Map<String, Integer> kills, Set<Fact> discoveries)
{
    /** The notebook of a new player. */
    public static final Progress START = new Progress(Map.of(), Set.of());

    /**
     * Copy the values, so nothing can change them.
     */
    public Progress
    {
        kills = Map.copyOf(kills);
        discoveries = Set.copyOf(discoveries);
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
            return new Progress(moreKills, discoveries);
        }
        Set<Fact> moreDiscoveries = new HashSet<>(discoveries);
        moreDiscoveries.add(_fact);
        return new Progress(kills, moreDiscoveries);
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
