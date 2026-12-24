package fr.byxis.fireland.nest.definition;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;

/**
 * How dangerous an expedition is. The leader chooses it. The order is the one of the signals of the map.
 */
public enum Difficulty implements MessageKey
{
    /** "Échappatoire": the players keep their inventory, can be revived and can leave. */
    ESCAPE,
    /** "Étreinte Mortelle": death takes everything, and nobody leaves. */
    DEADLY_EMBRACE,
    /** "Lune de Sang": the same, with better rewards, and only during a blood moon. */
    BLOOD_MOON;

    /**
     * Tell if a mistake is forgiven. Three rules always go together, because a player who could leave or be revived would
     * otherwise save the inventory that the difficulty should take.
     *
     * @return whether a dead player keeps the inventory and can be revived, and whether a player can leave
     */
    public boolean isForgiving()
    {
        return this == ESCAPE;
    }

    @Override
    public String path()
    {
        return "nest.difficulty." + name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
