package fr.byxis.fireland.survival.equipment;

import java.time.Duration;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The values of {@code equipment.yml}.
 *
 * @param lampDuration      how long a lamp stays on with a full battery
 * @param lampBeam          how a lamp lights
 * @param rechargeable      the identifiers of the items that a battery refills
 * @param parachuteOpenings how many times a parachute opens before it breaks
 * @param parachuteHeight   how many empty blocks a player needs under them to open it
 * @param compassDelay      the time between two uses of the compass
 */
public record EquipmentSettings(Duration lampDuration, LampBeam lampBeam, Set<String> rechargeable, int parachuteOpenings,
                                int parachuteHeight, Duration compassDelay)
{
    /**
     * Check the values that divide, and copy the items.
     *
     * @throws IllegalArgumentException if a lamp or a parachute could never be used
     */
    public EquipmentSettings
    {
        if (!lampDuration.isPositive() || parachuteOpenings <= 0)
        {
            throw new IllegalArgumentException("equipment.yml: a lamp and a parachute must be usable at least once");
        }
        rechargeable = Set.copyOf(rechargeable);
    }

    /**
     * Read the settings.
     *
     * @param _file the content of the file
     * @return the settings
     */
    public static EquipmentSettings from(ConfigurationSection _file)
    {
        return new EquipmentSettings(
                Duration.ofSeconds(_file.getLong("lamp.seconds")),
                new LampBeam(_file.getDouble("lamp.range"), _file.getInt("lamp.brightness")),
                Set.copyOf(_file.getStringList("rechargeable")),
                _file.getInt("parachute.openings"),
                _file.getInt("parachute.empty-blocks"),
                Duration.ofSeconds(_file.getLong("compass.delay-seconds")));
    }
}
