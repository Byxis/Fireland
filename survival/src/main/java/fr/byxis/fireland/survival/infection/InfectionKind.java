package fr.byxis.fireland.survival.infection;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;
import java.util.Optional;

/**
 * The infections, from the mildest to the worst. Each one is also the key of its displayed name.
 */
public enum InfectionKind implements MessageKey
{
    /** The one of the ordinary infected and of the dirty water. */
    PRIMARY,
    /** Weakness, then poison. */
    BUBONIC,
    /** Slower and slower. */
    KERATINIC,
    /** Weakness and hunger. */
    NECROPHAGIC,
    /** The one of the spores. It has its own syringe. */
    MYCELIAL,
    /** The one of a failed serum. */
    BRUTAL;

    /**
     * Get the name used in the files, in the commands and in the database.
     *
     * @return the name, in lower case
     */
    public String id()
    {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Get the infection that a vaccine makes of this one.
     *
     * @return the next one, or empty for the last one
     */
    public Optional<InfectionKind> next()
    {
        return ordinal() + 1 < values().length ? Optional.of(values()[ordinal() + 1]) : Optional.empty();
    }

    @Override
    public String path()
    {
        return "infection.kind." + id();
    }
}
