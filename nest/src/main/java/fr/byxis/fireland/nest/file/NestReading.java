package fr.byxis.fireland.nest.file;

import fr.byxis.fireland.nest.definition.Nest;
import java.util.List;
import java.util.Optional;

/**
 * What the reading of one file gives. A nest with a mistake stays closed, without stopping the others.
 *
 * @param id       the identifier of the nest
 * @param nest     the nest, or empty if there is a mistake
 * @param mistakes what must be corrected before the nest opens
 * @param warnings what is missing, but does not prevent the nest from opening
 */
public record NestReading(String id, Optional<Nest> nest, List<String> mistakes, List<String> warnings)
{
    /**
     * Copy the lists.
     */
    public NestReading
    {
        mistakes = List.copyOf(mistakes);
        warnings = List.copyOf(warnings);
    }

    static NestReading unreadable(String _id, String _mistake)
    {
        return new NestReading(_id, Optional.empty(), List.of(_mistake), List.of());
    }
}
