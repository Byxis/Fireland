package fr.byxis.fireland.world;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.world.heliport.Destination;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Material;

/**
 * The values of {@code heliport.yml}.
 *
 * @param seconds      how long a player waits before they leave
 * @param destinations where the players can go
 */
public record HeliportSettings(int seconds, List<Destination> destinations)
{
    /** The name of the file. */
    public static final String FILE = "heliport.yml";
    /** The number of slots of the menu. */
    public static final int SLOTS = 54;

    private static final String SECONDS = "travel-seconds";
    private static final String DESTINATIONS = "destinations";
    private static final String NAME = "name";
    private static final String PLACE = "place";
    private static final String PRICE = "price";
    private static final String ICON = "icon";
    private static final String ITEM = "item";
    private static final String MODEL_DATA = "model-data";
    private static final String SLOTS_KEY = "slots";

    /**
     * Copy the collection.
     */
    public HeliportSettings
    {
        destinations = List.copyOf(destinations);
    }

    /**
     * Read the file, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the settings
     * @throws IllegalStateException if a value is wrong
     */
    public static HeliportSettings load(Path _folder, ClassLoader _resources)
    {
        FileSection file = FileSection.loadAsWritten(_folder, FILE, _resources);
        file.allowOnly(SECONDS, DESTINATIONS);
        FileSection section = file.section(DESTINATIONS);
        List<Destination> destinations = new ArrayList<>();
        Set<Integer> usedSlots = new HashSet<>();
        for (String id : section.keys())
        {
            destinations.add(readDestination(section.section(id), usedSlots));
        }
        return new HeliportSettings(file.number(SECONDS, 0), destinations);
    }

    /**
     * Get every world named in the file.
     *
     * @return the names
     */
    public Set<String> worlds()
    {
        return destinations.stream().map(destination -> destination.place().world()).collect(Collectors.toUnmodifiableSet());
    }

    private static Destination readDestination(FileSection _section, Set<Integer> _usedSlots)
    {
        _section.allowOnly(NAME, PLACE, PRICE, ICON, SLOTS_KEY);
        FileSection icon = _section.section(ICON);
        icon.allowOnly(ITEM, MODEL_DATA);
        String name = icon.requiredText(ITEM);
        Material item = Material.getMaterial(name);
        icon.check(item != null && item.isItem() && !item.isAir(), ITEM, "is " + name + ", which is not an item");
        List<Integer> slots = _section.numbers(SLOTS_KEY);
        slots.forEach(slot -> _section.check(slot >= 0 && slot < SLOTS && _usedSlots.add(slot), SLOTS_KEY,
                "has " + slot + ", which is outside the menu or already used"));
        return new Destination(readNames(_section.section(NAME)), Place.read(_section.section(PLACE)),
                _section.number(PRICE, 0), item, icon.optionalNumber(MODEL_DATA), slots);
    }

    private static Map<Language, String> readNames(FileSection _section)
    {
        _section.allowOnly(Arrays.stream(Language.values()).map(Language::code).toArray(String[]::new));
        Map<Language, String> names = new EnumMap<>(Language.class);
        for (Language language : Language.values())
        {
            names.put(language, _section.requiredText(language.code()));
        }
        return names;
    }
}
