package fr.byxis.fireland.survival.infection;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The values of {@code infections.yml}.
 *
 * @param chance       the chance to catch an infection without any armor, between 0 and 1
 * @param timeAtReturn what remains at least when an infected player comes back
 * @param immunity     how long a vaccine protects
 * @param serumChance  the chance that the berserker serum works, between 0 and 1
 * @param sporeDamage  the damage of the spores every second
 * @param maskWear     what a gas mask loses for each damage it stops, in percent
 * @param kinds        the values of each infection
 */
public record InfectionSettings(double chance, Duration timeAtReturn, Duration immunity, double serumChance,
                                double sporeDamage, double maskWear, Map<InfectionKind, KindSettings> kinds)
{
    /**
     * Copy the infections.
     */
    public InfectionSettings
    {
        kinds = Map.copyOf(kinds);
    }

    /**
     * Read the settings.
     *
     * @param _file the content of the file
     * @return the settings
     * @throws IllegalStateException if an infection is missing
     */
    public static InfectionSettings from(ConfigurationSection _file)
    {
        Map<InfectionKind, KindSettings> kinds = new EnumMap<>(InfectionKind.class);
        for (InfectionKind kind : InfectionKind.values())
        {
            ConfigurationSection values = _file.getConfigurationSection("kinds." + kind.id());
            if (values == null)
            {
                throw new IllegalStateException("infections.yml: kinds." + kind.id() + " is missing");
            }
            kinds.put(kind, KindSettings.from(values));
        }
        return new InfectionSettings(
                _file.getDouble("chance"),
                Duration.ofMinutes(_file.getLong("minutes-at-return")),
                Duration.ofMinutes(_file.getLong("immunity-minutes")),
                _file.getDouble("serum-chance"),
                _file.getDouble("spore-damage"),
                _file.getDouble("mask-wear"),
                kinds);
    }

    /**
     * Get the values of an infection.
     *
     * @param _kind the infection
     * @return its values
     */
    public KindSettings of(InfectionKind _kind)
    {
        return kinds.get(_kind);
    }

    /**
     * Find the infection that a creature gives.
     *
     * @param _creature its name in MythicMobs
     * @return the infection, or empty if this creature gives none
     */
    public Optional<InfectionKind> givenBy(String _creature)
    {
        return kinds.entrySet().stream().filter(entry -> entry.getValue().creatures().contains(_creature))
                .map(Map.Entry::getKey).findFirst();
    }
}
